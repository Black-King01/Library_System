package com.course.library;

import com.course.library.dao.JdbcBookDao;
import com.course.library.dto.SessionPrincipal;
import com.course.library.entity.*;
import com.course.library.service.*;
import com.course.library.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.*;

/** 管理员借阅规则的真实MySQL验证；只在明确创建的隔离库中写入。 */
public final class RuleIntegrationTest {
    private static int passed;
    public static void main(String[] args)throws Exception {
        Path project=Path.of(args[0]).toAbsolutePath(),sourceConfig=Path.of(args[1]);
        AppConfig original=AppConfig.load(sourceConfig);String url=original.getRequired("db.url");
        if(!url.matches("jdbc:mysql://(127\\.0\\.0\\.1|localhost)(:[0-9]+)?/library_db(\\?.*)?"))
            throw new IllegalArgumentException("Only explicit loopback library_db configuration is allowed");
        JdbcUtil source=new JdbcUtil(original);long[] originalCounts=counts(source);
        String database="library_rule_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        Path work=project.resolve("build").resolve(database);Files.createDirectories(work);System.setProperty("library.log.dir",work.resolve("logs").toString());
        String adminPassword="Qa-"+UUID.randomUUID();Path config=createDatabase(project,source,sourceConfig,url,database,work,adminPassword);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));SessionPrincipal admin=new SessionPrincipal(1,"qa_admin",Role.ADMIN);
        JdbcRuleService service=new JdbcRuleService(jdbc);
        BorrowRule initial=service.findCurrent(admin);
        check(initial.getId()==1&&initial.getVersion()==0&&initial.getMaxBorrow()==5&&initial.getBorrowDays()==30
                &&initial.getRenewDays()==15&&initial.getMaxRenewCount()==1&&initial.isBlockBorrowWhenOverdue()
                &&!initial.isAllowRenewWhenOverdue()&&!initial.isFineEnabled()&&initial.getDailyFine().compareTo(new java.math.BigDecimal("0.20"))==0,
            "Admin loads the seeded current singleton rule with documented defaults");

        insertBookAndLoan(jdbc);
        long[] oldSnapshot=snapshot(jdbc);
        BorrowRule update=rule(25,60,20,3,false,true,true,"7.35");
        check(service.save(admin,update,0)==1,"Complete rule update increments the expected version");
        BorrowRule saved=service.findCurrent(admin);
        check(saved.getVersion()==1&&saved.getMaxBorrow()==25&&saved.getBorrowDays()==60&&saved.getRenewDays()==20
                &&saved.getMaxRenewCount()==3&&!saved.isBlockBorrowWhenOverdue()&&saved.isAllowRenewWhenOverdue()
                &&saved.isFineEnabled()&&saved.getDailyFine().compareTo(new java.math.BigDecimal("7.35"))==0
                &&saved.getUpdatedBy()==1L&&saved.getUpdatedAt()!=null,
            "All rule fields and audit values persist from one complete update");
        expect(409,()->service.save(admin,rule(4,40,10,2,true,false,false,"0.10"),0));
        check(service.findCurrent(admin).getVersion()==1&&service.findCurrent(admin).getMaxBorrow()==25,
            "Stale save is rejected without overwriting current rule values");
        check(Arrays.equals(oldSnapshot,snapshot(jdbc)),"Changing rules does not rewrite existing loan dates or snapshots");

        expect(400,()->service.save(admin,rule(0,30,15,1,true,false,false,"0.20"),1));
        expect(400,()->service.save(admin,rule(5,181,15,1,true,false,false,"0.20"),1));
        expect(400,()->service.save(admin,rule(5,30,91,1,true,false,false,"0.20"),1));
        expect(400,()->service.save(admin,rule(5,30,15,6,true,false,false,"0.20"),1));
        expect(400,()->service.save(admin,rule(5,30,15,1,true,false,false,"100.01"),1));
        expect(400,()->service.save(admin,rule(5,30,15,1,true,false,false,"0.201"),1));
        check(service.findCurrent(admin).getVersion()==1,"Invalid values leave the rule version unchanged");

        check(service.reset(admin,1)==2,"Reset defaults compares and increments the supplied version");
        BorrowRule reset=service.findCurrent(admin);
        check(reset.getVersion()==2&&reset.getId()==1&&reset.getMaxBorrow()==5&&reset.getBorrowDays()==30
                &&reset.getRenewDays()==15&&reset.getMaxRenewCount()==1&&reset.isBlockBorrowWhenOverdue()
                &&!reset.isAllowRenewWhenOverdue()&&!reset.isFineEnabled()&&reset.getDailyFine().compareTo(new java.math.BigDecimal("0.20"))==0
                &&reset.getUpdatedBy()==1L,"Reset restores every documented default and preserves singleton row");
        expect(409,()->service.reset(admin,1));
        check(Arrays.equals(oldSnapshot,snapshot(jdbc)),"Reset defaults leaves historical loan snapshots unchanged");
        expect(403,()->service.findCurrent(null));expect(403,()->service.findCurrent(new SessionPrincipal(2,"qa_reader",Role.READER)));
        execute(jdbc,"UPDATE sys_user SET enabled=0 WHERE id=1");expect(403,()->service.reset(admin,2));execute(jdbc,"UPDATE sys_user SET enabled=1 WHERE id=1");
        check(Arrays.equals(originalCounts,counts(source)),"Original library_db row counts remain unchanged");

        String emptyDatabase=database+"_empty";Path emptyConfig=createDatabase(project,source,sourceConfig,url,emptyDatabase,work.resolve("empty"),adminPassword,false);
        JdbcRuleService emptyService=new JdbcRuleService(new JdbcUtil(AppConfig.load(emptyConfig)));
        expect(500,()->emptyService.findCurrent(admin));
        Map<String,Object> result=new LinkedHashMap<>();result.put("database",database);result.put("emptyDatabase",emptyDatabase);result.put("config",config.toString());result.put("adminUsername","qa_admin");result.put("adminPassword",adminPassword);result.put("passed",passed);
        new com.fasterxml.jackson.databind.ObjectMapper().writeValue(project.resolve("build/rule-test-state.local.json").toFile(),result);
        System.out.println("PASS: "+passed+" isolated MySQL rule checks; database="+database+"; original library_db unchanged; test databases retained");
    }
    private static Path createDatabase(Path project,JdbcUtil source,Path sourceFile,String url,String database,Path work,String adminPassword)throws Exception {
        return createDatabase(project,source,sourceFile,url,database,work,adminPassword,true);
    }
    private static Path createDatabase(Path project,JdbcUtil source,Path sourceFile,String url,String database,Path work,String adminPassword,boolean seedRule)throws Exception {
        Files.createDirectories(work);
        try(Connection c=source.openConnection();Statement s=c.createStatement()){s.executeUpdate("CREATE DATABASE `"+database+"` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");}
        String template=Files.readString(sourceFile,StandardCharsets.UTF_8);Path config=work.resolve("application.properties");
        Files.writeString(config,template.replace(url,url.replace("/library_db","/"+database))
            .replaceAll("(?m)^runtime\\.root\\s*[=:].*$",Matcher.quoteReplacement("runtime.root="+work.resolve("runtime").toString().replace('\\','/'))),StandardCharsets.UTF_8);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()) {
            String schema=Files.readString(project.getParent().resolve("数据库脚本/数据库结构初始化.sql"),StandardCharsets.UTF_8);
            Matcher tables=Pattern.compile("CREATE TABLE `[a-z_]+` \\(.*?\\) ENGINE=InnoDB.*?COMMENT='[^']*';",Pattern.DOTALL).matcher(schema);
            int tableCount=0;while(tables.find()){s.execute(tables.group());tableCount++;}check(tableCount==6,"Six isolated schema tables created for "+database);
            try(PreparedStatement user=c.prepareStatement("INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(1,'qa_admin',?,'ADMIN',1,0,NOW())")) {
                user.setString(1,new BCryptPasswordUtil().hash(adminPassword));user.executeUpdate();
            }
            if(seedRule)s.executeUpdate("INSERT INTO borrow_rule(id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at) VALUES(1,5,30,15,1,1,0,0,0.20,0,NULL,NOW())");
        }
        return config;
    }
    private static BorrowRule rule(int quota,int days,int renewDays,int renewCount,boolean block,boolean overdueRenew,boolean fine,String rate) {
        BorrowRule value=new BorrowRule();value.setMaxBorrow(quota);value.setBorrowDays(days);value.setRenewDays(renewDays);value.setMaxRenewCount(renewCount);
        value.setBlockBorrowWhenOverdue(block);value.setAllowRenewWhenOverdue(overdueRenew);value.setFineEnabled(fine);value.setDailyFine(new java.math.BigDecimal(rate));return value;
    }
    private static void insertBookAndLoan(JdbcUtil jdbc)throws Exception {
        execute(jdbc,"INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(2,'qa_reader','unused','READER',1,0,NOW())");
        execute(jdbc,"INSERT INTO reader(id,user_id,reader_no,name,approval_status,approval_note,enabled,max_borrow_override,deleted,created_at) VALUES(1,2,'R2','规则快照读者','APPROVED','',1,NULL,0,NOW())");
        execute(jdbc,"INSERT INTO book_category(id,name,enabled,deleted,created_at) VALUES(1,'规则测试分类',1,0,NOW())");
        execute(jdbc,"INSERT INTO book(id,isbn,title,author,publisher,category_id,total_stock,available_stock,status,deleted,created_at) VALUES(1,'9780000000000','规则快照测试书','作者','出版社',1,2,1,'ON_SHELF',0,NOW())");
        execute(jdbc,"INSERT INTO borrow_record(id,book_id,reader_id,borrow_operator_id,borrow_time,due_date,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived) VALUES(1,1,1,1,'2026-12-01 09:00:00','2026-12-31','BORROWING',0,11,2,1,1.25,0)");
    }
    private static long[] snapshot(JdbcUtil jdbc)throws Exception {
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT due_date,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot FROM borrow_record WHERE id=1")) {
            if(!r.next())throw new AssertionError("Missing test snapshot");return new long[]{r.getDate(1).toLocalDate().toEpochDay(),r.getInt(2),r.getInt(3),r.getBoolean(4)?1:0,r.getBigDecimal(5).unscaledValue().longValue()};
        }
    }
    private static void execute(JdbcUtil jdbc,String sql)throws Exception {try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate(sql);}}
    private static long scalar(JdbcUtil jdbc,String sql)throws Exception {try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static long[] counts(JdbcUtil jdbc)throws Exception {long[] values=new long[6];int i=0;for(String table:List.of("sys_user","reader","book_category","book","borrow_record","borrow_rule"))values[i++]=scalar(jdbc,"SELECT COUNT(*) FROM "+table);return values;}
    private static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static void expect(int status,Runnable action){try{action.run();throw new AssertionError("Expected HTTP "+status);}catch(BusinessException ex){check(ex.getStatus()==status,"Expected rejection "+status);}}
}
