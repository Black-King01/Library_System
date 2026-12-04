<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${adminBooks ? '图书管理' : '图书检索'}</title><%@ include file="head.jspf" %></head>
<body class="workspace-body"><c:set var="workspaceSection" value="${principal.role == 'ADMIN' ? 'books' : 'catalog'}"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main book-main"><div class="book-heading"><div><h1>${adminBooks ? '图书管理' : '图书检索'}</h1><p class="muted">${adminBooks ? '维护书目、分类、库存和上架状态' : '检索当前上架的图书，查看书目信息与可借库存'}</p></div>
<c:if test="${adminBooks}"><a class="action-link" href="${pageContext.request.contextPath}/admin/books?mode=create">新增图书</a></c:if></div>
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<form class="filters book-filters" method="get" action="${pageContext.request.contextPath}${basePath}">
<label>关键词<input name="keyword" maxlength="100" placeholder="书名、作者或ISBN" value="<c:out value='${query.keyword}'/>"></label>
<label>分类<select name="categoryId"><option value="">全部分类</option><c:forEach var="category" items="${categories}"><option value="${category.id}" ${query.categoryId == category.id ? 'selected' : ''}><c:out value="${category.name}"/>${category.enabled ? '' : '（停用）'}</option></c:forEach></select></label>
<c:if test="${adminBooks}"><label>图书状态<select name="status"><option value="">全部状态</option><option value="ON_SHELF" ${query.status == 'ON_SHELF' ? 'selected' : ''}>上架</option><option value="OFF_SHELF" ${query.status == 'OFF_SHELF' ? 'selected' : ''}>下架</option></select></label></c:if>
<label>每页条数<select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label>
<button class="primary" type="submit">查询</button><a href="${pageContext.request.contextPath}${basePath}">重置</a></form>
<div class="table-wrap"><table class="book-table"><thead><tr><th>书名 / ISBN</th><th>作者 / 出版社</th><th>分类</th><th>可借 / 总库存</th><th>状态</th><th>操作</th></tr></thead><tbody>
<c:forEach var="book" items="${result.items}"><tr data-book-id="${book.id}">
<td><strong><c:out value="${book.title}"/></strong><br><span class="muted"><c:out value="${book.isbn}"/></span></td>
<td><c:out value="${book.author}"/><br><span class="muted"><c:out value="${book.publisher}"/></span></td><td><c:out value="${book.categoryName}"/></td>
<td data-book-stock>${book.availableStock} / ${book.totalStock}</td><td><span class="status-label">${book.status == 'ON_SHELF' ? '上架' : '下架'}</span></td>
<td><div class="book-actions"><a class="action-link" href="${pageContext.request.contextPath}${basePath}?mode=detail&amp;id=${book.id}">详情</a>
<c:if test="${adminBooks}"><a class="action-link" href="${pageContext.request.contextPath}/admin/books?mode=edit&amp;id=${book.id}">编辑</a>
<form method="post" action="${pageContext.request.contextPath}/admin/book/status" data-confirm="确认${book.status == 'ON_SHELF' ? '下架' : '上架'}《<c:out value='${book.title}'/>》？">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${book.id}"><input type="hidden" name="status" value="${book.status == 'ON_SHELF' ? 'OFF_SHELF' : 'ON_SHELF'}"><button type="submit">${book.status == 'ON_SHELF' ? '下架' : '上架'}</button></form>
<form method="post" action="${pageContext.request.contextPath}/admin/book/delete" data-confirm="确认删除《<c:out value='${book.title}'/>》？有未归还借阅时不能删除，有历史记录时保留历史并逻辑删除。">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${book.id}"><button type="submit" class="book-danger">删除</button></form></c:if></div></td></tr></c:forEach>
<c:if test="${empty result.items}"><tr><td colspan="6">${result.total == 0 ? '没有符合条件的图书。' : '该页没有记录，请返回有效页码。'}</td></tr></c:if>
</tbody></table></div>
<%@ include file="pagination.jspf" %>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
