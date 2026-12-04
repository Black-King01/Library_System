<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 分类详情</title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body"><c:set var="workspaceSection" value="categories"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main book-main"><h1>分类详情</h1><section class="edit-card"><dl class="book-details"><dt>分类编号</dt><dd>${category.id}</dd><dt>分类名称</dt><dd><c:out value="${category.name}"/></dd><dt>启用状态</dt><dd>${category.enabled ? '启用' : '停用'}</dd></dl>
<div class="book-actions"><a class="action-link" href="${pageContext.request.contextPath}/admin/categories?mode=edit&amp;id=${category.id}">编辑</a><a class="action-link" href="${pageContext.request.contextPath}/admin/categories">返回分类列表</a></div></section></main><%@ include file="../common/workspace-footer.jspf" %></body></html>
