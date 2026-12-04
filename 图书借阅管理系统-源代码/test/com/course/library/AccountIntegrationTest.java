package com.course.library;

import com.course.library.dto.*;
import com.course.library.entity.Role;
import com.course.library.service.*;
import com.course.library.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** 显式运行的MySQL集成测试：新建专用测试库，不写入现有library_db，不自动删库。 */
public final class AccountIntegrationTest {
    private static int passed;
    public static void main(String[] args)throws Exception{
        Path project=Path.of(args[0]).toAbsolutePath();AppConfig original=AppConfig.load(Path.of(args[1]));
        String originalUrl=original.getRequired("db.url");
        if(!originalUrl.matches("jdbc:mysql://(127\\.0\\.0\\.1|localhost)(:[0-9]+)?/library_db(\\?.*)?"))
            throw new IllegalArgumentException("Only explicit loopback library_db configuration is allowed");
        String database="library_account_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        Path work=project.resolve("build").resolve(database);Files.createDirectories(work);
        System.setProperty("library.log.dir",work.resolve("logs").toString());
        JdbcUtil originalJdbc=new JdbcUtil(original);
        long[] before=counts(originalJdbc);
        try(Connection c=originalJdbc.openConnection();Statement s=c.createStatement()){
            s.executeUpdate("CREATE DATABASE `"+database+"` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
        String template=Files.readString(Path.of(args[1]),StandardCharsets.UTF_8);
        String testUrl=originalUrl.replace("/library_db","/"+database);
        String text=template.replace(originalUrl,testUrl).replaceAll("(?m)^runtime\\.root\\s*[=:].*$",Matcher.quoteReplacement("runtime.root="+work.resolve("runtime").toString().replace('\\','/')));
        Path config=work.resolve("application.properties");Files.writeString(config,text,StandardCharsets.UTF_8);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){
            String schema=Files.readString(project.getParent().resolve("数据库脚本/数据库结构初始化.sql"),StandardCharsets.UTF_8);
            Matcher tables=Pattern.compile("CREATE TABLE `[a-z_]+` \\(.*?\\) ENGINE=InnoDB.*?COMMENT='[^']*';",Pattern.DOTALL).matcher(schema);
            int count=0;while(tables.find()){s.execute(tables.group());count++;}check(count==6,"Create six isolated tables");
        }
        String adminPassword="Qa-"+UUID.randomUUID();String readerPassword="Qa-"+UUID.randomUUID();
        PasswordUtil passwords=new BCryptPasswordUtil();
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(1,'qa_admin',?,'ADMIN',1,0,?)")){
            s.setString(1,passwords.hash(adminPassword));s.setTimestamp(2,Timestamp.valueOf(LocalDateTime.now()));s.executeUpdate();
        }
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){
            s.executeUpdate("INSERT INTO borrow_rule(id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at) VALUES(1,5,30,15,1,1,0,0,0.20,0,1,NOW())");
        }
        ReaderAccountService service=new ReaderAccountService(jdbc);JdbcLoginService login=new JdbcLoginService(jdbc);
        SessionPrincipal admin=new SessionPrincipal(1,"qa_admin",Role.ADMIN);
        long id=service.register("qa_reader",readerPassword,"测试读者");
        var reader=service.find(admin,id);
        check(reader.getApprovalStatus().equals("PENDING")&&reader.isEnabled()&&reader.isReaderEnabled()&&!reader.isDeleted(),"Registration defaults and linked row");
        check(reader.getReaderNo().equals("R"+id),"Reader number uses generated user ID");
        check(login.login("qa_reader",readerPassword).getUserId()==id,"New reader authenticates while pending");
        expect(409,()->service.register("qa_reader",readerPassword,"重复读者"));
        expect(409,()->service.register("QA_READER",readerPassword,"大小写重复"));
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("SELECT password_hash FROM sys_user WHERE id=?")){
            s.setLong(1,id);try(ResultSet r=s.executeQuery()){r.next();check(!r.getString(1).equals(readerPassword)&&passwords.verify(readerPassword,r.getString(1)),"Only BCrypt password persisted");}
        }
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){
            s.execute("CREATE TRIGGER qa_fail_reader BEFORE INSERT ON reader FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Synthetic fixture failure'");
        }
        expect(500,()->service.register("qa_rollback",readerPassword,"回滚测试"));
        check(scalar(jdbc,"SELECT COUNT(*) FROM sys_user WHERE username='qa_rollback'")==0,"Reader insert failure rolls back account insert");
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.execute("DROP TRIGGER qa_fail_reader");}
        ExecutorService pool=Executors.newFixedThreadPool(2);CyclicBarrier barrier=new CyclicBarrier(2);
        Callable<Integer> concurrent=()->{barrier.await();try{service.register("qa_race",readerPassword,"并发注册");return 201;}catch(BusinessException ex){return ex.getStatus();}};
        try{var a=pool.submit(concurrent);var b=pool.submit(concurrent);var outcomes=new ArrayList<>(List.of(a.get(),b.get()));Collections.sort(outcomes);check(outcomes.equals(List.of(201,409)),"Concurrent same-name registration has one winner");}finally{pool.shutdownNow();}
        check(scalar(jdbc,"SELECT COUNT(*) FROM reader r JOIN sys_user u ON u.id=r.user_id WHERE u.username='qa_race'")==1,"Concurrent registration leaves exactly one complete pair");
        SessionPrincipal actorReader=login.login("qa_reader",readerPassword);
        expect(403,()->service.review(actorReader,reader.getReaderId(),"APPROVED",""));
        expect(403,()->service.updateStatus(admin,1,false,false,true,"REJECTED","非法目标"));
        expect(400,()->service.review(admin,reader.getReaderId(),"REJECTED"," "));
        service.review(admin,reader.getReaderId(),"REJECTED","请核实资料");
        check(service.own(actorReader).getApprovalNote().equals("请核实资料"),"Rejected reader sees own reason");
        service.review(admin,reader.getReaderId(),"APPROVED","");
        check(service.find(admin,id).getApprovalStatus().equals("APPROVED"),"Administrator approves reader");
        service.updateStatus(admin,id,true,false,false,"PENDING","");
        check(service.own(actorReader).getApprovalStatus().equals("PENDING")&&!service.own(actorReader).isReaderEnabled(),"Reset pending and disable archive independently");
        check(login.login("qa_reader",readerPassword).getUserId()==id,"Disabled reader archive may still log in");
        service.setEnabled(admin,id,false);
        check(login.findActivePrincipal(id).isEmpty(),"Disabling account revokes existing authentication");
        try{login.login("qa_reader",readerPassword);throw new AssertionError("Disabled account authenticated");}catch(AuthenticationFailure expected){passed++;}
        service.updateStatus(admin,id,true,true,false,"APPROVED","");
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){
            s.executeUpdate("INSERT INTO book_category(id,name,enabled,deleted,created_at) VALUES(1,'测试分类',1,0,NOW())");
            s.executeUpdate("INSERT INTO book(id,isbn,title,author,publisher,category_id,total_stock,available_stock,cover_name,status,deleted,created_at) VALUES(1,'9789900000019','测试图书','测试作者','测试出版社',1,1,0,NULL,'ON_SHELF',0,NOW())");
            s.executeUpdate("INSERT INTO borrow_record(book_id,reader_id,borrow_operator_id,return_operator_id,borrow_time,due_date,return_time,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived) VALUES(1,"+reader.getReaderId()+",1,NULL,NOW(),DATE_ADD(CURDATE(),INTERVAL 30 DAY),NULL,'BORROWING',0,15,1,0,0.20,0)");
        }
        service.updateStatus(admin,id,true,true,true,"APPROVED","");
        var deleted=service.find(admin,id);
        check(deleted.isDeleted()&&!deleted.isEnabled()&&!deleted.isReaderEnabled(),"Delete forces both enabled flags off");
        check(scalar(jdbc,"SELECT COUNT(*) FROM reader r JOIN sys_user u ON u.id=r.user_id WHERE r.deleted=1 AND u.deleted=1")==1,"Paired logical deletion");
        check(scalar(jdbc,"SELECT COUNT(*) FROM borrow_record")==1&&scalar(jdbc,"SELECT available_stock FROM book WHERE id=1")==0,"Deleting reader preserves loans and inventory");
        expect(409,()->service.register("qa_reader",readerPassword,"用户名不可复用"));
        expect(404,()->service.review(admin,reader.getReaderId(),"APPROVED",""));
        check(service.list(admin,new PageQuery(1,10),"","true","").getTotal()==1,"Deleted accounts are filterable");
        service.updateStatus(admin,id,true,true,false,"APPROVED","");
        check(login.login("qa_reader",readerPassword).getUserId()==id&&!service.find(admin,id).isDeleted(),"Explicit restore retains password and identity");
        check(service.list(admin,new PageQuery(999,5),"","all","").getItems().isEmpty(),"Out-of-range page remains empty");
        expect(404,()->service.find(admin,Long.MAX_VALUE));
        expect(400,()->service.updateStatus(admin,id,true,true,false,"REJECTED",""));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate("UPDATE sys_user SET enabled=0 WHERE id=1");}
        expect(403,()->service.updateStatus(admin,id,false,false,true,"PENDING",""));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate("UPDATE sys_user SET enabled=1 WHERE id=1");}
        long uiId=service.register("qa_ui_reader",readerPassword,"界面测试读者");
        for(int i=0;i<8;i++)service.register("qa_page_"+i,readerPassword,"分页读者"+i);
        check(service.list(admin,new PageQuery(1,5),"","all","").getItems().size()==5,"List page size honored");
        check(service.list(admin,new PageQuery(1,10),"","all","qa_ui_").getTotal()==1,"Search treats underscores literally");
        check(Arrays.equals(before,counts(originalJdbc)),"Original library_db row counts unchanged");
        Map<String,Object> info=new LinkedHashMap<>();info.put("database",database);info.put("config",config.toString());info.put("work",work.toString());
        info.put("adminUsername","qa_admin");info.put("adminPassword",adminPassword);info.put("readerUsername","qa_ui_reader");info.put("readerPassword",readerPassword);info.put("readerId",service.find(admin,uiId).getReaderId());info.put("userId",uiId);info.put("passed",passed);
        new ObjectMapper().writeValue(project.resolve("build/account-test-state.local.json").toFile(),info);
        System.out.println("PASS: "+passed+" MySQL account integration checks; isolated database="+database+"; original library_db unchanged; test database retained");
    }
    private static long scalar(JdbcUtil jdbc,String sql)throws Exception{try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static long[] counts(JdbcUtil jdbc)throws Exception{long[] result=new long[6];int i=0;for(String t:List.of("sys_user","reader","book_category","book","borrow_record","borrow_rule"))result[i++]=scalar(jdbc,"SELECT COUNT(*) FROM "+t);return result;}
    private static void check(boolean valid,String name){if(!valid)throw new AssertionError(name);passed++;}
    private static void expect(int status,Runnable action){try{action.run();throw new AssertionError("Expected business rejection "+status);}catch(BusinessException ex){check(ex.getStatus()==status,"Expected HTTP "+status+", got "+ex.getStatus());}}
}
