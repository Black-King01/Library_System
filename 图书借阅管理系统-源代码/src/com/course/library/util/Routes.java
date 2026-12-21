package com.course.library.util;

import java.util.Map;
import java.util.Set;

/** 只声明总方案中的业务路由；方法白名单不反射调用任何方法。 */
public final class Routes {
    private Routes() { }
    public static final Map<String, Set<String>> METHODS = Map.ofEntries(
        Map.entry("/login", Set.of("GET", "POST")), Map.entry("/register", Set.of("GET", "POST")),
        Map.entry("/logout", Set.of("POST")), Map.entry("/books", Set.of("GET")),
        Map.entry("/admin/books", Set.of("GET")), Map.entry("/admin/book/save", Set.of("POST")),
        Map.entry("/admin/book/status", Set.of("POST")), Map.entry("/admin/book/delete", Set.of("POST")),
        Map.entry("/admin/book/cover", Set.of("POST")), Map.entry("/admin/book/cover/remove", Set.of("POST")),
        Map.entry("/cover", Set.of("GET")),
        Map.entry("/admin/categories", Set.of("GET")), Map.entry("/admin/category/save", Set.of("POST")),
        Map.entry("/admin/category/delete", Set.of("POST")), Map.entry("/admin/readers", Set.of("GET")),
        Map.entry("/admin/reader/save", Set.of("POST")), Map.entry("/admin/reader/approve", Set.of("POST")),
        Map.entry("/admin/reader/quota", Set.of("POST")), Map.entry("/admin/reader/delete", Set.of("POST")),
        Map.entry("/admin/users", Set.of("GET")), Map.entry("/admin/user/save", Set.of("POST")),
        Map.entry("/admin/user/delete", Set.of("POST")), Map.entry("/admin/rules", Set.of("GET")),
        Map.entry("/admin/user/status", Set.of("POST")),
        Map.entry("/admin/rules/save", Set.of("POST")), Map.entry("/admin/rules/reset", Set.of("POST")),
        Map.entry("/reader/borrows", Set.of("GET")), Map.entry("/admin/borrows", Set.of("GET")),
        Map.entry("/reader/borrow", Set.of("POST")), Map.entry("/admin/borrow", Set.of("POST")),
        Map.entry("/reader/return", Set.of("POST")), Map.entry("/reader/return/cancel", Set.of("POST")), Map.entry("/admin/return", Set.of("POST")),
        Map.entry("/reader/renew", Set.of("POST")), Map.entry("/admin/renew", Set.of("POST")),
        Map.entry("/admin/borrow/archive", Set.of("POST")), Map.entry("/admin/stats", Set.of("GET")),
        Map.entry("/api/books", Set.of("GET")), Map.entry("/api/admin/stats", Set.of("GET"))
    );
}
