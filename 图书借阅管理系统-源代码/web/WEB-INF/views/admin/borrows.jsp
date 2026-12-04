<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>图书借阅管理系统 · <c:out value="${homeTitle}"/></title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/management.css"><script defer src="${pageContext.request.contextPath}/static/js/workspace.js"></script></head>
<body class="workspace-body"><c:set var="workspaceSection" value="borrows"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main">
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<c:if test="${not empty message}"><div class="notice error" role="alert"><c:out value="${message}"/></div></c:if>
<c:choose>
<c:when test="${not empty borrow}">
<div class="workspace-heading"><div><h1>借阅详情</h1><p class="workspace-subtitle">借阅编号 <c:out value="${borrow.borrowId}"/></p></div><a class="workspace-button" href="${pageContext.request.contextPath}/admin/borrows">返回列表</a></div>
<section class="workspace-panel" aria-label="借阅记录详情"><dl class="borrow-detail">
<div><dt>图书</dt><dd><c:out value="${borrow.bookTitle}"/> <small>编号 <c:out value="${borrow.bookId}"/></small></dd></div>
<div><dt>读者</dt><dd><c:out value="${borrow.readerName}"/> <small>编号 <c:out value="${borrow.readerId}"/></small></dd></div>
<div><dt>借出时间</dt><dd><c:out value="${borrow.borrowTimeText}"/></dd></div><div><dt>应还日期</dt><dd><c:out value="${borrow.dueDate}"/></dd></div>
<div><dt>归还时间</dt><dd><c:choose><c:when test="${not empty borrow.returnTime}"><c:out value="${borrow.returnTimeText}"/></c:when><c:otherwise>尚未归还</c:otherwise></c:choose></dd></div>
<div><dt>状态</dt><dd><c:choose><c:when test="${borrow.state == 'BORROWING' and borrow.overdueDays gt 0}">逾期，已逾期 <c:out value="${borrow.overdueDays}"/> 天</c:when><c:when test="${borrow.state == 'BORROWING'}">借阅中</c:when><c:otherwise>已归还</c:otherwise></c:choose></dd></div>
<div><dt>续借次数</dt><dd><c:out value="${borrow.renewCount}"/></dd></div><div><dt>罚金估算</dt><dd>¥<c:out value="${borrow.estimatedFine}"/></dd></div>
<div><dt>归档</dt><dd>${borrow.archived ? '已归档' : '未归档'}</dd></div>
</dl>
<c:if test="${borrow.state == 'BORROWING'}"><div class="workspace-actions">
<form method="post" action="${pageContext.request.contextPath}/admin/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button class="primary" type="submit">办理归还</button></form>
<form method="post" action="${pageContext.request.contextPath}/admin/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button type="submit">办理续借</button></form>
</div></c:if>
<c:if test="${borrow.state == 'RETURNED' and not borrow.archived}"><form class="workspace-actions" method="post" action="${pageContext.request.contextPath}/admin/borrow/archive"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button type="submit">归档记录</button></form></c:if>
</section>
</c:when>
<c:when test="${borrowCreate}">
<div class="workspace-heading"><div><h1>办理借书</h1><p class="workspace-subtitle">选择审核通过且启用的读者，以及当前上架且有库存的图书。</p></div><a class="workspace-button" href="${pageContext.request.contextPath}/admin/borrows">返回列表</a></div>
<section class="edit-card borrow-create-card"><form class="edit-form" method="post" action="${pageContext.request.contextPath}/admin/borrow">
<label class="workspace-field">读者<select name="readerId" required><option value="">请选择读者</option><c:forEach var="reader" items="${readers}"><option value="${reader.readerId}" ${form.readerId == reader.readerId ? 'selected' : ''}><c:out value="${reader.name}"/>（<c:out value="${reader.readerNo}"/>）</option></c:forEach></select></label>
<label class="workspace-field">图书<select name="bookId" required><option value="">请选择图书</option><c:forEach var="bookOption" items="${books}"><option value="${bookOption.id}" ${form.bookId == bookOption.id ? 'selected' : ''}><c:out value="${bookOption.title}"/> · <c:out value="${bookOption.isbn}"/> · 可借 <c:out value="${bookOption.availableStock}"/> 本</option></c:forEach></select></label>
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
<c:if test="${empty readers}"><p class="workspace-help">当前没有符合条件的读者。</p></c:if><c:if test="${empty books}"><p class="workspace-help">当前没有可借图书。</p></c:if>
<div class="workspace-actions"><button class="primary" type="submit" ${empty readers or empty books ? 'disabled' : ''}>确认借出</button><a class="workspace-button" href="${pageContext.request.contextPath}/admin/borrows">取消</a></div>
</form></section>
</c:when>
<c:otherwise>
<div class="workspace-heading"><div><h1>借阅管理</h1><p class="workspace-subtitle">查询借阅记录并办理借书、归还、续借和归档。</p></div><a class="workspace-button primary" href="${pageContext.request.contextPath}/admin/borrows?mode=create">办理借书</a></div>
<form class="workspace-toolbar" method="get" action="${pageContext.request.contextPath}/admin/borrows">
<label>借阅状态<select name="state"><option value="">全部状态</option><option value="BORROWING" ${query.state == 'BORROWING' ? 'selected' : ''}>借阅中</option><option value="RETURNED" ${query.state == 'RETURNED' ? 'selected' : ''}>已归还</option></select></label>
<label>逾期筛选<select name="overdueOnly"><option value="false" ${not query.overdueOnly ? 'selected' : ''}>全部</option><option value="true" ${query.overdueOnly ? 'selected' : ''}>当前逾期</option></select></label>
<label>读者编号<input name="readerId" inputmode="numeric" pattern="[0-9]+" value="<c:out value='${query.readerId}'/>" placeholder="全部读者"></label>
<label>记录范围<select name="archived"><option value="false" ${not query.archived ? 'selected' : ''}>未归档</option><option value="true" ${query.archived ? 'selected' : ''}>已归档</option></select></label>
<label>每页条数<select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label>
<button class="primary" type="submit">查询</button><a href="${pageContext.request.contextPath}/admin/borrows">重置</a>
</form>
<div class="workspace-table-scroll"><table class="workspace-table borrow-table"><thead><tr><th>图书</th><th>读者</th><th>借出时间</th><th>应还日期</th><th>状态 / 逾期</th><th>续借</th><th>罚金估算</th><th>操作</th></tr></thead><tbody>
<c:forEach var="item" items="${result.items}"><tr><td><strong><c:out value="${item.bookTitle}"/></strong><small>借阅 #<c:out value="${item.borrowId}"/> · 图书 #<c:out value="${item.bookId}"/></small></td><td><c:out value="${item.readerName}"/><small>读者 #<c:out value="${item.readerId}"/></small></td><td><c:out value="${item.borrowTimeText}"/></td><td><c:out value="${item.dueDate}"/></td>
<td><c:choose><c:when test="${item.state == 'BORROWING' and item.overdueDays gt 0}"><span class="status-label borrow-overdue">逾期 ${item.overdueDays} 天</span></c:when><c:when test="${item.state == 'BORROWING'}"><span class="status-label">借阅中</span></c:when><c:otherwise><span class="status-label borrow-returned">已归还</span></c:otherwise></c:choose></td><td><c:out value="${item.renewCount}"/> 次</td><td>¥<c:out value="${item.estimatedFine}"/></td>
<td><div class="borrow-row-actions"><a href="${pageContext.request.contextPath}/admin/borrows?mode=detail&amp;id=${item.borrowId}">详情</a><c:if test="${item.state == 'BORROWING'}"><form method="post" action="${pageContext.request.contextPath}/admin/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button type="submit">归还</button></form><form method="post" action="${pageContext.request.contextPath}/admin/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button type="submit">续借</button></form></c:if><c:if test="${item.state == 'RETURNED' and not item.archived}"><form method="post" action="${pageContext.request.contextPath}/admin/borrow/archive"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button type="submit">归档</button></form></c:if></div></td></tr></c:forEach>
<c:if test="${empty result.items}"><tr><td class="workspace-empty-cell" colspan="8"><div class="workspace-empty"><strong>没有符合条件的借阅记录</strong><p>调整筛选条件后重试。</p></div></td></tr></c:if>
</tbody></table></div>
<nav class="workspace-pagination" aria-label="借阅分页"><span>共 <c:out value="${result.total}"/> 条，第 <c:out value="${result.page}"/> / <c:out value="${result.totalPages}"/> 页</span>
<c:if test="${result.page gt 1}"><a href="${pageContext.request.contextPath}/admin/borrows?page=${result.page - 1}&amp;pageSize=${result.pageSize}&amp;state=${query.state}&amp;overdueOnly=${query.overdueOnly}<c:if test='${not empty query.readerId}'>&amp;readerId=${query.readerId}</c:if>&amp;archived=${query.archived}">上一页</a></c:if>
<c:if test="${result.page lt result.totalPages}"><a href="${pageContext.request.contextPath}/admin/borrows?page=${result.page + 1}&amp;pageSize=${result.pageSize}&amp;state=${query.state}&amp;overdueOnly=${query.overdueOnly}<c:if test='${not empty query.readerId}'>&amp;readerId=${query.readerId}</c:if>&amp;archived=${query.archived}">下一页</a></c:if></nav>
</c:otherwise></c:choose>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
