<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>图书借阅管理系统 · 注册</title><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/base.css"></head>
<body><main><h1>图书借阅管理系统</h1><h2>注册</h2><p>系统骨架已建立，认证业务尚未接入；当前不会生成真实登录或注册结果。</p>
<form method="post" action="${pageContext.request.contextPath}/register">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
<label>用户名<input name="username" minlength="4" maxlength="50" required autocomplete="username"></label>
<label>密码<input type="password" name="password" minlength="8" maxlength="64" required autocomplete="new-password"></label>
<label>姓名<input name="name" maxlength="50" required autocomplete="name"></label><button type="submit">注册</button></form>
<nav><a href="${pageContext.request.contextPath}/login">登录</a> <a href="${pageContext.request.contextPath}/register">注册</a></nav>
</main></body></html>
