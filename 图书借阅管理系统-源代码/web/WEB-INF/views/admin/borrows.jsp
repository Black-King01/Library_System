<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · <c:out value="${homeTitle}"/></title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body books-admin ${not empty borrow ? 'detail-admin' : 'categories-admin'}"><c:set var="workspaceSection" value="borrows"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="${not empty borrow ? 'detail-page' : (borrowCreate ? 'management-main' : 'cat-page')}">
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<c:if test="${not empty message}"><div class="notice error" role="alert"><c:out value="${message}"/></div></c:if>
<c:choose>
<c:when test="${not empty borrow}">
<c:set var="borrowStatusText"><c:choose><c:when test="${borrow.state == 'BORROWING' and borrow.overdueDays gt 0}">逾期 ${borrow.overdueDays} 天</c:when><c:when test="${borrow.state == 'BORROWING'}">借阅中</c:when><c:otherwise>已归还</c:otherwise></c:choose></c:set>
<c:set var="borrowBadgeClass" value="${borrow.state == 'BORROWING' and borrow.overdueDays gt 0 ? 'is-pending' : (borrow.state == 'BORROWING' ? 'is-borrow' : 'is-approve')}"/>
<nav class="detail-crumb"><a href="${pageContext.request.contextPath}/admin/borrows">借阅管理</a><span>/</span><a href="${pageContext.request.contextPath}/admin/borrows">借阅记录</a><span>/</span><span>借阅详情</span></nav>
<div class="detail-head"><h1>借阅详情</h1><div class="detail-head-actions"><a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/borrows">返回列表</a></div></div>
<section class="detail-card">
  <div class="borrow-summary-head"><span class="borrow-no">借阅编号 #<c:out value="${borrow.borrowId}"/></span><span class="detail-badge ${borrowBadgeClass}">${borrowStatusText}</span></div>
  <dl class="detail-grid">
    <div><dt>读者</dt><dd><c:out value="${borrow.readerName}"/>（编号 <c:out value="${borrow.readerId}"/>）</dd></div>
    <div><dt>借阅日期</dt><dd><c:out value="${borrow.borrowTimeText}"/></dd></div>
    <div><dt>应还日期</dt><dd><c:out value="${borrow.dueDate}"/></dd></div>
    <div><dt>续借次数</dt><dd><c:out value="${borrow.renewCount}"/> 次</dd></div>
    <div><dt>当前状态</dt><dd>${borrowStatusText}</dd></div>
    <div><dt>逾期天数</dt><dd><c:out value="${borrow.overdueDays}"/> 天</dd></div>
    <div><dt>罚金估算</dt><dd>¥<c:out value="${borrow.estimatedFine}"/></dd></div>
    <div><dt>记录归档</dt><dd>${borrow.archived ? '已归档' : '未归档'}</dd></div>
  </dl>
</section>
<div class="borrow-info-row">
  <section class="detail-card"><h2 class="detail-section-title">图书信息</h2><dl class="detail-grid">
    <div><dt>书名</dt><dd><c:out value="${borrow.bookTitle}"/></dd></div>
    <div><dt>图书编号</dt><dd><c:out value="${borrow.bookId}"/></dd></div>
    <div><dt>借阅状态</dt><dd>${borrowStatusText}</dd></div>
  </dl></section>
  <section class="detail-card"><h2 class="detail-section-title">读者信息</h2><dl class="detail-grid">
    <div><dt>读者姓名</dt><dd><c:out value="${borrow.readerName}"/></dd></div>
    <div><dt>读者编号</dt><dd><c:out value="${borrow.readerId}"/></dd></div>
  </dl></section>
