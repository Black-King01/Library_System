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

/** 显式创建独立测试库；原library_db只读、不执行迁移、不自动删除测试库。 */
public final class BookIntegrationTest {
    private static int passed;
    public static void main(String[] args)throws Exception {
        Path project=Path.of(args[0]).toAbsolutePath();AppConfig original=AppConfig.load(Path.of(args[1]));String url=original.getRequired("db.url");
        if(!url.matches("jdbc:mysql://(127\\.0\\.0\\.1|localhost)(:[0-9]+)?/library_db(\\?.*)?"))throw new IllegalArgumentException("Only explicit loopback library_db configuration is allowed");
        JdbcUtil originalJdbc=new JdbcUtil(original);long[] before=counts(originalJdbc);
        String database="library_book_test_"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        Path work=project.resolve("build").resolve(database);Files.createDirectories(work);System.setProperty("library.log.dir",work.resolve("logs").toString());
        try(Connection c=originalJdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate("CREATE DATABASE `"+database+"` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");}
        String template=Files.readString(Path.of(args[1]),StandardCharsets.UTF_8);
        Path config=work.resolve("application.properties");
        Files.writeString(config,template.replace(url,url.replace("/library_db","/"+database)).replaceAll("(?m)^runtime\\.root\\s*[=:].*$",Matcher.quoteReplacement("runtime.root="+work.resolve("runtime").toString().replace('\\','/'))),StandardCharsets.UTF_8);
        JdbcUtil jdbc=new JdbcUtil(AppConfig.load(config));
        try(Connection c=jdbc.openConnection();Statement s=c.createStatement()) {
            String schema=Files.readString(project.getParent().resolve("数据库脚本/数据库结构初始化.sql"));
            Matcher tables=Pattern.compile("CREATE TABLE `[a-z_]+` \\(.*?\\) ENGINE=InnoDB.*?COMMENT='[^']*';",Pattern.DOTALL).matcher(schema);
            int n=0;while(tables.find()){s.execute(tables.group());n++;}check(n==6,"Six isolated tables");
        }
        String adminPassword="Qa-"+UUID.randomUUID(),readerPassword="Qa-"+UUID.randomUUID();
        try(Connection c=jdbc.openConnection();PreparedStatement s=c.prepareStatement("INSERT INTO sys_user(id,username,password_hash,role,enabled,deleted,created_at) VALUES(1,'qa_admin',?,'ADMIN',1,0,?)")) {
            s.setString(1,new BCryptPasswordUtil().hash(adminPassword));s.setTimestamp(2,Timestamp.valueOf(LocalDateTime.now()));s.executeUpdate();
        }
        execute(jdbc,"INSERT INTO borrow_rule(id,max_borrow,borrow_days,renew_days,max_renew_count,block_borrow_when_overdue,allow_renew_when_overdue,fine_enabled,daily_fine,version,updated_by,updated_at) VALUES(1,5,30,15,1,1,0,0,0.20,0,1,NOW())");
        execute(jdbc,"INSERT INTO book_category(id,name,enabled,deleted,created_at) VALUES(1,'文学',1,0,NOW()),(2,'计算机',1,0,NOW()),(3,'停用分类',0,0,NOW())");
        SessionPrincipal admin=new SessionPrincipal(1,"qa_admin",Role.ADMIN);
        ReaderAccountService readers=new ReaderAccountService(jdbc);long userId=readers.register("qa_reader",readerPassword,"图书测试读者");long readerId=readers.find(admin,userId).getReaderId();
        readers.review(admin,readerId,"APPROVED","");SessionPrincipal reader=new SessionPrincipal(userId,"qa_reader",Role.READER);
        JdbcBookService books=new JdbcBookService(jdbc);List<Long> ids=new ArrayList<>();
        for(int i=1;i<=24;i++){Book b=book(i);b.setTitle((i%2==0?"文学星河 ":"技术星河 ")+i);b.setCategoryId(i%2==0?1L:2L);b.setStatus(i%3==0?BookStatus.OFF_SHELF:BookStatus.ON_SHELF);ids.add(books.save(admin,b));}
        BookQuery q=new BookQuery();PageResult<BookView> all=books.search(admin,q);
        check(all.getTotal()==24&&all.getItems().size()==10&&all.getTotalPages()==3,"Default real pagination");
        check(books.find(admin,ids.get(0),false).getAvailableStock()==5,"New available stock equals total, not caller field");
        Book duplicate=book(1);duplicate.setIsbn("978-990-000001-9");duplicate.setIsbn(isbn(1));expect(409,()->books.save(admin,duplicate));check(scalar(jdbc,"SELECT COUNT(*) FROM book")==24,"Duplicate ISBN leaves no extra row");
        Book invalid=book(50);invalid.setTitle("");invalid.setTotalStock(-5);expect(400,()->books.save(admin,invalid));
        check(scalar(jdbc,"SELECT COUNT(*) FROM book")==24,"Invalid save leaves no data");
        q.setPage(new PageQuery(2,5));var second=books.search(admin,q);check(second.getPage()==2&&second.getItems().size()==5&&second.getTotal()==24&&second.getTotalPages()==5,"Second page count and size");
        q.setPage(new PageQuery(5,5));check(books.search(admin,q).getItems().size()==4,"Last page size");
        q.setPage(new PageQuery(Integer.MAX_VALUE,20));check(books.search(admin,q).getItems().isEmpty()&&books.search(admin,q).getTotal()==24,"Large long offset has empty items and real total");
        q=new BookQuery();q.setKeyword("星河");q.setCategoryId(1L);q.setStatus(BookStatus.ON_SHELF);var combined=books.search(admin,q);
        check(combined.getTotal()==8&&combined.getItems().stream().allMatch(b->b.getCategoryId()==1&&b.getTitle().contains("星河")&&b.getStatus()==BookStatus.ON_SHELF),"AND combination and COUNT agree");
        Book literal=book(60);literal.setTitle("百分比%_字面值");books.save(admin,literal);BookQuery literalQuery=new BookQuery();literalQuery.setKeyword("%_");check(books.search(admin,literalQuery).getTotal()==1,"LIKE metacharacters treated literally");
        literalQuery.setKeyword("' OR 1=1 --");check(books.search(admin,literalQuery).getTotal()==0,"SQL injection is bound text");
        long shelfId=ids.get(1);long stock=scalar(jdbc,"SELECT available_stock FROM book WHERE id="+shelfId);
        books.changeStatus(admin,shelfId,BookStatus.OFF_SHELF);check(books.find(admin,shelfId,false).getStatus()==BookStatus.OFF_SHELF,"Downshelf updates real status");
        check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+shelfId)==stock,"Status preserves inventory");expect(404,()->books.find(reader,shelfId,true));
        BookQuery off=new BookQuery();off.setStatus(BookStatus.OFF_SHELF);check(books.search(reader,off).getTotal()==0,"Reader cannot widen visibility with OFF_SHELF");
        off.setOnShelfOnly(true);check(books.search(admin,off).getTotal()==0,"Public catalog limits administrators too");
        books.changeStatus(admin,shelfId,BookStatus.ON_SHELF);check(books.find(reader,shelfId,true).getStatus()==BookStatus.ON_SHELF,"Reshelf restores reader visibility");
        Book edited=book(2);edited.setId(shelfId);edited.setTitle("文学星河 编辑后");edited.setCategoryId(1L);edited.setTotalStock(8);books.save(admin,edited);
        check(books.find(admin,shelfId,false).getTitle().endsWith("编辑后")&&books.find(admin,shelfId,false).getAvailableStock()==8,"Edit metadata and stock");
        Book inactive=book(70);inactive.setCategoryId(3L);expect(400,()->books.save(admin,inactive));
        Book missing=book(71);missing.setCategoryId(99999L);expect(400,()->books.save(admin,missing));
        Book current=book(80);current.setTotalStock(3);long currentId=books.save(admin,current);
        execute(jdbc,"UPDATE book SET available_stock=2 WHERE id="+currentId);
        execute(jdbc,"INSERT INTO borrow_record(book_id,reader_id,borrow_operator_id,return_operator_id,borrow_time,due_date,return_time,state,renew_count,renew_days_snapshot,renew_limit_snapshot,fine_enabled_snapshot,fine_rate_snapshot,archived) VALUES("+currentId+","+readerId+",1,NULL,NOW(),DATE_ADD(CURDATE(),INTERVAL 30 DAY),NULL,'BORROWING',0,15,1,0,0.20,0)");
        current.setId(currentId);current.setTotalStock(0);expect(409,()->books.save(admin,current));check(scalar(jdbc,"SELECT available_stock FROM book WHERE id="+currentId)==2,"Inventory conflict rolls back");
        current.setTotalStock(4);books.save(admin,current);check(books.find(admin,currentId,false).getAvailableStock()==3,"Stock recalculated preserving one borrowed copy");
        expect(409,()->books.delete(admin,currentId));check(scalar(jdbc,"SELECT deleted FROM book WHERE id="+currentId)==0,"Current loan blocks deletion");
        execute(jdbc,"UPDATE borrow_record SET state='RETURNED',return_time=NOW(),return_operator_id=1 WHERE book_id="+currentId);execute(jdbc,"UPDATE book SET available_stock=4 WHERE id="+currentId);
        books.delete(admin,currentId);check(scalar(jdbc,"SELECT deleted FROM book WHERE id="+currentId)==1&&scalar(jdbc,"SELECT COUNT(*) FROM borrow_record WHERE book_id="+currentId)==1,"History-only book soft deleted, history retained");
        expect(404,()->books.find(admin,currentId,false));expect(409,()->books.save(admin,book(80)));
        long disposable=books.save(admin,book(90));books.delete(admin,disposable);check(scalar(jdbc,"SELECT COUNT(*) FROM book WHERE id="+disposable)==0,"Unreferenced book physically deleted");expect(404,()->books.delete(admin,disposable));
        expect(403,()->books.save(reader,book(91)));expect(403,()->books.changeStatus(reader,shelfId,BookStatus.OFF_SHELF));expect(403,()->books.delete(reader,shelfId));
        expect(403,()->books.search(null,new BookQuery()));expect(404,()->books.find(admin,Long.MAX_VALUE,false));
        execute(jdbc,"UPDATE sys_user SET enabled=0 WHERE id=1");expect(403,()->books.save(admin,book(92)));execute(jdbc,"UPDATE sys_user SET enabled=1 WHERE id=1");
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {List<Future<Integer>> futures=new ArrayList<>();for(int i=0;i<2;i++)futures.add(pool.submit(()->{try{books.save(admin,book(99));return 200;}catch(BusinessException ex){return ex.getStatus();}}));
            List<Integer> statuses=new ArrayList<>();for(var f:futures)statuses.add(f.get(20,TimeUnit.SECONDS));Collections.sort(statuses);check(statuses.equals(List.of(200,409)),"Concurrent duplicate ISBN has one winner and one conflict");
        }finally{pool.shutdownNow();}
        check(scalar(jdbc,"SELECT COUNT(*) FROM book WHERE isbn='"+isbn(99)+"'")==1,"Concurrent loser leaves no dirty row");
        check(books.categories(admin,true).size()==2&&books.categories(reader,false).size()==3,"Categories come from database and form excludes disabled");
        check(Arrays.equals(before,counts(originalJdbc)),"Original library_db counts unchanged");
        Map<String,Object> state=new LinkedHashMap<>();state.put("database",database);state.put("config",config.toString());state.put("work",work.toString());state.put("adminUsername","qa_admin");state.put("adminPassword",adminPassword);state.put("readerUsername","qa_reader");state.put("readerPassword",readerPassword);state.put("readerId",readerId);state.put("userId",userId);state.put("passed",passed);
        new ObjectMapper().writeValue(project.resolve("build/book-test-state.local.json").toFile(),state);
        System.out.println("PASS: "+passed+" isolated MySQL book integration checks; database="+database+"; original library_db unchanged; test database retained");
    }
    private static Book book(int i) {Book b=new Book();b.setIsbn(isbn(i));b.setTitle("测试书目 "+i);b.setAuthor("测试作者");b.setPublisher("测试出版社");b.setCategoryId(1L);b.setTotalStock(5);b.setAvailableStock(9999);b.setStatus(BookStatus.ON_SHELF);return b;}
    private static String isbn(int i) {String prefix="978990"+String.format(Locale.ROOT,"%06d",i);int sum=0;for(int n=0;n<12;n++)sum+=(n%2==0?1:3)*(prefix.charAt(n)-'0');return prefix+(10-sum%10)%10;}
    private static void execute(JdbcUtil jdbc,String sql)throws Exception {try(Connection c=jdbc.openConnection();Statement s=c.createStatement()){s.executeUpdate(sql);}}
    private static long scalar(JdbcUtil jdbc,String sql)throws Exception {try(Connection c=jdbc.openConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static long[] counts(JdbcUtil jdbc)throws Exception {long[] values=new long[6];int i=0;for(String table:List.of("sys_user","reader","book_category","book","borrow_record","borrow_rule"))values[i++]=scalar(jdbc,"SELECT COUNT(*) FROM "+table);return values;}
    private static void check(boolean valid,String name) {if(!valid)throw new AssertionError(name);passed++;System.out.println("PASS "+name);}
    private static void expect(int status,Runnable task) {try{task.run();throw new AssertionError("Expected status "+status);}catch(BusinessException ex){check(ex.getStatus()==status,"Expected rejection "+status);}}
}
