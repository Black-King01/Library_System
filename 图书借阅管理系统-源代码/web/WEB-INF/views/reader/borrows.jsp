<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>图书借阅管理系统 · <c:out value="${homeTitle}"/></title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css?v=20261205b"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/management.css?v=20261206a"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/stats.css?v=20261208a"><script defer src="${pageContext.request.contextPath}/static/js/workspace.js"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script>
<style>
.reader-borrows{--rb-teal:#0d5c5a;--rb-line:#e7ecea;--rb-muted:#6b7280;margin:0;max-width:none;padding:20px 18px 26px}
.stats-dashboard .workspace-nav-link[data-workspace-section="borrows"]{background:#e9f5f3;color:#0d5c5a}
.stats-dashboard .workspace-nav-link[data-workspace-section="borrows"]::before{background:#0d5c5a;width:3px}
.reader-borrows .rb-head{display:flex;align-items:flex-end;justify-content:space-between;gap:16px;margin:0 0 14px}
.reader-borrows .rb-head h1{margin:0;font-size:34px;line-height:1.2;color:#14201f}
.reader-borrows .rb-sub{margin:6px 0 0;font-size:16px;color:var(--rb-muted)}
.reader-borrows .rb-browse{display:inline-flex;align-items:center;height:42px;padding:0 18px;border-radius:8px;border:1px solid var(--rb-teal);color:var(--rb-teal);font-size:17px;text-decoration:none;white-space:nowrap}
.reader-borrows .rb-filter{display:flex;flex-wrap:wrap;align-items:flex-end;gap:16px;background:#fff;border:1px solid var(--rb-line);border-radius:12px;padding:16px 20px}
.reader-borrows .rb-field{display:flex;flex-direction:column;gap:6px;font-size:15px;color:#374151;min-width:150px}
.reader-borrows .rb-field select{height:42px;padding:0 12px;border:1px solid #d8e0de;border-radius:8px;background:#f8faf9;font-size:17px;color:#1f2937}
.reader-borrows .rb-filter-actions{display:flex;gap:10px;margin-left:auto}
.reader-borrows .rb-btn{display:inline-flex;align-items:center;justify-content:center;height:42px;padding:0 20px;border-radius:8px;font-size:17px;text-decoration:none;border:1px solid transparent;cursor:pointer}
.reader-borrows .rb-btn.primary{background:var(--rb-teal);color:#fff;border-color:var(--rb-teal)}
.reader-borrows .rb-btn.ghost{background:#fff;color:#374151;border-color:#cfd8d6}
.reader-borrows .rb-card{margin-top:16px;background:#fff;border:1px solid var(--rb-line);border-radius:12px;overflow:hidden}
.reader-borrows .rb-card-head{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:16px 20px;border-bottom:1px solid var(--rb-line)}
.reader-borrows .rb-card-head h2{margin:0;font-size:20px;color:#14201f}
.reader-borrows .rb-card-head span{font-size:15px;color:var(--rb-muted)}
.reader-borrows .rb-table-wrap{overflow-x:auto}
.reader-borrows .rb-table{width:100%;border-collapse:collapse}
.reader-borrows .rb-table th{text-align:left;padding:12px 20px;font-size:16px;font-weight:600;color:#4b5563;background:#fafbfb;border-bottom:1px solid var(--rb-line);white-space:nowrap}
.reader-borrows .rb-table td{padding:14px 20px;font-size:18px;color:#1f2937;border-bottom:1px solid #eef2f1;vertical-align:middle}
.reader-borrows .rb-meta{display:block;margin-top:4px;font-size:14px;color:#8a9494}
.reader-borrows .rb-badge{display:inline-flex;align-items:center;padding:4px 10px;border-radius:999px;font-size:15px;font-weight:600;white-space:nowrap}
.reader-borrows .rb-badge.borrow{background:#dcfce7;color:#15803d}
.reader-borrows .rb-badge.overdue{background:#fee2e2;color:#b91c1c}
.reader-borrows .rb-badge.returned{background:#eef2f1;color:#64748b}
.reader-borrows .rb-actions{display:flex;align-items:center;gap:12px;flex-wrap:wrap}
.reader-borrows .rb-actions a,.reader-borrows .rb-actions button{font-size:16px;text-decoration:none;background:none;border:0;padding:0;cursor:pointer;font-family:inherit}
.reader-borrows .rb-actions a{color:#0d5c5a}
.reader-borrows .rb-actions .renew{color:#c2410c}
.reader-borrows .rb-actions .return{color:#15803d}
.reader-borrows .rb-pagination{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:14px 20px;font-size:16px;color:#4b5563}
.reader-borrows .rb-pagination a{color:#0d5c5a;text-decoration:none;font-weight:600}
.reader-borrows .rb-empty{text-align:center;padding:40px 20px;color:#4b5563}
@media (max-width:760px){.reader-borrows .rb-head{flex-direction:column;align-items:flex-start}.reader-borrows .rb-filter-actions{margin-left:0}}
</style>
</head>
<body class="workspace-body stats-dashboard"><c:set var="workspaceSection" value="borrows"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main reader-borrows">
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
<div class="rb-head"><div><h1>我的借阅</h1><p class="rb-sub">查看当前借出、续借和历史借阅记录</p></div><a class="rb-browse" href="${pageContext.request.contextPath}/books">浏览图书</a></div>
<form class="rb-filter" method="get" action="${pageContext.request.contextPath}/reader/borrows">
<label class="rb-field"><span>借阅状态</span><select name="state"><option value="">全部状态</option><option value="BORROWING" ${query.state == 'BORROWING' ? 'selected' : ''}>借阅中</option><option value="RETURNED" ${query.state == 'RETURNED' ? 'selected' : ''}>已归还</option></select></label>
<label class="rb-field"><span>逾期筛选</span><select name="overdueOnly"><option value="false" ${not query.overdueOnly ? 'selected' : ''}>全部记录</option><option value="true" ${query.overdueOnly ? 'selected' : ''}>当前逾期</option></select></label>
<label class="rb-field"><span>每页条数</span><select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label>
<div class="rb-filter-actions"><button class="rb-btn primary" type="submit">查询</button><a class="rb-btn ghost" href="${pageContext.request.contextPath}/reader/borrows">重置</a></div>
</form>
<section class="rb-card">
<div class="rb-card-head"><h2>借阅记录</h2><span>共 <c:out value="${result.total}"/> 条</span></div>
<div class="rb-table-wrap"><table class="rb-table"><thead><tr><th>书名</th><th>借阅日期</th><th>应还日期</th><th>归还日期</th><th>状态</th><th>操作</th><th>罚金估算</th></tr></thead><tbody>
<c:forEach var="item" items="${result.items}"><tr>
<td><strong><c:out value="${item.bookTitle}"/></strong><small class="rb-meta">图书 #<c:out value="${item.bookId}"/> · 续借 <c:out value="${item.renewCount}"/> 次</small></td>
<td><c:out value="${item.borrowTimeText}"/></td>
<td><c:out value="${item.dueDate}"/></td>
<td><c:choose><c:when test="${not empty item.returnTime}"><c:out value="${item.returnTimeText}"/></c:when><c:otherwise>—</c:otherwise></c:choose></td>
<td><c:choose><c:when test="${item.state == 'BORROWING' and item.overdueDays gt 0}"><span class="rb-badge overdue">逾期 <c:out value="${item.overdueDays}"/> 天</span></c:when><c:when test="${item.state == 'BORROWING'}"><span class="rb-badge borrow">借出</span></c:when><c:otherwise><span class="rb-badge returned">已归还</span></c:otherwise></c:choose></td>
<td><div class="rb-actions"><a href="${pageContext.request.contextPath}/reader/borrows?mode=detail&amp;id=${item.borrowId}">详情</a>
<c:if test="${item.state == 'BORROWING'}"><form method="post" action="${pageContext.request.contextPath}/reader/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button class="rb-link return" type="submit">归还登记</button></form>
<c:if test="${canRenew}"><form method="post" action="${pageContext.request.contextPath}/reader/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button class="rb-link renew" type="submit">续借</button></form></c:if>
</c:if></div></td>
<td><c:choose><c:when test="${item.overdueDays gt 0}"><strong style="color:#b45309">¥<c:out value="${item.estimatedFine}"/></strong></c:when><c:otherwise>—</c:otherwise></c:choose></td>
</tr></c:forEach>
<c:if test="${empty result.items}"><tr><td class="rb-empty" colspan="7"><div><strong>当前筛选下没有借阅记录</strong><p>可前往图书检索查看上架图书。</p><a class="rb-btn primary" href="${pageContext.request.contextPath}/books">图书检索</a></div></td></tr></c:if>
</tbody></table></div>
<nav class="rb-pagination" aria-label="我的借阅分页"><span>共 <c:out value="${result.total}"/> 条，第 <c:out value="${result.page}"/> / <c:out value="${result.totalPages}"/> 页</span>
<c:if test="${result.page gt 1}"><a href="${pageContext.request.contextPath}/reader/borrows?page=${result.page - 1}&amp;pageSize=${result.pageSize}&amp;state=${query.state}&amp;overdueOnly=${query.overdueOnly}">上一页</a></c:if>
<c:if test="${result.page lt result.totalPages}"><a href="${pageContext.request.contextPath}/reader/borrows?page=${result.page + 1}&amp;pageSize=${result.pageSize}&amp;state=${query.state}&amp;overdueOnly=${query.overdueOnly}">下一页</a></c:if></nav>
</section>
</c:otherwise></c:choose>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
