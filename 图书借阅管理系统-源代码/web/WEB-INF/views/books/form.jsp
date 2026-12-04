<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${empty form.id ? '新增图书' : '编辑图书'}</title><%@ include file="head.jspf" %></head>
<body class="workspace-body"><c:set var="workspaceSection" value="books"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main book-main"><h1>${empty form.id ? '新增图书' : '编辑图书'}</h1><p class="muted">可借库存由系统计算；总库存不能少于当前借出数量。</p>
<c:if test="${not empty message}"><div class="notice error" role="alert"><c:out value="${message}"/></div></c:if>
<c:if test="${not empty fieldErrors.id}"><div class="notice error" role="alert"><c:out value="${fieldErrors.id}"/></div></c:if>
<form class="book-form edit-card" method="post" action="${pageContext.request.contextPath}/admin/book/save" novalidate>
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="<c:out value='${form.id}'/>">
<div class="book-form-grid">
<label>ISBN<input name="isbn" required maxlength="40" value="<c:out value='${form.isbn}'/>" aria-describedby="isbn-error" aria-invalid="${not empty fieldErrors.isbn}"><span id="isbn-error" class="book-field-error"><c:out value="${fieldErrors.isbn}"/></span></label>
<label>书名<input name="title" required maxlength="300" value="<c:out value='${form.title}'/>" aria-describedby="title-error" aria-invalid="${not empty fieldErrors.title}"><span id="title-error" class="book-field-error"><c:out value="${fieldErrors.title}"/></span></label>
<label>作者<input name="author" required maxlength="200" value="<c:out value='${form.author}'/>" aria-describedby="author-error" aria-invalid="${not empty fieldErrors.author}"><span id="author-error" class="book-field-error"><c:out value="${fieldErrors.author}"/></span></label>
<label>出版社<input name="publisher" required maxlength="200" value="<c:out value='${form.publisher}'/>" aria-describedby="publisher-error" aria-invalid="${not empty fieldErrors.publisher}"><span id="publisher-error" class="book-field-error"><c:out value="${fieldErrors.publisher}"/></span></label>
<label>分类<select name="categoryId" required aria-describedby="category-error" aria-invalid="${not empty fieldErrors.categoryId}"><option value="">请选择有效分类</option><c:forEach var="category" items="${categories}"><option value="${category.id}" ${form.categoryId == category.id ? 'selected' : ''}><c:out value="${category.name}"/></option></c:forEach></select><span id="category-error" class="book-field-error"><c:out value="${fieldErrors.categoryId}"/></span></label>
<label>总库存<input type="number" name="totalStock" required min="0" max="10000" step="1" value="<c:out value='${form.totalStock}'/>" aria-describedby="stock-error" aria-invalid="${not empty fieldErrors.totalStock}"><span id="stock-error" class="book-field-error"><c:out value="${fieldErrors.totalStock}"/></span></label>
<label>图书状态<select name="status" required aria-describedby="status-error" aria-invalid="${not empty fieldErrors.status}"><option value="">请选择状态</option><option value="ON_SHELF" ${form.status == 'ON_SHELF' ? 'selected' : ''}>上架</option><option value="OFF_SHELF" ${form.status == 'OFF_SHELF' ? 'selected' : ''}>下架</option></select><span id="status-error" class="book-field-error"><c:out value="${fieldErrors.status}"/></span></label>
</div><p class="status-help">ISBN支持10位或13位，可输入空格和连字符；书名最多150个字符，作者和出版社各100个字符。</p>
<div class="book-actions"><button class="primary" type="submit">保存</button><a class="action-link" href="${pageContext.request.contextPath}/admin/books">返回图书列表</a></div>
</form><p class="muted book-cover-note">封面上传：该功能接口尚未实现。</p>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
