<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${empty form.id ? '新增分类' : '编辑分类'}</title><%@ include file="../books/head.jspf" %><script defer src="${pageContext.request.contextPath}/static/js/categories.js"></script></head>
<body class="workspace-body books-admin detail-admin"><c:set var="workspaceSection" value="categories"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="detail-page">
  <nav class="detail-crumb"><a href="${pageContext.request.contextPath}/admin/categories">图书管理</a><span>/</span><a href="${pageContext.request.contextPath}/admin/categories">分类列表</a><span>/</span><span>${empty form.id ? '新增分类' : '编辑分类'}</span></nav>
  <div class="detail-head">
    <h1>${empty form.id ? '新增分类' : '编辑分类'}</h1>
    <div class="detail-head-actions"><a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/categories">返回列表</a></div>
  </div>
  <c:if test="${not empty message}"><div class="book-form-alert" role="alert"><c:out value="${message}"/></div></c:if>
  <c:if test="${not empty fieldErrors.id}"><div class="book-form-alert" role="alert"><c:out value="${fieldErrors.id}"/></div></c:if>
  <form class="category-form" method="post" action="${pageContext.request.contextPath}/admin/category/save" data-existing="${not empty form.id}" novalidate>
    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="<c:out value='${form.id}'/>">
    <section class="detail-card">
      <h2 class="detail-section-title">分类信息</h2>
      <div class="book-form-rows">
        <label class="book-form-field"><span class="book-form-label">分类名称</span><span class="book-form-control"><input name="name" required maxlength="100" value="<c:out value='${form.name}'/>" aria-describedby="name-error" aria-invalid="${not empty fieldErrors.name}"><span id="name-error" class="book-field-error"><c:out value="${fieldErrors.name}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">启用状态</span><span class="book-form-control"><select name="enabled" required aria-describedby="enabled-error" aria-invalid="${not empty fieldErrors.enabled}"><option value="">请选择状态</option><option value="true" ${form.enabled == 'true' ? 'selected' : ''}>启用</option><option value="false" ${form.enabled == 'false' ? 'selected' : ''}>停用</option></select><span id="enabled-error" class="book-field-error"><c:out value="${fieldErrors.enabled}"/></span></span></label>
      </div>
    </section>
    <section class="detail-card">
      <h2 class="detail-section-title">填写说明</h2>
      <p class="detail-sub">分类名称须唯一，最多 50 个字符；存在上架图书时不能停用，被图书引用时不能删除。</p>
    </section>
    <div class="detail-actions">
      <a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/categories">取消</a>
      <button class="detail-btn primary" type="submit">${empty form.id ? '提交分类' : '保存修改'}</button>
    </div>
  </form>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
