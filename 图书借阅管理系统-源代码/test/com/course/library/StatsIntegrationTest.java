package com.course.library;

import com.course.library.dao.JdbcBookDao;
import com.course.library.dto.*;
import com.course.library.entity.Role;
import com.course.library.service.*;
import com.course.library.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/** 统计只读业务的真实MySQL验证；写入仅用于新建专用库中的测试资料。 */
public final class StatsIntegrationTest {
    private static int passed;
    private static final LocalDate TODAY=LocalDate.of(2026,12,4);
    public static void main(String[] args)throws Exception {
        Path project=Path.of(args[0]).toAbsolutePath(),originalFile=Path.of(args[1]);AppConfig original=AppConfig.load(originalFile);String url=original.getRequired("db.url");
        if(!url.matches("jdbc:mysql://(127\\.0\\.0\\.1|localhost)(:[0-9]+)?/library_db(\\?.*)?"))throw new IllegalArgumentException("Only explicit loopback library_db configuration is allowed");
        JdbcUtil source=new JdbcUtil(original);long[] originalCounts=counts(source);
        String database="library_stats_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);Path work=project.resolve("build").resolve(database);Files.createDirectories(work);System.setProperty("library.log.dir",work.resolve("logs").toString());
        String adminPassword="Qa-"+UUID.randomUUID(),readerPassword="Qa-"+UUID.randomUUID();
        Path config=createDatabase(project,source,originalFile,url,database,work,adminPassword,readerPassword);
        Path emptyConfig=createDatabase(project,source,originalFile,url,database+"_empty",work.resolve("empty"),adminPassword,readerPassword);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config)),emptyJdbc=new JdbcUtil(AppConfig.load(emptyConfig));
        SessionPrincipal admin=new SessionPrincipal(1,"qa_admin",Role.ADMIN),reader=new SessionPrincipal(2,"qa_reader",Role.READER);
        Clock fixed=Clock.fixed(Instant.parse("2026-12-03T16:30:00Z"),ZoneOffset.UTC);
        JdbcStatsService service=new JdbcStatsService(jdbc,fixed);
        var empty=service.summary(admin);check(empty.getCurrentBorrowed()==0&&empty.getOverdueCount()==0&&empty.getTotalBorrowCount()==0&&empty.getTopBooks().isEmpty(),"Empty records yield real zeros and empty topBooks");
        var mapper=new ObjectMapper();check(mapper.readTree(mapper.writeValueAsString(ApiResponse.success(empty))).at("/data/topBooks").isArray(),"Empty ranking serialized as array");
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()) {
            s.executeUpdate("INSERT INTO book_category(id,name,enabled,deleted,created_at) VALUES(1,'统计分类',1,0,NOW())");
            for(int id=1;id<=8;id++)try(PreparedStatement b=c.prepareStatement("INSERT INTO book(id,isbn,title,author,publisher,category_id,total_stock,available_stock,cover_name,status,deleted,created_at) VALUES(?,?,?,?,?,1,10,10,NULL,'ON_SHELF',0,NOW())")) {
                b.setInt(1,id);b.setString(2,isbn(id));b.setString(3,id==1?"<img src=x onerror=alert(1)>":"统计图书 "+id);b.setString(4,"测试作者");b.setString(5,"测试出版社");b.executeUpdate();
            }
        }
        // 4、4、3、2、2、1、1；第8本没有借阅，不应进入排行。
        int[] sizes={4,4,3,2,2,1,1};
        for(int book=1;book<=sizes.length;book++)for(int n=0;n<sizes[book-1];n++) {
            boolean current=n==0&&book<=3;
            LocalDate due=book==1?TODAY.minusDays(1):book==2?TODAY:TODAY.plusDays(1);
            insertLoan(jdbc,book,current,due,!current&&n%2==1);
        }
        execute(jdbc,"UPDATE book SET available_stock=9 WHERE id IN (1,2,3)");
        execute(jdbc,"UPDATE book SET status='OFF_SHELF' WHERE id=2");
        execute(jdbc,"UPDATE book SET status='OFF_SHELF',deleted=1 WHERE id=4");
        execute(jdbc,"UPDATE reader SET enabled=0 WHERE id=1");
        var summary=service.summary(admin);
        check(summary.getCurrentBorrowed()==3,"Current borrowed counts BORROWING only");
        check(summary.getOverdueCount()==1,"Due yesterday overdue; today/future not overdue; returned excluded");
        check(summary.getTotalBorrowCount()==17,"All histories including archived counted");
        check(summary.getTopBooks().size()==5,"Ranking limited to five");
        check(summary.getTopBooks().stream().map(StatsView.TopBook::getBookId).toList().equals(List.of(1L,2L,3L,4L,5L)),"Ranking count descending and ID ascending on ties");
        check(summary.getTopBooks().stream().map(StatsView.TopBook::getBorrowCount).toList().equals(List.of(4L,4L,3L,2L,2L)),"Ranking contains true per-book cumulative counts");
        check(summary.getTopBooks().stream().anyMatch(b->b.getBookId()==2)&&summary.getTopBooks().stream().anyMatch(b->b.getBookId()==4),"Off-shelf and deleted books remain in historical ranking");
        var previousDay=new JdbcStatsService(jdbc,Clock.fixed(Instant.parse("2026-12-03T15:30:00Z"),ZoneOffset.UTC)).summary(admin);
        check(previousDay.getOverdueCount()==0,"Shanghai day boundary independent of supplied clock timezone");
        execute(jdbc,"UPDATE borrow_record SET archived=1 WHERE state='RETURNED'");var archived=service.summary(admin);
        check(archived.getTotalBorrowCount()==summary.getTotalBorrowCount()&&archived.getTopBooks().get(0).getBorrowCount()==4,"Archiving does not reduce counts or ranking");
        execute(jdbc,"UPDATE reader SET deleted=1 WHERE id=1");
        check(service.summary(admin).getTotalBorrowCount()==17,"Historical reader deletion does not hide statistics");execute(jdbc,"UPDATE reader SET deleted=0,enabled=1 WHERE id=1");
        // 两个连接之间提交新借阅；当前只读快照的计数和排行都不能看见后来的记录。
        JdbcBookDao dao=new JdbcBookDao();
        try(Connection c=jdbc.openConnection()) {
            c.setReadOnly(true);c.setAutoCommit(false);var totals=dao.borrowCounts(c,TODAY);
            insertLoan(jdbc,1,false,TODAY.minusDays(10),true);
            var top=dao.topBorrowed(c);
            check(totals.totalBorrowCount()==17&&top.get(0).getBorrowCount()==4,"Counts and ranking keep one repeatable-read snapshot across concurrent commit");
            c.commit();
        }
        var afterCommit=service.summary(admin);check(afterCommit.getTotalBorrowCount()==18&&afterCommit.getTopBooks().get(0).getBorrowCount()==5,"Next request observes committed history and changed ranking");
        long[] rowsBefore=counts(jdbc);service.summary(admin);check(Arrays.equals(rowsBefore,counts(jdbc)),"Summary causes no table row changes");
        expect(403,()->service.summary(reader));expect(403,()->service.summary(null));
        execute(jdbc,"UPDATE sys_user SET enabled=0 WHERE id=1");expect(403,()->service.summary(admin));execute(jdbc,"UPDATE sys_user SET enabled=1 WHERE id=1");
        var json=mapper.readTree(mapper.writeValueAsString(ApiResponse.success(service.summary(admin))));
        Set<String> fields=new HashSet<>();json.get("data").fieldNames().forEachRemaining(fields::add);check(fields.equals(Set.of("currentBorrowed","overdueCount","totalBorrowCount","topBooks")),"JSON data fields match contract exactly");
        Set<String> topFields=new HashSet<>();json.at("/data/topBooks/0").fieldNames().forEachRemaining(topFields::add);check(topFields.equals(Set.of("bookId","title","borrowCount")),"Ranking JSON exposes only contract fields");
        check(new JdbcStatsService(emptyJdbc,fixed).summary(admin).getTotalBorrowCount()==0,"Independent empty database remains empty");
        check(Arrays.equals(originalCounts,counts(source)),"Original library_db counts unchanged");
        var expected=new JdbcStatsService(jdbc).summary(admin);Map<String,Object> state=new LinkedHashMap<>();
        state.put("database",database);state.put("config",config.toString());state.put("emptyConfig",emptyConfig.toString());state.put("work",work.toString());state.put("adminUsername","qa_admin");state.put("adminPassword",adminPassword);state.put("readerUsername","qa_reader");state.put("readerPassword",readerPassword);state.put("userId",2);state.put("readerId",1);state.put("passed",passed);state.put("expected",expected);
        mapper.writeValue(project.resolve("build/stats-test-state.local.json").toFile(),state);
        System.out.println("PASS: "+passed+" isolated MySQL statistics checks; database="+database+"; original library_db unchanged; both test databases retained");
    }
    private static Path createDatabase(Path project,JdbcUtil source,Path original,String url,String database,Path work,String adminPassword,String readerPassword)throws Exception {
        Files.createDirectories(work);try(Connection c=source.openConnection();Statement s=c.createStatement()){s.executeUpdate("CREATE DATABASE `"+database+"` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");}
        String template=Files.readString(original,StandardCharsets.UTF_8);Path config=work.resolve("application.properties");
        Files.writeString(config,template.replace(url,url.replace("/library_db","/"+database)).replaceAll("(?m)^runtime\\.root\\s*[=:].*$",Matcher.quoteReplacement("runtime.root="+work.resolve("runtime").toString().replace('\\','/'))),StandardCharsets.UTF_8);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()) {
            Matcher tables=Pattern.compile("CREATE TABLE `[a-z_]+` \\(.*?\\) ENGINE=InnoDB.*?COMMENT='[^']*';",Pattern.DOTALL).matcher(Files.readString(project.getParent().resolve("数据库脚本/数据库结构初始化.sql"),StandardCharsets.UTF_8));int count=0;while(tables.find()){s.execute(tables.group());count++;}check(count==6,"Six isolated tables for "+database);
        }
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(?,?,?,?,1,0,NOW())")) {
            s.setInt(1,1);s.setString(2,"qa_admin");s.setString(3,new BCryptPasswordUtil().hash(adminPassword));s.setString(4,"ADMIN");s.executeUpdate();
            s.setInt(1,2);s.setString(2,"qa_reader");s.setString(3,new BCryptPasswordUtil().hash(readerPassword));s.setString(4,"READER");s.executeUpdate();
        }
        execute(jdbc,"INSERT INTO reader(id,user_id,reader_no,name,approval_status,approval_note,enabled,max_borrow_override,deleted,created_at) VALUES(1,2,'R2','统计测试读者','APPROVED','',1,NULL,0,NOW())");
        execute(jdbc,"INSERT INTO borrow_rule(id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at) VALUES(1,5,30,15,1,1,0,0,0.20,0,1,NOW())");return config;
    }
    private static void insertLoan(JdbcUtil jdbc,long book,boolean current,LocalDate due,boolean archived)throws Exception {
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("INSERT INTO borrow_record(book_id,reader_id,borrow_operator_id,return_operator_id,borrow_time,due_date,return_time,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived) VALUES(?,1,1,?,?,?, ?,?,0,15,1,0,0.20,?)")) {
            s.setLong(1,book);if(current)s.setNull(2,Types.BIGINT);else s.setLong(2,1);s.setTimestamp(3,Timestamp.valueOf(due.minusDays(30).atTime(9,0)));s.setDate(4,java.sql.Date.valueOf(due));
            if(current)s.setNull(5,Types.TIMESTAMP);else s.setTimestamp(5,Timestamp.valueOf(due.plusDays(3).atTime(10,0)));s.setString(6,current?"BORROWING":"RETURNED");s.setBoolean(7,archived);s.executeUpdate();
        }
    }
    private static String isbn(int n){String prefix="978994"+String.format(Locale.ROOT,"%06d",n);int sum=0;for(int i=0;i<12;i++)sum+=(i%2==0?1:3)*(prefix.charAt(i)-'0');return prefix+(10-sum%10)%10;}
    private static void execute(JdbcUtil jdbc,String sql)throws Exception{try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate(sql);}}
    private static long[] counts(JdbcUtil jdbc)throws Exception{long[] values=new long[6];int i=0;for(String table:List.of("sys_user","reader","book_category","book","borrow_record","borrow_rule"))try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM "+table)){r.next();values[i++]=r.getLong(1);}return values;}
    private static void check(boolean value,String name){if(!value)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static void expect(int status,Runnable action){try{action.run();throw new AssertionError("Expected rejection");}catch(BusinessException ex){check(ex.getStatus()==status,"Expected rejection "+status);}}
}
