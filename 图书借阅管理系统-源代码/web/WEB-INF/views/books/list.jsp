<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${adminBooks ? '图书管理' : '图书检索'}</title><%@ include file="head.jspf" %><c:if test="${not adminBooks}"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/stats.css?v=20261208a"></c:if></head>
<body class="workspace-body${adminBooks ? ' books-admin' : ' stats-dashboard'}">
<c:set var="workspaceSection" value="${principal.role == 'ADMIN' ? 'books' : 'catalog'}"/>
<c:set var="showTopnav" value="true"/>
<%@ include file="../common/workspace-header.jspf" %>
<c:choose>
<c:when test="${adminBooks}">
<main class="books-main">
  <div class="books-page-head"><div><h1>图书管理</h1><p>维护书目、分类、库存与上架状态</p></div></div>
  <c:if test="${not empty sessionScope.flash}"><div class="books-flash" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
  <section class="books-panel">
    <div class="books-toolbar">
      <form class="books-filters" method="get" action="${pageContext.request.contextPath}/admin/books">
        <div class="books-search">
          <svg class="books-search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.2-3.2"/></svg>
          <input name="keyword" maxlength="100" placeholder="请输入书名、作者或ISBN" value="<c:out value='${query.keyword}'/>">
        </div>
        <select name="categoryId" class="books-select" aria-label="分类"><option value="">全部分类</option><c:forEach var="category" items="${categories}"><option value="${category.id}" ${query.categoryId == category.id ? 'selected' : ''}><c:out value="${category.name}"/>${category.enabled ? '' : '（停用）'}</option></c:forEach></select>
        <select name="status" class="books-select" aria-label="图书状态"><option value="">全部状态</option><option value="ON_SHELF" ${query.status == 'ON_SHELF' ? 'selected' : ''}>上架</option><option value="OFF_SHELF" ${query.status == 'OFF_SHELF' ? 'selected' : ''}>下架</option></select>
        <input type="hidden" name="pageSize" value="${result.pageSize}">
        <button type="submit" class="books-query">查询</button>
        <a class="books-reset" href="${pageContext.request.contextPath}/admin/books">重置</a>
      </form>
      <a class="books-new" href="${pageContext.request.contextPath}/admin/books?mode=create">新增图书</a>
    </div>
    <div class="books-table-wrap">
      <table class="books-table">
        <thead><tr><th scope="col">图书编号</th><th scope="col">封面</th><th scope="col">书名</th><th scope="col">作者</th><th scope="col">出版社</th><th scope="col">分类</th><th scope="col">ISBN</th><th scope="col">库存数量</th><th scope="col">可借数量</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
        <tbody>
        <c:forEach var="book" items="${result.items}"><tr data-book-id="${book.id}">
          <td class="books-id">${book.id}</td>
          <td><c:choose><c:when test="${not empty book.coverUrl}"><img class="books-cover-img" src="${pageContext.request.contextPath}${book.coverUrl}" alt="《<c:out value='${book.title}'/>》封面" loading="lazy"></c:when><c:otherwise><span class="books-cover" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M5 4.5A1.5 1.5 0 0 1 6.5 3H19v18H6.5A1.5 1.5 0 0 1 5 19.5z"/><path d="M5 17.5h14"/></svg></span></c:otherwise></c:choose></td>
          <td class="books-title"><c:out value="${book.title}"/></td>
          <td><c:out value="${book.author}"/></td>
          <td><c:out value="${book.publisher}"/></td>
          <td><span class="books-cat"><c:out value="${book.categoryName}"/></span></td>
          <td class="books-isbn"><c:out value="${book.isbn}"/></td>
          <td class="books-num">${book.totalStock}</td>
          <td class="books-num">${book.availableStock}</td>
          <td><span class="books-status ${book.status == 'ON_SHELF' ? 'is-on' : 'is-off'}">${book.status == 'ON_SHELF' ? '上架' : '下架'}</span></td>
          <td><div class="books-actions">
            <a class="books-link" href="${pageContext.request.contextPath}/admin/books?mode=detail&amp;id=${book.id}">详情</a>
            <a class="books-link is-edit" href="${pageContext.request.contextPath}/admin/books?mode=edit&amp;id=${book.id}">编辑</a>
            <form method="post" action="${pageContext.request.contextPath}/admin/book/status" data-confirm="确认${book.status == 'ON_SHELF' ? '下架' : '上架'}《<c:out value='${book.title}'/>》？"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${book.id}"><input type="hidden" name="status" value="${book.status == 'ON_SHELF' ? 'OFF_SHELF' : 'ON_SHELF'}"><button type="submit" class="books-link is-toggle">${book.status == 'ON_SHELF' ? '下架' : '上架'}</button></form>
            <form method="post" action="${pageContext.request.contextPath}/admin/book/delete" data-confirm="确认删除《<c:out value='${book.title}'/>》？有未归还借阅时不能删除，有历史记录时保留历史并逻辑删除。"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${book.id}"><button type="submit" class="books-link is-danger">删除</button></form>
          </div></td>
        </tr></c:forEach>
        <c:if test="${empty result.items}"><tr><td colspan="11" class="books-empty">${result.total == 0 ? '没有符合条件的图书。' : '该页没有记录，请返回有效页码。'}</td></tr></c:if>
        </tbody>
      </table>
    </div>
    <%@ include file="pagination.jspf" %>
  </section>
