<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 图书详情</title><%@ include file="head.jspf" %></head>
<body class="workspace-body"><c:set var="workspaceSection" value="${principal.role == 'ADMIN' ? 'books' : 'catalog'}"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main book-main"><h1>图书详情</h1><section class="edit-card"><h2><c:out value="${book.title}"/></h2>
<dl class="book-details"><dt>ISBN</dt><dd><c:out value="${book.isbn}"/></dd><dt>作者</dt><dd><c:out value="${book.author}"/></dd><dt>出版社</dt><dd><c:out value="${book.publisher}"/></dd><dt>分类</dt><dd><c:out value="${book.categoryName}"/></dd><dt>可借 / 总库存</dt><dd>${book.availableStock} / ${book.totalStock}</dd><dt>状态</dt><dd>${book.status == 'ON_SHELF' ? '上架' : '下架'}</dd></dl>
<p class="status-help">封面展示：该功能接口尚未实现。</p><div class="book-actions"><a class="action-link" href="${pageContext.request.contextPath}${adminBooks ? '/admin/books' : '/books'}">返回图书列表</a>
<c:if test="${adminBooks}"><a class="action-link" href="${pageContext.request.contextPath}/admin/books?mode=edit&amp;id=${book.id}">编辑</a></c:if></div>
<c:if test="${principal.role == 'READER'}"><c:choose><c:when test="${book.availableStock gt 0 and readerAccount.approvalStatus == 'APPROVED' and readerAccount.readerEnabled}">
<form class="workspace-actions" method="post" action="${pageContext.request.contextPath}/reader/borrow"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="bookId" value="${book.id}"><button class="primary" type="submit">借阅此书</button></form>
</c:when><c:when test="${book.availableStock le 0}"><p class="status-help">当前没有可借库存。</p></c:when><c:otherwise><p class="status-help">当前读者资格不可借书。</p></c:otherwise></c:choose></c:if>
</section></main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
