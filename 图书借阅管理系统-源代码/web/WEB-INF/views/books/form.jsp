<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${empty form.id ? '新增图书' : '编辑图书'}</title><%@ include file="head.jspf" %></head>
<body class="workspace-body books-admin">
<c:set var="workspaceSection" value="books"/><c:set var="showTopnav" value="true"/>
<%@ include file="../common/workspace-header.jspf" %>
<main class="book-form-page">
  <div class="book-form-head">
    <div><h1>${empty form.id ? '新增图书' : '编辑图书'}</h1><p>填写图书基础信息、分类与库存，提交后完成入库</p></div>
    <a class="book-form-back" href="${pageContext.request.contextPath}/admin/books">返回列表</a>
  </div>
  <c:if test="${not empty sessionScope.flash}"><div class="book-form-flash" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
  <c:if test="${not empty message}"><div class="book-form-alert" role="alert"><c:out value="${message}"/></div></c:if>
  <c:if test="${not empty fieldErrors.id}"><div class="book-form-alert" role="alert"><c:out value="${fieldErrors.id}"/></div></c:if>
  <c:if test="${not empty form.id}">
  <section class="book-form-card book-cover-card" aria-labelledby="cover-title">
    <h2 id="cover-title">封面</h2>
    <div class="book-cover-body">
      <div class="book-cover-preview">
        <c:choose>
          <c:when test="${not empty coverUrl}"><img src="${pageContext.request.contextPath}${coverUrl}" alt="《<c:out value='${form.title}'/>》当前封面"></c:when>
          <c:otherwise>
            <span class="book-cover-empty" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5.5A1.5 1.5 0 0 1 5.5 4H19v16H5.5A1.5 1.5 0 0 1 4 18.5z"/><path d="M8 4v16"/></svg></span>
            <span class="book-cover-tip">未设置封面</span>
          </c:otherwise>
        </c:choose>
      </div>
      <div class="book-cover-side">
        <form class="book-cover-form" method="post" enctype="multipart/form-data" action="${pageContext.request.contextPath}/admin/book/cover">
          <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="bookId" value="<c:out value='${form.id}'/>">
          <input class="book-cover-file" type="file" name="file" accept="image/jpeg,image/png" required aria-label="选择封面图片">
          <button class="book-btn-primary" type="submit">${empty coverUrl ? '上传封面' : '更换封面'}</button>
        </form>
        <c:if test="${not empty coverUrl}">
        <form method="post" action="${pageContext.request.contextPath}/admin/book/cover/remove" data-confirm="确认移除《<c:out value='${form.title}'/>》的封面？图片文件会保留在服务器上。">
          <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="id" value="<c:out value='${form.id}'/>">
          <button class="book-btn-ghost is-danger" type="submit">移除封面</button>
        </form>
        </c:if>
        <p class="book-cover-hint">支持 JPG / PNG，单张不超过 2 MB；上传后立即生效</p>
      </div>
    </div>
  </section>
  </c:if>
  <form class="book-form-card" method="post" action="${pageContext.request.contextPath}/admin/book/save" novalidate>
    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="<c:out value='${form.id}'/>">
    <section class="book-form-section">
      <h2>基础信息</h2>
      <div class="book-form-rows">
        <label class="book-form-field"><span class="book-form-label">书名</span><span class="book-form-control"><input name="title" required maxlength="300" value="<c:out value='${form.title}'/>" aria-describedby="title-error" aria-invalid="${not empty fieldErrors.title}"><span id="title-error" class="book-field-error"><c:out value="${fieldErrors.title}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">ISBN</span><span class="book-form-control"><input name="isbn" required maxlength="40" placeholder="9787115555551" value="<c:out value='${form.isbn}'/>" aria-describedby="isbn-error" aria-invalid="${not empty fieldErrors.isbn}"><span id="isbn-error" class="book-field-error"><c:out value="${fieldErrors.isbn}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">作者</span><span class="book-form-control"><input name="author" required maxlength="200" value="<c:out value='${form.author}'/>" aria-describedby="author-error" aria-invalid="${not empty fieldErrors.author}"><span id="author-error" class="book-field-error"><c:out value="${fieldErrors.author}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">出版社</span><span class="book-form-control"><input name="publisher" required maxlength="200" value="<c:out value='${form.publisher}'/>" aria-describedby="publisher-error" aria-invalid="${not empty fieldErrors.publisher}"><span id="publisher-error" class="book-field-error"><c:out value="${fieldErrors.publisher}"/></span></span></label>
      </div>
    </section>
    <section class="book-form-section">
      <h2>分类与状态</h2>
      <div class="book-form-rows">
        <label class="book-form-field"><span class="book-form-label">图书分类</span><span class="book-form-control"><select name="categoryId" required aria-describedby="category-error" aria-invalid="${not empty fieldErrors.categoryId}"><option value="">请选择有效分类</option><c:forEach var="category" items="${categories}"><option value="${category.id}" ${form.categoryId == category.id ? 'selected' : ''}><c:out value="${category.name}"/></option></c:forEach></select><span id="category-error" class="book-field-error"><c:out value="${fieldErrors.categoryId}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">图书状态</span><span class="book-form-control"><select name="status" required aria-describedby="status-error" aria-invalid="${not empty fieldErrors.status}"><option value="">请选择状态</option><option value="ON_SHELF" ${form.status == 'ON_SHELF' ? 'selected' : ''}>上架</option><option value="OFF_SHELF" ${form.status == 'OFF_SHELF' ? 'selected' : ''}>下架</option></select><span id="status-error" class="book-field-error"><c:out value="${fieldErrors.status}"/></span></span></label>
      </div>
    </section>
    <section class="book-form-section">
      <h2>库存信息</h2>
      <div class="book-form-rows">
        <label class="book-form-field"><span class="book-form-label">总库存</span><span class="book-form-control"><input type="number" name="totalStock" required min="0" max="10000" step="1" value="<c:out value='${form.totalStock}'/>" aria-describedby="stock-error" aria-invalid="${not empty fieldErrors.totalStock}"><span id="stock-error" class="book-field-error"><c:out value="${fieldErrors.totalStock}"/></span></span></label>
        <div class="book-form-field"><span class="book-form-label">可借库存</span><span class="book-form-control"><span class="book-form-static">由系统按总库存与借出情况计算</span></span></div>
      </div>
    </section>
    <p class="book-form-note">带 * 为必填项，请核对 ISBN 与库存数量后提交</p>
    <div class="book-form-actions">
      <a class="book-btn-ghost" href="${pageContext.request.contextPath}/admin/books">取消</a>
      <button class="book-btn-primary" type="submit">保存</button>
    </div>
  </form>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