</div>
<section class="detail-card"><h2 class="detail-section-title">借阅流程</h2>
  <div class="borrow-timeline">
    <div class="borrow-step done"><span class="borrow-dot"></span><div class="borrow-step-t">借出</div><div class="borrow-step-d"><c:out value="${borrow.borrowTimeText}"/></div></div>
    <div class="borrow-step ${borrow.renewCount gt 0 ? 'done' : ''}"><span class="borrow-dot"></span><div class="borrow-step-t">续借</div><div class="borrow-step-d"><c:choose><c:when test="${borrow.renewCount gt 0}">${borrow.renewCount} 次</c:when><c:otherwise>未续借</c:otherwise></c:choose></div></div>
    <div class="borrow-step ${not empty borrow.returnTime ? 'done' : ''}"><span class="borrow-dot"></span><div class="borrow-step-t">归还</div><div class="borrow-step-d"><c:choose><c:when test="${not empty borrow.returnTime}"><c:out value="${borrow.returnTimeText}"/></c:when><c:otherwise>未执行</c:otherwise></c:choose></div></div>
    <div class="borrow-step ${borrow.state == 'RETURNED' ? 'done' : ''}"><span class="borrow-dot"></span><div class="borrow-step-t">完成</div><div class="borrow-step-d">${borrow.state == 'RETURNED' ? '已完成' : '未执行'}</div></div>
  </div>
</section>
<div class="detail-actions">
  <a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/borrows">返回列表</a>
  <c:if test="${borrow.state == 'BORROWING'}">
    <form method="post" action="${pageContext.request.contextPath}/admin/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button class="detail-btn ghost" type="submit">办理续借</button></form>
    <form method="post" action="${pageContext.request.contextPath}/admin/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button class="detail-btn primary" type="submit">办理归还</button></form>
  </c:if>
  <c:if test="${borrow.state == 'RETURNED' and not borrow.archived}"><form method="post" action="${pageContext.request.contextPath}/admin/borrow/archive"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${borrow.borrowId}"><button class="detail-btn primary" type="submit">归档记录</button></form></c:if>
</div>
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
<div class="cat-head">
  <div><h1>借阅管理</h1><p>管理图书借阅与归还记录，处理逾期提醒和借阅约束</p></div>
  <a class="cat-primary" href="${pageContext.request.contextPath}/admin/borrows?mode=create">办理借书</a>
