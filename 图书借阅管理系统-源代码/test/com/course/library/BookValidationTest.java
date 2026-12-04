package com.course.library;

import com.course.library.util.BookValidation;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** 不连接数据库的ISBN、Unicode长度与表单边界测试。 */
public class BookValidationTest {
    private Map<String,String> valid() {
        return new HashMap<>(Map.of("isbn","978-7-302-42328-7","title"," 图书 ","author"," 作者 ","publisher"," 出版社 ","categoryId","1","totalStock","3","status","ON_SHELF"));
    }
    @Test public void normalizesValidIsbnAndTrimsText() {
        var result=BookValidation.parse(valid());assertTrue(result.errors().isEmpty());
        assertEquals("9787302423287",result.book().getIsbn());assertEquals("图书",result.book().getTitle());
    }
    @Test public void acceptsIsbn10WithXAndRejectsWrongChecksums() {
        var form=valid();form.put("isbn","0-8044-2957-x");assertTrue(BookValidation.parse(form).errors().isEmpty());
        assertEquals("080442957X",BookValidation.parse(form).book().getIsbn());
        for(String isbn:List.of("9787302423288","0306406153","1234567890123","978730242328A")) {form.put("isbn",isbn);assertTrue(BookValidation.parse(form).errors().containsKey("isbn"));}
    }
    @Test public void reportsAllMissingFieldsAndNegativeStock() {
        var form=valid();form.put("title","");form.put("author","");form.put("publisher","");form.put("categoryId","");form.put("totalStock","-5");
        assertTrue(BookValidation.parse(form).errors().keySet().containsAll(Set.of("title","author","publisher","categoryId","totalStock")));
    }
    @Test public void checksStockBoundsAndStrictIntegers() {
        var form=valid();for(String value:List.of("-1","10001","1.5","1e2","2147483648","")) {form.put("totalStock",value);assertTrue(BookValidation.parse(form).errors().containsKey("totalStock"));}
        for(String value:List.of("0","10000")) {form.put("totalStock",value);assertFalse(BookValidation.parse(form).errors().containsKey("totalStock"));}
    }
    @Test public void rejectsInvalidIdentifiersAndStatus() {
        var form=valid();form.put("id","0");form.put("categoryId","-1");form.put("status","DELETED");
        assertTrue(BookValidation.parse(form).errors().keySet().containsAll(Set.of("id","categoryId","status")));
    }
    @Test public void countsUnicodeCodePoints() {
        var form=valid();form.put("title","书".repeat(150));assertFalse(BookValidation.parse(form).errors().containsKey("title"));
        form.put("title","书".repeat(151));assertTrue(BookValidation.parse(form).errors().containsKey("title"));
        form.put("title","📚".repeat(150));assertFalse(BookValidation.parse(form).errors().containsKey("title"));
    }
}
