<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><title>请求未完成</title><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body><main><h1>请求未完成</h1><p>HTTP状态：${pageContext.response.status}</p>
<p role="alert"><c:out value="${empty errorMessage ? '请核对权限、请求参数或当前功能状态。' : errorMessage}"/></p>
<a href="${pageContext.request.contextPath}/login">返回登录入口</a></main></body></html>
