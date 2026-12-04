<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <title>图书借阅管理系统 · 登录</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/auth.css">
  <script defer src="${pageContext.request.contextPath}/static/js/login.js"></script>
<script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body class="auth-page">
  <header class="site-header"><span class="brand-mark" aria-hidden="true">阅</span><span>图书借阅管理系统</span></header>
  <main class="auth-main">
    <section class="auth-card" aria-labelledby="login-title">
      <h1 id="login-title">欢迎登录</h1>
      <p class="subtitle">登录后，开启你的阅读之旅</p>
      <form id="login-form" method="post" action="${pageContext.request.contextPath}/login">
        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
        <input type="hidden" name="redirect" value="<c:out value='${redirect}'/>">
        <div class="form-field">
          <label for="username">用户名</label>
          <input id="username" name="username" type="text" minlength="4" maxlength="50" pattern="[A-Za-z0-9_]{4,50}" required
                 autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="请输入用户名"
                 value="<c:out value='${form.username}'/>" aria-describedby="username-error" aria-invalid="${not empty fieldErrors.username}">
          <span class="field-error" id="username-error" aria-live="polite"><c:out value="${fieldErrors.username}"/></span>
        </div>
        <div class="form-field">
          <label for="password">密码</label>
          <input id="password" name="password" type="password" maxlength="64" required autocomplete="current-password"
                 placeholder="请输入密码" aria-describedby="password-error" aria-invalid="${not empty fieldErrors.password}">
          <span class="field-error" id="password-error" aria-live="polite"><c:out value="${fieldErrors.password}"/></span>
        </div>
        <c:if test="${not empty message}"><div class="form-message" role="alert"><c:out value="${message}"/></div></c:if>
        <button id="login-button" class="primary-button" type="submit">登录</button>
      </form>
      <p class="register-link">还没有账号？ <a href="${pageContext.request.contextPath}/register">注册读者账号</a></p>
    </section>
  </main>
  <footer class="site-footer">图书借阅管理系统 · JavaEE课程项目</footer>
</body>
</html>
