<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 图书详情</title><%@ include file="head.jspf" %></head>
<body class="workspace-body books-admin detail-admin"><c:set var="workspaceSection" value="${principal.role == 'ADMIN' ? 'books' : 'catalog'}"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="detail-page">
  <nav class="detail-crumb"><a href="${pageContext.request.contextPath}${adminBooks ? '/admin/books' : '/books'}">${adminBooks ? '图书管理' : '图书检索'}</a><span>/</span><span>图书详情</span></nav>
  <div class="detail-head">
    <h1>图书详情</h1>
    <div class="detail-head-actions">
      <a class="detail-btn ghost" href="${pageContext.request.contextPath}${adminBooks ? '/admin/books' : '/books'}">返回列表</a>
      <c:if test="${adminBooks}"><a class="detail-btn primary" href="${pageContext.request.contextPath}/admin/books?mode=edit&amp;id=${book.id}">编辑图书</a></c:if>
    </div>
  </div>
  <section class="detail-card detail-summary">
    <div class="detail-cover"><c:choose><c:when test="${not empty book.coverUrl}"><img src="${pageContext.request.contextPath}${book.coverUrl}" alt="《<c:out value='${book.title}'/>》封面"></c:when><c:otherwise><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5.5A1.5 1.5 0 0 1 5.5 4H19v16H5.5A1.5 1.5 0 0 1 4 18.5z"/><path d="M8 4v16"/></svg></c:otherwise></c:choose><span class="detail-cover-badge ${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '' : 'is-off'}">${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '可借' : '不可借'}</span></div>
    <div class="detail-main">
      <h2><c:out value="${book.title}"/></h2>
      <p class="detail-sub">作者：<c:out value="${book.author}"/></p>
      <p class="detail-sub">类别：<c:out value="${book.categoryName}"/></p>
      <span class="detail-badge ${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '' : 'is-off'}">${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '可借' : '不可借'}</span>
    </div>
    <dl class="detail-grid">
      <div><dt>书名</dt><dd><c:out value="${book.title}"/></dd></div>
      <div><dt>作者</dt><dd><c:out value="${book.author}"/></dd></div>
      <div><dt>ISBN</dt><dd><c:out value="${book.isbn}"/></dd></div>
      <div><dt>出版社</dt><dd><c:out value="${book.publisher}"/></dd></div>
      <div><dt>分类</dt><dd><c:out value="${book.categoryName}"/></dd></div>
      <div><dt>状态</dt><dd>${book.status == 'ON_SHELF' ? '上架' : '下架'}</dd></div>
    </dl>
  </section>
  <section class="detail-card">
    <h2 class="detail-section-title">状态与库存</h2>
    <div class="detail-chips">
      <span class="detail-chip"><i class="dot ${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '' : 'is-off'}"></i>当前状态 <b>${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '可借' : '不可借'}</b></span>
      <span class="detail-chip">总库存 <b>${book.totalStock}</b></span>
      <span class="detail-chip">可借数量 <b>${book.availableStock}</b></span>
      <span class="detail-chip">已借数量 <b>${book.totalStock - book.availableStock}</b></span>
      <span class="detail-note">${book.availableStock gt 0 and book.status == 'ON_SHELF' ? '库存充足，可正常借阅' : '当前不可借阅'}</span>
    </div>
  </section>
  <div class="detail-actions">
    <a class="detail-btn ghost" href="${pageContext.request.contextPath}${adminBooks ? '/admin/books' : '/books'}">返回列表</a>
    <c:if test="${adminBooks}"><a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/books?mode=edit&amp;id=${book.id}">编辑信息</a></c:if>
    <c:if test="${principal.role == 'READER'}"><c:choose><c:when test="${book.availableStock gt 0 and readerAccount.approvalStatus == 'APPROVED' and readerAccount.readerEnabled}">
      <form class="workspace-actions" method="post" action="${pageContext.request.contextPath}/reader/borrow"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="bookId" value="${book.id}"><button class="primary" type="submit">借阅此书</button></form>
    </c:when><c:when test="${book.availableStock le 0}"><p class="status-help">当前没有可借库存。</p></c:when><c:otherwise><p class="status-help">当前读者资格不可借书。</p></c:otherwise></c:choose></c:if>
  </div>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
