package com.course.library;

import com.course.library.dto.*;
import com.course.library.entity.*;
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

/** 显式创建本机专用测试库，原library_db只读核验，不自动删除测试库。 */
public final class CategoryIntegrationTest {
    private static int passed;
    public static void main(String[] args)throws Exception {
        Path project=Path.of(args[0]).toAbsolutePath();AppConfig original=AppConfig.load(Path.of(args[1]));String url=original.getRequired("db.url");
        if(!url.matches("jdbc:mysql://(127\\.0\\.0\\.1|localhost)(:[0-9]+)?/library_db(\\?.*)?"))throw new IllegalArgumentException("Only explicit loopback library_db configuration is allowed");
        JdbcUtil source=new JdbcUtil(original);long[] before=counts(source);String database="library_category_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        Path work=project.resolve("build").resolve(database);Files.createDirectories(work);System.setProperty("library.log.dir",work.resolve("logs").toString());
        try(Connection c=source.openConnection();Statement s=c.createStatement()){s.executeUpdate("CREATE DATABASE `"+database+"` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");}
        String template=Files.readString(Path.of(args[1]),StandardCharsets.UTF_8);Path config=work.resolve("application.properties");
        Files.writeString(config,template.replace(url,url.replace("/library_db","/"+database)).replaceAll("(?m)^runtime\\.root\\s*[=:].*$",Matcher.quoteReplacement("runtime.root="+work.resolve("runtime").toString().replace('\\','/'))),StandardCharsets.UTF_8);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()) {
            String schema=Files.readString(project.getParent().resolve("数据库脚本/数据库结构初始化.sql"),StandardCharsets.UTF_8);Matcher tables=Pattern.compile("CREATE TABLE `[a-z_]+` \\(.*?\\) ENGINE=InnoDB.*?COMMENT='[^']*';",Pattern.DOTALL).matcher(schema);
            int n=0;while(tables.find()){s.execute(tables.group());n++;}check(n==6,"Six isolated tables");
        }
        String adminPassword="Qa-"+UUID.randomUUID(),readerPassword="Qa-"+UUID.randomUUID();String hash=new BCryptPasswordUtil().hash(adminPassword);
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(?,?,?,'ADMIN',1,0,?)")) {
            for(int id=1;id<=2;id++){s.setInt(1,id);s.setString(2,id==1?"qa_admin":"qa_admin2");s.setString(3,hash);s.setTimestamp(4,Timestamp.valueOf(LocalDateTime.now()));s.executeUpdate();}
        }
        execute(jdbc,"INSERT INTO borrow_rule(id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at) VALUES(1,5,30,15,1,1,0,0,0.20,0,1,NOW())");
        SessionPrincipal admin=new SessionPrincipal(1,"qa_admin",Role.ADMIN),admin2=new SessionPrincipal(2,"qa_admin2",Role.ADMIN);
        ReaderAccountService readers=new ReaderAccountService(jdbc);long userId=readers.register("qa_reader",readerPassword,"分类测试读者");long readerId=readers.find(admin,userId).getReaderId();SessionPrincipal reader=new SessionPrincipal(userId,"qa_reader",Role.READER);
        JdbcCategoryService service=new JdbcCategoryService(jdbc);JdbcBookService books=new JdbcBookService(jdbc);
        check(service.list(admin,new PageQuery()).getTotal()==0&&service.list(admin,new PageQuery()).getTotalPages()==0,"Empty list is real zero");
        long literature=service.save(admin,category(null," 文学 ",true));check(service.find(admin,literature).getName().equals("文学"),"New category trims name");
        expect(409,()->service.save(admin,category(null,"文学",false)));check(service.list(admin,new PageQuery()).getTotal()==1,"Duplicate leaves no row");
        service.save(admin,category(null,"Science",true));expect(409,()->service.save(admin,category(null,"SCIENCE",true)));
        expect(400,()->service.save(admin,category(null," ",true)));expect(400,()->service.save(admin,category(null,"书".repeat(51),true)));expect(400,()->service.save(admin,category(-1L,"非法编号",true)));
        long unicode=service.save(admin,category(null,"📚".repeat(50),true));check(service.find(admin,unicode).getName().codePointCount(0,service.find(admin,unicode).getName().length())==50,"Fifty Unicode code points persist");
        for(int i=0;i<15;i++)service.save(admin,category(null,"分页分类 "+i,i%2==0));
        var all=service.list(admin,new PageQuery(1,5));var second=service.list(admin,new PageQuery(2,5));
        check(all.getTotal()==18&&all.getTotalPages()==4&&second.getItems().size()==5,"Page2 count and page size");
        check(all.getItems().get(4).getId()>second.getItems().get(0).getId(),"Stable created_at/id ordering");
        check(service.list(admin,new PageQuery(4,5)).getItems().size()==3,"Last page size");
        var far=service.list(admin,new PageQuery(Integer.MAX_VALUE,20));check(far.getItems().isEmpty()&&far.getTotal()==18,"Large offset keeps total");
        service.save(admin,category(literature,"文学新版",true));check(service.find(admin,literature).getName().equals("文学新版"),"Rename persists");
        service.save(admin,category(literature,"文学新版",false));check(!service.find(admin,literature).isEnabled(),"Unused category may disable");
        check(books.categories(admin,true).stream().noneMatch(c->c.getId()==literature),"Disabled category removed from book form choices");
        expect(400,()->books.save(admin,book(1,literature)));service.save(admin,category(literature,"文学新版",true));long bookId=books.save(admin,book(1,literature));
        check(books.categories(admin,true).stream().anyMatch(c->c.getId()==literature),"Enable restores book form choice");
        expect(409,()->service.save(admin,category(literature,"不能部分改名",false)));
        check(service.find(admin,literature).isEnabled()&&service.find(admin,literature).getName().equals("文学新版"),"Failed disable does not partially rename");
        expect(409,()->service.delete(admin,literature));
        service.save(admin,category(literature,"文学最终名",true));check(books.find(admin,bookId,false).getCategoryName().equals("文学最终名"),"Rename immediately reflected in book join");
        books.changeStatus(admin,bookId,BookStatus.OFF_SHELF);service.save(admin,category(literature,"文学最终名",false));
        check(!service.find(admin,literature).isEnabled()&&books.find(admin,bookId,false).getTotalStock()==3,"Off-shelf references permit disable without changing books");
        expect(409,()->books.changeStatus(admin,bookId,BookStatus.ON_SHELF));expect(409,()->service.delete(admin,literature));
        books.delete(admin,bookId);service.delete(admin,literature);check(scalar(jdbc,"SELECT COUNT(*) FROM book_category WHERE id="+literature)==0,"Unreferenced category physically deleted");expect(404,()->service.find(admin,literature));expect(404,()->service.delete(admin,literature));
        long history=service.save(admin,category(null,"历史引用分类",true));long historicalBook=books.save(admin,book(2,history));
        execute(jdbc,"INSERT INTO borrow_record(book_id,reader_id,borrow_operator_id,return_operator_id,borrow_time,due_date,return_time,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived) VALUES("+historicalBook+","+readerId+",1,1,NOW(),CURDATE(),NOW(),'RETURNED',0,15,1,0,0.20,0)");
        books.delete(admin,historicalBook);expect(409,()->service.delete(admin,history));
        check(scalar(jdbc,"SELECT COUNT(*) FROM borrow_record WHERE book_id="+historicalBook)==1,"Deleted-book reference and loan history retained");
        long hidden=service.save(admin,category(null,"隐藏分类",true));execute(jdbc,"UPDATE book_category SET deleted=1 WHERE id="+hidden);expect(404,()->service.find(admin,hidden));
        check(service.list(admin,new PageQuery(1,20)).getItems().stream().noneMatch(c->c.getId()==hidden),"Deleted categories excluded from list");
        expect(403,()->service.list(reader,new PageQuery()));expect(403,()->service.find(reader,history));expect(403,()->service.save(reader,category(null,"读者越权",true)));expect(403,()->service.delete(reader,history));expect(403,()->service.list(null,new PageQuery()));
        expect(404,()->service.save(admin,category(Long.MAX_VALUE,"不存在分类",true)));expect(404,()->service.delete(admin,Long.MAX_VALUE));
        execute(jdbc,"UPDATE sys_user SET enabled=0 WHERE id=1");expect(403,()->service.save(admin,category(null,"失效账号",true)));execute(jdbc,"UPDATE sys_user SET enabled=1 WHERE id=1");
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start=new CountDownLatch(1);List<Future<Integer>> pending=new ArrayList<>();
            for(var actor:List.of(admin,admin2))pending.add(pool.submit(()->{start.await();return outcome(()->service.save(actor,category(null,"并发唯一分类",true)));}));
            start.countDown();List<Integer> statuses=new ArrayList<>();for(var future:pending)statuses.add(future.get(20,TimeUnit.SECONDS));Collections.sort(statuses);
            check(statuses.equals(List.of(200,409)),"Different administrators duplicate category: one winner");
            check(scalar(jdbc,"SELECT COUNT(*) FROM book_category WHERE name='并发唯一分类'")==1,"Concurrent duplicate has no dirty data");
            long raced=service.save(admin,category(null,"并发停用分类",true));CountDownLatch ready=new CountDownLatch(1);
            var disable=pool.submit(()->{ready.await();return outcome(()->service.save(admin,category(raced,"并发停用分类",false)));});
            var publish=pool.submit(()->{ready.await();return outcome(()->books.save(admin2,book(3,raced)));});ready.countDown();
            int disabled=disable.get(20,TimeUnit.SECONDS),published=publish.get(20,TimeUnit.SECONDS);
            check((disabled==200&&published==400)||(disabled==409&&published==200),"Disable vs publish has one permitted outcome");
            check(scalar(jdbc,"SELECT COUNT(*) FROM book b JOIN book_category c ON c.id=b.category_id WHERE b.status='ON_SHELF' AND b.deleted=0 AND c.enabled=0")==0,"No on-shelf book in disabled category after concurrency");
        }finally{pool.shutdownNow();}
        long protectedId=service.save(admin,category(null,"受保护分类",true));books.save(admin,book(4,protectedId));
        check(Arrays.equals(before,counts(source)),"Original library_db counts unchanged");
        Map<String,Object> state=new LinkedHashMap<>();state.put("database",database);state.put("config",config.toString());state.put("work",work.toString());state.put("adminUsername","qa_admin");state.put("adminPassword",adminPassword);state.put("readerUsername","qa_reader");state.put("readerPassword",readerPassword);state.put("readerId",readerId);state.put("userId",userId);state.put("protectedCategoryId",protectedId);state.put("historyCategoryId",history);state.put("passed",passed);
        new ObjectMapper().writeValue(project.resolve("build/category-test-state.local.json").toFile(),state);
        System.out.println("PASS: "+passed+" isolated MySQL category checks; database="+database+"; original library_db unchanged; test database retained");
    }
    private static BookCategory category(Long id,String name,boolean enabled){BookCategory c=new BookCategory();c.setId(id);c.setName(name);c.setEnabled(enabled);return c;}
    private static Book book(int n,long category){Book b=new Book();String prefix="978992"+String.format(Locale.ROOT,"%06d",n);int sum=0;for(int i=0;i<12;i++)sum+=(i%2==0?1:3)*(prefix.charAt(i)-'0');b.setIsbn(prefix+(10-sum%10)%10);b.setTitle("分类联动图书"+n);b.setAuthor("测试作者");b.setPublisher("测试出版社");b.setCategoryId(category);b.setTotalStock(3);b.setStatus(BookStatus.ON_SHELF);return b;}
    private static int outcome(Runnable action){try{action.run();return 200;}catch(BusinessException ex){return ex.getStatus();}}
    private static void execute(JdbcUtil jdbc,String sql)throws Exception{try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate(sql);}}
    private static long scalar(JdbcUtil jdbc,String sql)throws Exception{try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static long[] counts(JdbcUtil jdbc)throws Exception{long[] values=new long[6];int i=0;for(String table:List.of("sys_user","reader","book_category","book","borrow_record","borrow_rule"))values[i++]=scalar(jdbc,"SELECT COUNT(*) FROM "+table);return values;}
    private static void check(boolean valid,String name){if(!valid)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static void expect(int status,Runnable action){try{action.run();throw new AssertionError("Expected status "+status);}catch(BusinessException ex){check(ex.getStatus()==status,"Expected rejection "+status);}}
}
