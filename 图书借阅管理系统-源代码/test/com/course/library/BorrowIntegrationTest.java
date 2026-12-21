package com.course.library;

import com.course.library.dto.*;
import com.course.library.entity.*;
import com.course.library.service.*;
import com.course.library.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** 管理员借阅业务的真实MySQL验证；仅在显式新建的独立测试库中写入。 */
public final class BorrowIntegrationTest {
    private static int passed;
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2026-12-03T16:30:00Z"),ZoneOffset.UTC);
    private static final String READER_PASSWORD="Qa-test-password";

    public static void main(String[] args)throws Exception {
        Path project=Path.of(args[0]).toAbsolutePath(),originalFile=Path.of(args[1]);
        AppConfig original=AppConfig.load(originalFile);String url=original.getRequired("db.url");
        if(!url.matches("jdbc:mysql://(127\\.0\\.0\\.1|localhost)(:[0-9]+)?/library_db(\\?.*)?"))
            throw new IllegalArgumentException("Only explicit loopback library_db configuration is allowed");
        JdbcUtil originalJdbc=new JdbcUtil(original);long[] originalCounts=counts(originalJdbc);
        String database="library_borrow_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        Path work=project.resolve("build").resolve(database);Files.createDirectories(work);
        System.setProperty("library.log.dir",work.resolve("logs").toString());
        String adminPassword="Qa-"+UUID.randomUUID();
        Path config=createDatabase(project,originalJdbc,originalFile,url,database,work,adminPassword);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        SessionPrincipal admin=new SessionPrincipal(1,"qa_admin",Role.ADMIN);
        ReaderAccountService readers=new ReaderAccountService(jdbc);
        long readerOne=createReader(readers,admin,"reader_one","读者甲",true);
        long readerTwo=createReader(readers,admin,"reader_two","读者乙",true);
        long pendingReader=createReader(readers,admin,"reader_pending","待读者",false);
        JdbcBookService books=new JdbcBookService(jdbc);long firstBook=books.save(admin,book(1,5));
        long secondBook=books.save(admin,book(2,5));long limitedBook=books.save(admin,book(3,1));
        JdbcBorrowService service=new JdbcBorrowService(jdbc,CLOCK);
        check(service.eligibleReaders(admin).size()==2,"Borrow form lists only active approved readers");
        check(service.borrowableBooks(admin).size()==3,"Borrow form lists only active on-shelf books with stock");

        long firstLoan=service.borrow(admin,readerOne,firstBook);
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+firstBook)==4,"Borrow creates record and decrements available stock atomically");
        check(scalar(jdbc,"SELECT due_date='2027-01-03' AND renew_days_snapshot=15 AND renew_limit_snapshot=1 FROM borrow_record WHERE id="+firstLoan)==1,
            "Borrow date and renewal rule snapshot use Asia/Shanghai business date");
        check(scalar(jdbc,"SELECT borrow_operator_id=1 AND reader_id="+readerOne+" FROM borrow_record WHERE id="+firstLoan)==1,
            "Operator and target reader come from verified server identities");
        expect(409,()->service.borrow(admin,pendingReader,secondBook));
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+secondBook)==5,"Ineligible reader failure leaves stock unchanged");
        expect(409,()->service.borrow(admin,readerOne,firstBook));

        BorrowQuery query=new BorrowQuery();query.setPage(new PageQuery(1,5));
        PageResult<BorrowView> page=service.search(admin,query);
        check(page.getTotal()==1&&page.getItems().get(0).getBorrowId()==firstLoan,"Admin list defaults to unarchived records with real pagination");
        expect(409,()->service.archive(admin,firstLoan));
        BorrowView detail=service.detail(admin,firstLoan);
        check(detail.getReaderName().equals("读者甲")&&detail.getBookTitle().equals("借阅测试书目 1"),"Detail joins reader and book history names");
        check(detail.getBorrowTimeText().equals("2026-12-04 00:30:00"),"Borrow timestamp uses the interface's fixed display format");
        query.setReaderId(readerTwo);check(service.search(admin,query).getTotal()==0,"Reader filter is applied to both list and count");
        query.setReaderId(null);query.setState(BorrowState.RETURNED);check(service.search(admin,query).getTotal()==0,"State filter is applied consistently");

        execute(jdbc,"UPDATE borrow_record SET due_date='2026-12-03' WHERE id="+firstLoan);
        query.setState(BorrowState.BORROWING);query.setOverdueOnly(true);
        BorrowView overdue=service.search(admin,query).getItems().get(0);
        check(overdue.getOverdueDays()==1&&overdue.getEstimatedFine().compareTo(new java.math.BigDecimal("0.20"))==0,
            "Overdue and estimated fine use Shanghai date and persisted fine snapshot");
        query.setState(BorrowState.RETURNED);check(service.search(admin,query).getTotal()==0,"Overdue-only excludes returned history");
        long stockBeforeOverdueBlock=scalar(jdbc,"SELECT available_stock FROM book WHERE id="+secondBook);
        expect(409,()->service.borrow(admin,readerOne,secondBook));
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+secondBook)==stockBeforeOverdueBlock,"Overdue borrowing restriction leaves stock unchanged");

        execute(jdbc,"UPDATE reader SET enabled=0 WHERE id="+readerOne);
        books.changeStatus(admin,firstBook,BookStatus.OFF_SHELF);
        service.confirmReturn(admin,firstLoan);
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+firstBook)==5,"Admin can return for disabled reader and off-shelf book");
        check(service.detail(admin,firstLoan).getReturnTimeText().equals("2026-12-04 00:30:00"),"Return timestamp uses the interface's fixed display format");
        expect(409,()->service.confirmReturn(admin,firstLoan));
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+firstBook)==5,"Repeated return does not increase stock twice");
        expect(404,()->service.archive(admin,firstLoan+999999));
        service.archive(admin,firstLoan);service.archive(admin,firstLoan);
        query=new BorrowQuery();query.setPage(new PageQuery(1,5));
        check(service.search(admin,query).getTotal()==0,"Archived history is hidden from default admin list");
        query.setArchived(true);check(service.search(admin,query).getTotal()==1,"Admin can query archived history");
        BorrowView historical=service.detail(admin,firstLoan);
        check(historical.getReaderName().equals("读者甲")&&historical.getBookTitle().equals("借阅测试书目 1"),
            "Archived history retains names after reader disable and book downshelf");
        execute(jdbc,"UPDATE reader SET enabled=1 WHERE id="+readerOne);

        execute(jdbc,"UPDATE reader SET max_borrow_override=1 WHERE id="+readerTwo);
        long quotaLoan=service.borrow(admin,readerTwo,secondBook);long limitedStock=scalar(jdbc,"SELECT available_stock FROM book WHERE id="+limitedBook);
        expect(409,()->service.borrow(admin,readerTwo,limitedBook));
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+limitedBook)==limitedStock,"Quota rejection leaves stock unchanged");
        service.confirmReturn(admin,quotaLoan);service.archive(admin,quotaLoan);execute(jdbc,"UPDATE reader SET max_borrow_override=NULL WHERE id="+readerTwo);

        long renewLoan=service.borrow(admin,readerTwo,secondBook);
        LocalDate initialDue=LocalDate.of(2027,1,3);
        execute(jdbc,"UPDATE borrow_rule SET renew_days=25 WHERE id=1");
        service.renew(admin,renewLoan);
        check(scalar(jdbc,"SELECT renew_count=1 AND due_date='2027-01-18' FROM borrow_record WHERE id="+renewLoan)==1,
            "Renew adds snapshot days to original due date without stock change");
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+secondBook)==4,"Renewal does not change stock");
        execute(jdbc,"UPDATE borrow_rule SET renew_days=15 WHERE id=1");
        expect(409,()->service.renew(admin,renewLoan));
        books.changeStatus(admin,secondBook,BookStatus.OFF_SHELF);expect(409,()->service.renew(admin,renewLoan));

        SessionPrincipal readerOnePrincipal=readerPrincipal(jdbc,readerOne,"reader_one");
        expect(403,()->service.eligibleReaders(readerOnePrincipal));
        expect(403,()->service.borrowableBooks(readerOnePrincipal));
        expect(403,()->service.search(null,new BorrowQuery()));
        execute(jdbc,"UPDATE sys_user SET enabled=0 WHERE id=1");expect(403,()->service.borrow(admin,readerTwo,limitedBook));execute(jdbc,"UPDATE sys_user SET enabled=1 WHERE id=1");

        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> futures=new ArrayList<>();
            for(long readerId:List.of(readerOne,readerTwo))futures.add(pool.submit(()->{
                try{service.borrow(admin,readerId,limitedBook);return 200;}catch(BusinessException ex){return ex.getStatus();}
            }));
            List<Integer> statuses=new ArrayList<>();for(Future<Integer> future:futures)statuses.add(future.get(20,TimeUnit.SECONDS));
            Collections.sort(statuses);check(statuses.equals(List.of(200,409)),"Concurrent borrowing never oversells the last copy");
        } finally {pool.shutdownNow();}
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+limitedBook)==0
                &&scalar(jdbc,"SELECT COUNT(*) FROM borrow_record WHERE book_id="+limitedBook+" AND state='BORROWING'")==1,
            "Concurrent stock invariant matches persisted borrow rows");
        long pagingBook=books.save(admin,book(4,10));
        for(int i=0;i<6;i++){long id=service.borrow(admin,readerTwo,pagingBook);service.confirmReturn(admin,id);}
        BorrowQuery paging=new BorrowQuery();paging.setPage(new PageQuery(1,5));
        PageResult<BorrowView> firstPage=service.search(admin,paging);paging.setPage(new PageQuery(2,5));PageResult<BorrowView> secondPage=service.search(admin,paging);
        check(firstPage.getTotal()==8&&firstPage.getTotalPages()==2&&firstPage.getItems().size()==5
                &&secondPage.getTotal()==8&&secondPage.getItems().size()==3,"Admin pagination keeps a stable total across pages");
        SessionPrincipal readerTwoPrincipal=readerPrincipal(jdbc,readerTwo,"reader_two");
        long selfBook=books.save(admin,book(5,3));
        long selfLoan=service.borrow(readerOnePrincipal,readerTwo,selfBook);
        check(scalar(jdbc,"SELECT reader_id="+readerOne+" AND borrow_operator_id=2 FROM borrow_record WHERE id="+selfLoan)==1,
            "Reader self-borrow derives both reader and operator identity from principal");
        BorrowQuery ownQuery=new BorrowQuery();ownQuery.setPage(new PageQuery(1,10));ownQuery.setReaderId(readerTwo);ownQuery.setArchived(true);
        PageResult<BorrowView> ownPage=service.search(readerOnePrincipal,ownQuery);
        check(ownPage.getTotal()==scalar(jdbc,"SELECT COUNT(*) FROM borrow_record WHERE reader_id="+readerOne+" AND archived=0")
                &&ownPage.getTotal()>=1&&ownPage.getItems().stream().allMatch(v->v.getReaderId()==readerOne&&!v.isArchived()),
            "Reader search enforces own scope and unarchived visibility regardless of supplied filters");
        check(service.detail(readerOnePrincipal,selfLoan).getReaderId()==readerOne,"Reader can view own loan detail");
        expect(403,()->service.detail(readerTwoPrincipal,selfLoan));
        expect(403,()->service.applyReturn(readerTwoPrincipal,selfLoan));
        service.applyReturn(readerOnePrincipal,selfLoan);expect(409,()->service.applyReturn(readerOnePrincipal,selfLoan));
        long selfRenewal=service.borrow(readerOnePrincipal,readerTwo,selfBook);service.renew(readerOnePrincipal,selfRenewal);
        check(scalar(jdbc,"SELECT reader_id="+readerOne+" AND renew_count=1 AND due_date='2027-01-18' FROM borrow_record WHERE id="+selfRenewal)==1,
            "Reader can renew own loan while server retains ownership and rule snapshot");
        service.applyReturn(readerOnePrincipal,selfRenewal);
        check(scalar(jdbc,"SELECT state='RETURNING' FROM borrow_record WHERE id="+selfRenewal)==1,"Reader applying for return leaves record awaiting confirmation");
        expect(409,()->service.renew(readerOnePrincipal,selfRenewal));
        service.rejectReturn(admin,selfRenewal);
        check(scalar(jdbc,"SELECT state='BORROWING' FROM borrow_record WHERE id="+selfRenewal)==1,"Admin rejecting a return application restores borrowing");
        service.applyReturn(readerOnePrincipal,selfRenewal);service.cancelReturn(readerOnePrincipal,selfRenewal);
        check(scalar(jdbc,"SELECT state='BORROWING' FROM borrow_record WHERE id="+selfRenewal)==1,"Reader cancelling a return application restores borrowing");
        service.applyReturn(readerOnePrincipal,selfRenewal);service.confirmReturn(admin,selfRenewal);service.archive(admin,selfRenewal);
        expect(404,()->service.detail(readerOnePrincipal,selfRenewal));
        SessionPrincipal pendingPrincipal=readerPrincipal(jdbc,pendingReader,"reader_pending");
        expect(409,()->service.borrow(pendingPrincipal,readerOne,selfBook));
        check(Arrays.equals(originalCounts,counts(originalJdbc)),"Original library_db row counts remain unchanged");
        Map<String,Object> state=new LinkedHashMap<>();state.put("database",database);state.put("config",config.toString());state.put("adminUsername","qa_admin");state.put("adminPassword",adminPassword);state.put("readerUsername","reader_one");state.put("readerPassword",READER_PASSWORD);state.put("readerId",readerOne);state.put("passed",passed);
        new ObjectMapper().writeValue(project.resolve("build/borrow-test-state.local.json").toFile(),state);
        System.out.println("PASS: "+passed+" isolated MySQL admin-borrow checks; database="+database+"; original library_db unchanged; test database retained");
    }

    private static Path createDatabase(Path project,JdbcUtil original,Path originalFile,String url,String database,Path work,String adminPassword)throws Exception {
        try(Connection c=original.openConnection();Statement s=c.createStatement()) {
            s.executeUpdate("CREATE DATABASE `"+database+"` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
        String template=Files.readString(originalFile,StandardCharsets.UTF_8);Path config=work.resolve("application.properties");
        Files.writeString(config,template.replace(url,url.replace("/library_db","/"+database))
            .replaceAll("(?m)^runtime\\.root\\s*[=:].*$",Matcher.quoteReplacement("runtime.root="+work.resolve("runtime").toString().replace('\\','/'))),StandardCharsets.UTF_8);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()) {
            String schema=Files.readString(project.getParent().resolve("数据库脚本/数据库结构初始化.sql"),StandardCharsets.UTF_8);
            Matcher tables=Pattern.compile("CREATE TABLE `[a-z_]+` \\(.*?\\) ENGINE=InnoDB.*?COMMENT='[^']*';",Pattern.DOTALL).matcher(schema);
            int count=0;while(tables.find()){s.execute(tables.group());count++;}check(count==6,"Six isolated schema tables created");
            try(PreparedStatement user=c.prepareStatement("INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(1,'qa_admin',?,'ADMIN',1,0,NOW())")) {
                user.setString(1,new BCryptPasswordUtil().hash(adminPassword));user.executeUpdate();
            }
            s.executeUpdate("INSERT INTO borrow_rule(id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at) VALUES(1,5,30,15,1,1,0,1,0.20,0,1,NOW())");
            s.executeUpdate("INSERT INTO book_category(id,name,enabled,deleted,created_at) VALUES(1,'测试分类',1,0,NOW())");
        }
        return config;
    }
    private static long createReader(ReaderAccountService readers,SessionPrincipal admin,String username,String name,boolean approved) {
        long userId=readers.register(username,READER_PASSWORD,name);long readerId=readers.find(admin,userId).getReaderId();
        if(approved)readers.review(admin,readerId,"APPROVED","");return readerId;
    }
    private static SessionPrincipal readerPrincipal(JdbcUtil jdbc,long readerId,String username)throws Exception {
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("SELECT user_id FROM reader WHERE id=?")) {
            s.setLong(1,readerId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new AssertionError("Missing reader account");return new SessionPrincipal(r.getLong(1),username,Role.READER);}
        }
    }
    private static Book book(int id,int stock) {
        Book book=new Book();book.setIsbn(isbn(id));book.setTitle("借阅测试书目 "+id);book.setAuthor("测试作者");
        book.setPublisher("测试出版社");book.setCategoryId(1L);book.setTotalStock(stock);book.setAvailableStock(stock);book.setStatus(BookStatus.ON_SHELF);return book;
    }
    private static String isbn(int id) {
        String prefix="978995"+String.format(Locale.ROOT,"%06d",id);int sum=0;
        for(int i=0;i<12;i++)sum+=(i%2==0?1:3)*(prefix.charAt(i)-'0');return prefix+(10-sum%10)%10;
    }
    private static void execute(JdbcUtil jdbc,String sql)throws Exception {try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate(sql);}}
    private static long scalar(JdbcUtil jdbc,String sql)throws Exception {try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static long[] counts(JdbcUtil jdbc)throws Exception {long[] result=new long[6];int index=0;for(String table:List.of("sys_user","reader","book_category","book","borrow_record","borrow_rule"))result[index++]=scalar(jdbc,"SELECT COUNT(*) FROM "+table);return result;}
    private static void check(boolean condition,String name) {if(!condition)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static void expect(int status,Runnable action) {try{action.run();throw new AssertionError("Expected HTTP "+status);}catch(BusinessException ex){check(ex.getStatus()==status,"Expected rejection "+status);}}
}
