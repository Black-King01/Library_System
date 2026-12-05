<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <title>图书借阅管理系统 · 登录</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/login.css?v=20261205d">
  <script defer charset="UTF-8" src="${pageContext.request.contextPath}/static/js/login.js?v=20261205d"></script>
  <script defer charset="UTF-8" data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js?v=20261205d"></script>
</head>
<body class="login-page">
  <main class="login-stage">
    <h1 class="sr-only">图书借阅管理系统登录</h1>

    <section class="login-card" aria-labelledby="login-title">
      <h2 id="login-title">账号登录</h2>
      <form id="login-form" method="post" action="${pageContext.request.contextPath}/login">
        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
        <input type="hidden" name="redirect" value="<c:out value='${redirect}'/>">

        <div class="login-field">
          <div class="login-field__row">
            <span class="login-field__icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="8" r="3.5"/>
                <path d="M5 20c.8-3.6 3.4-5.5 7-5.5s6.2 1.9 7 5.5"/>
              </svg>
            </span>
            <label class="login-field__label" for="username">账号</label>
            <input id="username" name="username" type="text" minlength="4" maxlength="50" pattern="[A-Za-z0-9_]{4,50}" required
                   autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="请输入账号"
                   value="<c:out value='${form.username}'/>" aria-describedby="username-error" aria-invalid="${not empty fieldErrors.username}">
          </div>
          <span class="field-error" id="username-error" aria-live="polite"><c:out value="${fieldErrors.username}"/></span>
        </div>

        <div class="login-field">
          <div class="login-field__row">
            <span class="login-field__icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <rect x="5.5" y="10.5" width="13" height="9" rx="2"/>
                <path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/>
                <circle cx="12" cy="15" r="1"/>
              </svg>
            </span>
            <label class="login-field__label" for="password">密码</label>
            <input id="password" name="password" type="password" maxlength="64" required autocomplete="current-password"
                   placeholder="请输入密码" aria-describedby="password-error" aria-invalid="${not empty fieldErrors.password}">
            <span class="login-forgot" title="请联系管理员重置密码">忘记密码?</span>
          </div>
          <span class="field-error" id="password-error" aria-live="polite"><c:out value="${fieldErrors.password}"/></span>
        </div>

        <c:if test="${not empty message}"><div class="form-message" role="alert"><c:out value="${message}"/></div></c:if>

        <button id="login-button" class="login-submit" type="submit">
          <span>登录</span>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M4 12h15M13 6l6 6-6 6"/>
          </svg>
        </button>
      </form>
      <p class="login-register">没有账号？ <a href="${pageContext.request.contextPath}/register">注册读者账号</a></p>
    </section>
  </main>
</body>
</html>
