package com.course.library;

import com.course.library.util.CategoryValidation;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** 分类表单校验；数据库唯一性与引用检查由独立集成测试覆盖。 */
public class CategoryValidationTest {
    @Test public void trimsNameAndParsesEnabled() {
        var result=CategoryValidation.parse(Map.of("name"," 文学 ","enabled","true"));
        assertTrue(result.errors().isEmpty());assertEquals("文学",result.category().getName());assertTrue(result.category().isEnabled());assertNull(result.category().getId());
    }
    @Test public void rejectsEmptyName() {
        assertTrue(CategoryValidation.parse(Map.of("name","  ","enabled","true")).errors().containsKey("name"));
    }
    @Test public void countsUnicodeCodePoints() {
        assertFalse(CategoryValidation.parse(Map.of("name","📚".repeat(50),"enabled","false")).errors().containsKey("name"));
        assertTrue(CategoryValidation.parse(Map.of("name","书".repeat(51),"enabled","true")).errors().containsKey("name"));
    }
    @Test public void requiresExplicitBoolean() {
        for(String value:List.of("","1","on","TRUE"," true "))assertTrue(CategoryValidation.parse(Map.of("name","文学","enabled",value)).errors().containsKey("enabled"));
        assertTrue(CategoryValidation.parse(Map.of("name","文学")).errors().containsKey("enabled"));
    }
    @Test public void rejectsInvalidIdentifiers() {
        for(String id:List.of("0","-1","1.5","null","9223372036854775808"))assertTrue(CategoryValidation.parse(Map.of("id",id,"name","文学","enabled","true")).errors().containsKey("id"));
    }
    @Test public void acceptsEditAndDisabledState() {
        var result=CategoryValidation.parse(Map.of("id","12","name","文学","enabled","false"));
        assertTrue(result.errors().isEmpty());assertEquals(Long.valueOf(12),result.category().getId());assertFalse(result.category().isEnabled());
    }
}