</main>
</c:when>
<c:otherwise>
<main class="management-main book-main reader-search">
<style>
.reader-search{margin:0;max-width:none;padding:20px 18px 26px}
.stats-dashboard .workspace-nav-link[data-workspace-section="catalog"]{background:#e9f5f3;color:#0d5c5a}
.stats-dashboard .workspace-nav-link[data-workspace-section="catalog"]::before{background:#0d5c5a;width:3px}
.reader-search .rs-layout{display:grid;grid-template-columns:minmax(0,1fr) 300px;gap:16px;align-items:start;margin-top:14px}
.reader-search .rs-panel{background:#fff;border:1px solid #e7ecea;border-radius:12px;overflow:hidden}
.reader-search .rs-panel h3{margin:0;padding:13px 16px;font-size:17px;border-bottom:1px solid #e7ecea;color:#14201f}
.reader-search .rs-preview{padding:16px}
.reader-search .rs-preview h4{margin:0 0 6px;font-size:19px;color:#14201f}
.reader-search .rs-meta{margin:2px 0;color:#6b7280;font-size:15px}
.reader-search .rs-row{display:flex;justify-content:space-between;gap:10px;padding:7px 0;border-bottom:1px dashed #eef2f1;font-size:16px}
.reader-search .rs-row span:last-child{color:#0d5c5a;font-weight:600;text-align:right}
.reader-search .rs-apply{display:block;margin-top:14px;padding:11px;border-radius:8px;background:#0d5c5a;color:#fff;text-align:center;text-decoration:none;font-size:16px}
@media (max-width:1100px){.reader-search .rs-layout{grid-template-columns:1fr}}
</style>
<section class="search-hero">
<div class="search-hero-copy"><h1>图书检索</h1><p>按书名、作者、ISBN 或分类查找馆藏图书</p></div>
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<form class="search-bar" method="get" action="${pageContext.request.contextPath}${basePath}">
<label>关键词<input name="keyword" maxlength="100" placeholder="书名、作者或ISBN" value="<c:out value='${query.keyword}'/>"></label>
<label>分类<select name="categoryId"><option value="">全部分类</option><c:forEach var="category" items="${categories}"><option value="${category.id}" ${query.categoryId == category.id ? 'selected' : ''}><c:out value="${category.name}"/>${category.enabled ? '' : '（停用）'}</option></c:forEach></select></label>
<label>每页条数<select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label>
<button class="primary" type="submit">搜索</button><a href="${pageContext.request.contextPath}${basePath}">重置</a></form>
</section>
<div class="search-chips"><a class="chip ${empty query.categoryId ? 'is-on' : ''}" href="${pageContext.request.contextPath}${basePath}">全部</a><c:forEach var="category" items="${categories}"><a class="chip ${query.categoryId == category.id ? 'is-on' : ''}" href="${pageContext.request.contextPath}${basePath}?categoryId=${category.id}"><c:out value="${category.name}"/></a></c:forEach></div>
<div class="rs-layout"><section class="search-results">
<div class="search-results-head"><h2>检索结果</h2><span>共找到 <c:out value="${result.total}"/> 本图书</span></div>
<div class="table-wrap"><table class="book-table"><thead><tr><th>书名 / ISBN</th><th>作者 / 出版社</th><th>分类</th><th>可借 / 总库存</th><th>状态</th><th>操作</th></tr></thead><tbody>
<c:forEach var="book" items="${result.items}"><tr data-book-id="${book.id}">
<td><strong><c:out value="${book.title}"/></strong><br><span class="muted"><c:out value="${book.isbn}"/></span></td>
<td><c:out value="${book.author}"/><br><span class="muted"><c:out value="${book.publisher}"/></span></td><td><c:out value="${book.categoryName}"/></td>
<td data-book-stock>${book.availableStock} / ${book.totalStock}</td><td><span class="status-label">${book.status == 'ON_SHELF' ? '上架' : '下架'}</span></td>
<td><div class="book-actions"><a class="action-link" href="${pageContext.request.contextPath}${basePath}?mode=detail&amp;id=${book.id}">详情</a></div></td></tr></c:forEach>
<c:if test="${empty result.items}"><tr><td colspan="6">${result.total == 0 ? '没有符合条件的图书。' : '该页没有记录，请返回有效页码。'}</td></tr></c:if>
</tbody></table></div>
<%@ include file="pagination.jspf" %>
</section>
<aside class="rs-panel"><h3>图书详情预览</h3>
<c:choose><c:when test="${not empty result.items}"><c:set var="pv" value="${result.items[0]}"/>
<div class="rs-preview">
<h4><c:out value="${pv.title}"/></h4>
<p class="rs-meta"><c:out value="${pv.author}"/></p>
<p class="rs-meta"><c:out value="${pv.publisher}"/></p>
<div class="rs-row"><span>ISBN</span><span><c:out value="${pv.isbn}"/></span></div>
<div class="rs-row"><span>分类</span><span><c:out value="${pv.categoryName}"/></span></div>
<div class="rs-row"><span>状态</span><span>${pv.status == 'ON_SHELF' ? '可借' : '下架'}</span></div>
<div class="rs-row"><span>库存</span><span>${pv.availableStock} / ${pv.totalStock}</span></div>
<a class="rs-apply" href="${pageContext.request.contextPath}${basePath}?mode=detail&amp;id=${pv.id}">借阅申请</a>
</div></c:when><c:otherwise><div class="rs-preview"><p class="rs-meta">暂无图书可预览。</p></div></c:otherwise></c:choose>
</aside>
</div>
</main>
</c:otherwise>
</c:choose>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
