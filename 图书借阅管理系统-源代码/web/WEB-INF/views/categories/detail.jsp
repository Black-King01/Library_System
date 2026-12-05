<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 分类详情</title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body books-admin detail-admin"><c:set var="workspaceSection" value="categories"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="detail-page">
  <nav class="detail-crumb"><a href="${pageContext.request.contextPath}/admin/categories">图书管理</a><span>/</span><a href="${pageContext.request.contextPath}/admin/categories">分类列表</a><span>/</span><span>分类详情</span></nav>
  <div class="detail-head">
    <h1>分类详情</h1>
    <div class="detail-head-actions">
      <a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/categories">返回列表</a>
      <a class="detail-btn primary" href="${pageContext.request.contextPath}/admin/categories?mode=edit&amp;id=${category.id}">编辑分类</a>
    </div>
  </div>
  <section class="detail-card detail-summary">
    <div class="detail-cover"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/></svg><span class="detail-cover-badge ${category.enabled ? '' : 'is-off'}">${category.enabled ? '启用' : '停用'}</span></div>
    <div class="detail-main">
      <h2><c:out value="${category.name}"/></h2>
      <p class="detail-sub">分类编号：<c:out value="${category.id}"/></p>
      <span class="detail-badge ${category.enabled ? '' : 'is-off'}">${category.enabled ? '启用' : '停用'}</span>
    </div>
    <dl class="detail-grid">
      <div><dt>分类编号</dt><dd><c:out value="${category.id}"/></dd></div>
      <div><dt>分类名称</dt><dd><c:out value="${category.name}"/></dd></div>
      <div><dt>启用状态</dt><dd>${category.enabled ? '启用' : '停用'}</dd></div>
      <div><dt>创建时间</dt><dd>${not empty category.createdAt ? fn:replace(category.createdAt, 'T', ' ') : '—'}</dd></div>
    </dl>
  </section>
  <div class="detail-actions">
    <a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/categories">返回列表</a>
    <a class="detail-btn primary" href="${pageContext.request.contextPath}/admin/categories?mode=edit&amp;id=${category.id}">编辑分类</a>
  </div>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
