<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${empty form.id ? '新增分类' : '编辑分类'}</title><%@ include file="../books/head.jspf" %><script defer src="${pageContext.request.contextPath}/static/js/categories.js"></script></head>
<body class="workspace-body"><c:set var="workspaceSection" value="categories"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main book-main"><h1>${empty form.id ? '新增分类' : '编辑分类'}</h1><p class="muted">分类名称须唯一，最多50个字符；存在上架图书时不能停用。</p>
<c:if test="${not empty message}"><div class="notice error" role="alert"><c:out value="${message}"/></div></c:if>
<c:if test="${not empty fieldErrors.id}"><div class="notice error" role="alert"><c:out value="${fieldErrors.id}"/></div></c:if>
<form class="category-form edit-card edit-form" method="post" action="${pageContext.request.contextPath}/admin/category/save" data-existing="${not empty form.id}" novalidate>
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="<c:out value='${form.id}'/>">
<label>分类名称<input name="name" required maxlength="100" value="<c:out value='${form.name}'/>" aria-describedby="name-error" aria-invalid="${not empty fieldErrors.name}"><span id="name-error" class="book-field-error"><c:out value="${fieldErrors.name}"/></span></label>
<label>启用状态<select name="enabled" required aria-describedby="enabled-error" aria-invalid="${not empty fieldErrors.enabled}"><option value="">请选择状态</option><option value="true" ${form.enabled == 'true' ? 'selected' : ''}>启用</option><option value="false" ${form.enabled == 'false' ? 'selected' : ''}>停用</option></select><span id="enabled-error" class="book-field-error"><c:out value="${fieldErrors.enabled}"/></span></label>
<div class="book-actions"><button type="submit" class="primary">保存</button><a class="action-link" href="${pageContext.request.contextPath}/admin/categories">返回分类列表</a></div></form>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
