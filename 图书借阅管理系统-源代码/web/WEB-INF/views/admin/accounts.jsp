<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>图书借阅管理系统 · ${reviewMode ? '读者审核' : '读者账号管理'}</title><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/management.css"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css"><script defer src="${pageContext.request.contextPath}/static/js/workspace.js"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body class="workspace-body"><c:set var="workspaceSection" value="${reviewMode ? 'reviews' : 'accounts'}"/>
<%@ include file="../common/workspace-header.jspf" %>
<main class="management-main"><h1>${reviewMode ? '读者审核' : '读者账号管理'}</h1>
<p class="muted">${reviewMode ? '审核决定借阅资格；拒绝时请填写原因。' : '分别管理账号启停、档案启停、逻辑删除和审核资格。'}</p>
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<c:if test="${not empty message}"><div class="notice error" role="alert"><c:out value="${message}"/></div></c:if>
<form class="filters" method="get" action="${pageContext.request.contextPath}${listPath}">
<label>检索<input name="keyword" maxlength="100" placeholder="用户名、姓名或读者号" value="<c:out value='${keyword}'/>"></label>
<label>审核状态<select name="approvalStatus"><option value="">全部审核状态</option><option value="PENDING" ${approvalFilter == 'PENDING' ? 'selected' : ''}>待审核</option><option value="APPROVED" ${approvalFilter == 'APPROVED' ? 'selected' : ''}>审核通过</option><option value="REJECTED" ${approvalFilter == 'REJECTED' ? 'selected' : ''}>审核拒绝</option></select></label>
<label>删除状态<select name="deleted"><option value="false" ${deletedFilter == 'false' ? 'selected' : ''}>未删除</option><option value="true" ${deletedFilter == 'true' ? 'selected' : ''}>已删除</option><option value="all" ${deletedFilter == 'all' ? 'selected' : ''}>全部</option></select></label>
<label>每页条数<select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label>
<button class="primary" type="submit">查询</button></form>
<div class="table-wrap"><table><thead><tr><th>读者账号</th><th>姓名 / 读者号</th><th>账号状态</th><th>档案状态</th><th>删除状态</th><th>审核资格</th><th>操作</th></tr></thead><tbody>
<c:forEach var="item" items="${result.items}"><tr>
<td class="account-cell"><c:out value="${item.username}"/><br><span class="muted">账号ID：${item.userId}</span></td>
<td class="account-cell"><c:out value="${item.name}"/><br><span class="muted"><c:out value="${item.readerNo}"/></span></td>
<td>${item.enabled ? '启用' : '停用'}</td><td>${item.readerEnabled ? '启用' : '停用'}</td><td>${item.deleted ? '已删除' : '未删除'}</td>
<td><span class="status-label"><c:out value="${item.approvalLabel}"/></span><c:if test="${not empty item.approvalNote}"><p><c:out value="${item.approvalNote}"/></p></c:if></td>
<td><c:choose><c:when test="${reviewMode and not item.deleted}">
<form class="review-form" method="post" action="${pageContext.request.contextPath}/admin/reader/approve">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="readerId" value="${item.readerId}">
<label>审核原因<input name="approvalNote" maxlength="200" placeholder="拒绝时必填" value="<c:out value='${item.approvalNote}'/>"></label>
<div class="review-actions"><button class="primary" type="submit" name="approvalStatus" value="APPROVED">通过</button><button type="submit" name="approvalStatus" value="REJECTED">拒绝</button></div></form>
</c:when><c:otherwise><a class="action-link" href="${pageContext.request.contextPath}/admin/users?mode=edit&amp;id=${item.userId}">管理状态</a></c:otherwise></c:choose></td>
</tr></c:forEach><c:if test="${empty result.items}"><tr><td colspan="7">没有符合条件的读者账号。</td></tr></c:if>
</tbody></table></div>
<nav class="pagination" aria-label="分页"><span>共 ${result.total} 条 · 第 ${result.page} 页 / 共 ${result.totalPages} 页</span>
<c:if test="${result.page > 1}"><c:url var="previous" value="${listPath}"><c:param name="page" value="${result.page - 1}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="keyword" value="${keyword}"/><c:param name="approvalStatus" value="${approvalFilter}"/><c:param name="deleted" value="${deletedFilter}"/></c:url><a href="<c:out value='${previous}'/>">上一页</a></c:if>
<c:if test="${result.page < result.totalPages}"><c:url var="next" value="${listPath}"><c:param name="page" value="${result.page + 1}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="keyword" value="${keyword}"/><c:param name="approvalStatus" value="${approvalFilter}"/><c:param name="deleted" value="${deletedFilter}"/></c:url><a href="<c:out value='${next}'/>">下一页</a></c:if></nav>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
