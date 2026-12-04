<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>图书借阅管理系统 · <c:out value="${homeTitle}"/></title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/management.css"><script defer src="${pageContext.request.contextPath}/static/js/workspace.js"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body class="workspace-body"><c:set var="workspaceSection" value="borrows"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main">
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<c:if test="${not empty readerAccount}"><section class="workspace-qualification" aria-label="读者资格"><div><span>审核状态</span><strong><c:out value="${readerAccount.approvalLabel}"/></strong></div><div><span>档案状态</span><strong>${readerAccount.readerEnabled ? '启用' : '停用'}</strong></div>
<c:if test="${not empty readerAccount.approvalNote}"><p>审核说明：<c:out value="${readerAccount.approvalNote}"/></p></c:if>
<c:if test="${not canRenew}"><p>当前不能新借或续借；已有借阅仍可归还。</p></c:if></section></c:if>
<c:choose>
<c:when test="${not empty borrow}">
<div class="workspace-heading"><div><h1>借阅详情</h1><p class="workspace-subtitle">借阅编号 <c:out value="${borrow.borrowId}"/></p></div><a class="workspace-button" href="${pageContext.request.contextPath}/reader/borrows">返回我的借阅</a></div>
<section class="workspace-panel" aria-label="本人借阅记录详情"><dl class="borrow-detail">
<div><dt>图书</dt><dd><c:out value="${borrow.bookTitle}"/> <small>图书编号 <c:out value="${borrow.bookId}"/></small></dd></div>
<div><dt>借出时间</dt><dd><c:out value="${borrow.borrowTimeText}"/></dd></div><div><dt>应还日期</dt><dd><c:out value="${borrow.dueDate}"/></dd></div>
<div><dt>归还时间</dt><dd><c:choose><c:when test="${not empty borrow.returnTime}"><c:out value="${borrow.returnTimeText}"/></c:when><c:otherwise>尚未归还</c:otherwise></c:choose></dd></div>
<div><dt>状态</dt><dd><c:choose><c:when test="${borrow.state == 'BORROWING' and borrow.overdueDays gt 0}">逾期，已逾期 <c:out value="${borrow.overdueDays}"/> 天</c:when><c:when test="${borrow.state == 'BORROWING'}">借阅中</c:when><c:otherwise>已归还</c:otherwise></c:choose></dd></div>
<div><dt>续借次数</dt><dd><c:out value="${borrow.renewCount}"/></dd></div><div><dt>罚金估算</dt><dd>¥<c:out value="${borrow.estimatedFine}"/></dd></div>
</dl><c:if test="${borrow.state == 'BORROWING'}"><div class="workspace-actions">
<form method="post" action="${pageContext.request.contextPath}/reader/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button class="primary" type="submit">归还图书</button></form>
<c:if test="${canRenew}"><form method="post" action="${pageContext.request.contextPath}/reader/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button type="submit">续借</button></form></c:if>
</div></c:if></section>
</c:when>
<c:otherwise>
<div class="workspace-heading"><div><h1>我的借阅</h1><p class="workspace-subtitle">查看本人借阅、应还日期与续借状态。</p></div><a class="workspace-button primary" href="${pageContext.request.contextPath}/books">浏览图书</a></div>
<form class="workspace-toolbar" method="get" action="${pageContext.request.contextPath}/reader/borrows">
<label>借阅状态<select name="state"><option value="">全部状态</option><option value="BORROWING" ${query.state == 'BORROWING' ? 'selected' : ''}>借阅中</option><option value="RETURNED" ${query.state == 'RETURNED' ? 'selected' : ''}>已归还</option></select></label>
<label>逾期筛选<select name="overdueOnly"><option value="false" ${not query.overdueOnly ? 'selected' : ''}>全部记录</option><option value="true" ${query.overdueOnly ? 'selected' : ''}>当前逾期</option></select></label>
<label>每页条数<select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label>
<button class="primary" type="submit">查询</button><a href="${pageContext.request.contextPath}/reader/borrows">重置</a></form>
<div class="workspace-table-scroll"><table class="workspace-table borrow-table"><thead><tr><th>图书</th><th>借出时间</th><th>应还日期</th><th>归还时间</th><th>状态 / 逾期</th><th>续借次数</th><th>罚金估算</th><th>操作</th></tr></thead><tbody>
<c:forEach var="item" items="${result.items}"><tr><td><strong><c:out value="${item.bookTitle}"/></strong><small>借阅 #<c:out value="${item.borrowId}"/> · 图书 #<c:out value="${item.bookId}"/></small></td><td><c:out value="${item.borrowTimeText}"/></td><td><c:out value="${item.dueDate}"/></td><td><c:choose><c:when test="${not empty item.returnTime}"><c:out value="${item.returnTimeText}"/></c:when><c:otherwise>—</c:otherwise></c:choose></td>
<td><c:choose><c:when test="${item.state == 'BORROWING' and item.overdueDays gt 0}"><span class="status-label borrow-overdue">逾期 ${item.overdueDays} 天</span></c:when><c:when test="${item.state == 'BORROWING'}"><span class="status-label">借阅中</span></c:when><c:otherwise><span class="status-label borrow-returned">已归还</span></c:otherwise></c:choose></td><td><c:out value="${item.renewCount}"/> 次</td><td>¥<c:out value="${item.estimatedFine}"/></td>
<td><div class="borrow-row-actions"><a href="${pageContext.request.contextPath}/reader/borrows?mode=detail&amp;id=${item.borrowId}">详情</a><c:if test="${item.state == 'BORROWING'}"><form method="post" action="${pageContext.request.contextPath}/reader/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button type="submit">归还</button></form><c:if test="${canRenew}"><form method="post" action="${pageContext.request.contextPath}/reader/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button type="submit">续借</button></form></c:if></c:if></div></td></tr></c:forEach>
<c:if test="${empty result.items}"><tr><td class="workspace-empty-cell" colspan="8"><div class="workspace-empty"><strong>当前筛选下没有借阅记录</strong><p>可前往图书检索查看上架图书。</p><a class="workspace-button" href="${pageContext.request.contextPath}/books">图书检索</a></div></td></tr></c:if>
</tbody></table></div>
<nav class="workspace-pagination" aria-label="我的借阅分页"><span>共 <c:out value="${result.total}"/> 条，第 <c:out value="${result.page}"/> / <c:out value="${result.totalPages}"/> 页</span>
<c:if test="${result.page gt 1}"><a href="${pageContext.request.contextPath}/reader/borrows?page=${result.page - 1}&amp;pageSize=${result.pageSize}&amp;state=${query.state}&amp;overdueOnly=${query.overdueOnly}">上一页</a></c:if>
<c:if test="${result.page lt result.totalPages}"><a href="${pageContext.request.contextPath}/reader/borrows?page=${result.page + 1}&amp;pageSize=${result.pageSize}&amp;state=${query.state}&amp;overdueOnly=${query.overdueOnly}">下一页</a></c:if></nav>
</c:otherwise></c:choose>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
