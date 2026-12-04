<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>图书借阅管理系统 · 注册</title><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/auth.css">
<script defer src="${pageContext.request.contextPath}/static/js/register.js"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body class="auth-page"><header class="site-header"><span class="brand-mark" aria-hidden="true">阅</span><span>图书借阅管理系统</span></header>
<main class="auth-main"><section class="auth-card" aria-labelledby="register-title">
<h1 id="register-title">注册读者账号</h1><p class="subtitle">创建账号后，可登录查看审核进度。</p>
<form id="register-form" method="post" action="${pageContext.request.contextPath}/register">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
<div class="form-field"><label for="username">用户名</label>
<input id="username" name="username" minlength="4" maxlength="50" pattern="[A-Za-z0-9_]{4,50}" required autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="4—50位字母、数字或下划线" value="<c:out value='${form.username}'/>" aria-describedby="username-error">
<span class="field-error" id="username-error" aria-live="polite"><c:out value="${fieldErrors.username}"/></span></div>
<div class="form-field"><label for="password">密码</label>
<input id="password" name="password" type="password" minlength="8" maxlength="64" required autocomplete="new-password" placeholder="自行设置8—64位密码" aria-describedby="password-error">
<span class="field-error" id="password-error" aria-live="polite"><c:out value="${fieldErrors.password}"/></span></div>
<div class="form-field"><label for="name">姓名</label>
<input id="name" name="name" required autocomplete="name" placeholder="请输入姓名" value="<c:out value='${form.name}'/>" aria-describedby="name-error">
<span class="field-error" id="name-error" aria-live="polite"><c:out value="${fieldErrors.name}"/></span></div>
<c:if test="${not empty message}"><div class="form-message" role="alert"><c:out value="${message}"/></div></c:if>
<button id="register-button" class="primary-button" type="submit">注册</button></form>
<p class="register-link">已有账号？ <a href="${pageContext.request.contextPath}/login">返回登录</a></p>
</section></main><footer class="site-footer">图书借阅管理系统 · JavaEE课程项目</footer></body></html>
