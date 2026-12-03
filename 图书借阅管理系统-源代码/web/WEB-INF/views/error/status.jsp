<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><title>请求未完成</title></head>
<body><main><h1>请求未完成</h1><p>HTTP状态：${pageContext.response.status}</p>
<p>请核对权限、请求参数或当前功能实现状态。骨架阶段的业务功能尚未接入。</p>
<a href="${pageContext.request.contextPath}/login">返回登录入口</a></main></body></html>