</div>
<section class="cat-card">
  <form class="cat-toolbar" method="get" action="${pageContext.request.contextPath}/admin/borrows">
    <select class="cat-filter" name="state"><option value="">全部状态</option><option value="BORROWING" ${query.state == 'BORROWING' ? 'selected' : ''}>借阅中</option><option value="RETURNED" ${query.state == 'RETURNED' ? 'selected' : ''}>已归还</option></select>
    <select class="cat-filter" name="overdueOnly"><option value="false" ${not query.overdueOnly ? 'selected' : ''}>全部</option><option value="true" ${query.overdueOnly ? 'selected' : ''}>当前逾期</option></select>
    <label class="cat-reader">读者编号<input name="readerId" inputmode="numeric" pattern="[0-9]+" value="<c:out value='${query.readerId}'/>" placeholder="全部读者"></label>
    <select class="cat-filter" name="archived"><option value="false" ${not query.archived ? 'selected' : ''}>未归档</option><option value="true" ${query.archived ? 'selected' : ''}>已归档</option></select>
    <select class="cat-filter" name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>每页 5 条</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>每页 10 条</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>每页 20 条</option></select>
    <button class="cat-btn-query" type="submit">查询</button>
    <a class="cat-btn-reset" href="${pageContext.request.contextPath}/admin/borrows">重置</a>
  </form>
  <div class="cat-table-wrap">
    <table class="cat-table">
      <thead><tr><th>借阅编号</th><th>读者</th><th>图书</th><th>借出时间</th><th>应还日期</th><th>归还时间</th><th>逾期天数</th><th>状态</th><th>操作</th><th>罚金估算</th></tr></thead>
      <tbody>
        <c:forEach var="item" items="${result.items}">
        <tr>
          <td class="cat-id">#${item.borrowId}</td>
          <td><c:out value="${item.readerName}"/><br><span class="cat-id">读者 #${item.readerId}</span></td>
          <td class="cat-name"><c:out value="${item.bookTitle}"/><br><span class="cat-id">图书 #${item.bookId}</span></td>
          <td><c:out value="${item.borrowTimeText}"/></td>
          <td><c:out value="${item.dueDate}"/></td>
          <td><c:choose><c:when test="${not empty item.returnTime}"><c:out value="${item.returnTimeText}"/></c:when><c:otherwise>未归还</c:otherwise></c:choose></td>
          <td><c:out value="${item.overdueDays}"/></td>
          <td><c:choose><c:when test="${item.state == 'BORROWING' and item.overdueDays gt 0}"><span class="cat-badge is-pending">逾期</span></c:when><c:when test="${item.state == 'BORROWING'}"><span class="cat-badge is-borrow">借出</span></c:when><c:otherwise><span class="cat-badge is-approve">已归还</span></c:otherwise></c:choose></td>
          <td><div class="cat-actions">
            <a class="cat-act view" href="${pageContext.request.contextPath}/admin/borrows?mode=detail&amp;id=${item.borrowId}">详情</a>
            <c:if test="${item.state == 'BORROWING'}">
              <form method="post" action="${pageContext.request.contextPath}/admin/return"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button class="cat-act approve" type="submit">归还</button></form>
              <form method="post" action="${pageContext.request.contextPath}/admin/renew"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button class="cat-act toggle" type="submit">续借</button></form>
            </c:if>
            <c:if test="${item.state == 'RETURNED' and not item.archived}"><form method="post" action="${pageContext.request.contextPath}/admin/borrow/archive"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="borrowId" value="${item.borrowId}"><button class="cat-act" type="submit">归档</button></form></c:if>
          </div></td>
          <td><c:choose><c:when test="${item.overdueDays gt 0}"><strong style="color:#b45309">¥<c:out value="${item.estimatedFine}"/></strong></c:when><c:otherwise>—</c:otherwise></c:choose></td>
        </tr>
        </c:forEach>
        <c:if test="${empty result.items}"><tr><td class="cat-empty" colspan="10">没有符合条件的借阅记录。</td></tr></c:if>
      </tbody>
    </table>
  </div>
  <div class="cat-foot">
    <span>共 ${result.total} 条借阅记录 · 每页 ${result.pageSize} 条</span>
    <nav class="cat-pager" aria-label="借阅分页">
      <c:if test="${result.page gt 1}"><c:url var="prevUrl" value="/admin/borrows"><c:param name="page" value="${result.page - 1}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="state" value="${query.state}"/><c:param name="overdueOnly" value="${query.overdueOnly}"/><c:param name="readerId" value="${query.readerId}"/><c:param name="archived" value="${query.archived}"/></c:url><a href="<c:out value='${prevUrl}'/>">上一页</a></c:if>
      <c:if test="${result.totalPages gt 0}">
        <c:set var="startPage" value="${result.page - 2}"/><c:if test="${startPage lt 1}"><c:set var="startPage" value="1"/></c:if>
        <c:set var="endPage" value="${result.page + 2}"/><c:if test="${endPage gt result.totalPages}"><c:set var="endPage" value="${result.totalPages}"/></c:if>
        <c:forEach begin="${startPage}" end="${endPage}" var="p">
          <c:choose><c:when test="${p == result.page}"><span class="is-current">${p}</span></c:when><c:otherwise><c:url var="pageUrl" value="/admin/borrows"><c:param name="page" value="${p}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="state" value="${query.state}"/><c:param name="overdueOnly" value="${query.overdueOnly}"/><c:param name="readerId" value="${query.readerId}"/><c:param name="archived" value="${query.archived}"/></c:url><a href="<c:out value='${pageUrl}'/>">${p}</a></c:otherwise></c:choose>
        </c:forEach>
      </c:if>
      <c:if test="${result.page lt result.totalPages}"><c:url var="nextUrl" value="/admin/borrows"><c:param name="page" value="${result.page + 1}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="state" value="${query.state}"/><c:param name="overdueOnly" value="${query.overdueOnly}"/><c:param name="readerId" value="${query.readerId}"/><c:param name="archived" value="${query.archived}"/></c:url><a href="<c:out value='${nextUrl}'/>">下一页</a></c:if>
    </nav>
  </div>
</section>
</c:otherwise></c:choose>
</main><%@ include file="../common/workspace-footer.jspf" %></body></html>
