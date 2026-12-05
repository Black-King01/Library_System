<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · ${reviewMode ? '读者审核' : '读者账号管理'}</title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body books-admin categories-admin"><c:set var="workspaceSection" value="${reviewMode ? 'reviews' : 'accounts'}"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="cat-page">
  <div class="cat-head">
    <div>
      <h1>${reviewMode ? '读者审核' : '读者账号管理'}</h1>
      <p>${reviewMode ? '审核读者注册申请，确认通过后可开通借阅权限' : '分别管理账号启停、档案启停、逻辑删除和审核资格'}</p>
    </div>
  </div>
  <c:if test="${not empty sessionScope.flash}"><div class="books-flash" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
  <c:if test="${not empty message}"><div class="book-form-alert" role="alert"><c:out value="${message}"/></div></c:if>
  <section class="cat-card">
    <form class="cat-toolbar" method="get" action="${pageContext.request.contextPath}${listPath}">
      <div class="cat-search"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg><input name="keyword" maxlength="100" placeholder="${reviewMode ? '请输入姓名、读者号或账号' : '用户名、姓名或读者号'}" value="<c:out value='${keyword}'/>"></div>
      <select class="cat-filter" name="approvalStatus"><option value="">全部审核状态</option><option value="PENDING" ${approvalFilter == 'PENDING' ? 'selected' : ''}>待审核</option><option value="APPROVED" ${approvalFilter == 'APPROVED' ? 'selected' : ''}>审核通过</option><option value="REJECTED" ${approvalFilter == 'REJECTED' ? 'selected' : ''}>审核拒绝</option></select>
      <select class="cat-filter" name="deleted"><option value="false" ${deletedFilter == 'false' ? 'selected' : ''}>未删除</option><option value="true" ${deletedFilter == 'true' ? 'selected' : ''}>已删除</option><option value="all" ${deletedFilter == 'all' ? 'selected' : ''}>全部</option></select>
      <select class="cat-filter" name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>每页 5 条</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>每页 10 条</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>每页 20 条</option></select>
      <button class="cat-btn-query" type="submit">查询</button>
      <a class="cat-btn-reset" href="${pageContext.request.contextPath}${listPath}">重置</a>
    </form>
    <div class="cat-table-wrap">
      <table class="cat-table">
        <thead><tr><th>读者号</th><th>姓名</th><th>账号</th><th>账号状态</th><th>档案状态</th><th>删除状态</th><th>审核状态</th><th>审核说明</th><th>操作</th></tr></thead>
        <tbody>
          <c:forEach var="item" items="${result.items}">
          <c:set var="badgeClass" value="${fn:contains(item.approvalLabel, '拒绝') ? 'is-reject' : (fn:contains(item.approvalLabel, '通过') ? 'is-approve' : 'is-pending')}"/>
          <tr>
            <td class="cat-id"><c:out value="${item.readerNo}"/></td>
            <td class="cat-name"><c:out value="${item.name}"/></td>
            <td><c:out value="${item.username}"/><br><span class="cat-id">账号ID：${item.userId}</span></td>
            <td>${item.enabled ? '启用' : '停用'}</td>
            <td>${item.readerEnabled ? '启用' : '停用'}</td>
            <td>${item.deleted ? '已删除' : '未删除'}</td>
            <td><span class="cat-badge ${badgeClass}"><c:out value="${item.approvalLabel}"/></span></td>
            <td><c:out value="${item.approvalNote}"/></td>
            <td>
              <c:choose>
                <c:when test="${reviewMode and not item.deleted}">
                  <form class="review-form" method="post" action="${pageContext.request.contextPath}/admin/reader/approve">
                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="readerId" value="${item.readerId}">
                    <input name="approvalNote" maxlength="200" placeholder="审核原因（拒绝时必填）" value="<c:out value='${item.approvalNote}'/>">
                    <span class="review-actions"><button class="cat-act approve" type="submit" name="approvalStatus" value="APPROVED">通过</button><button class="cat-act reject" type="submit" name="approvalStatus" value="REJECTED">拒绝</button></span>
                  </form>
                </c:when>
                <c:otherwise><a class="cat-act view" href="${pageContext.request.contextPath}/admin/users?mode=edit&amp;id=${item.userId}">管理状态</a></c:otherwise>
              </c:choose>
            </td>
          </tr>
          </c:forEach>
          <c:if test="${empty result.items}"><tr><td class="cat-empty" colspan="9">没有符合条件的读者账号。</td></tr></c:if>
        </tbody>
      </table>
    </div>
    <div class="cat-foot">
      <span>共 ${result.total} 条记录 · 每页 ${result.pageSize} 条</span>
      <nav class="cat-pager" aria-label="分页">
        <c:if test="${result.page gt 1}"><c:url var="prevUrl" value="${listPath}"><c:param name="page" value="${result.page - 1}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="keyword" value="${keyword}"/><c:param name="approvalStatus" value="${approvalFilter}"/><c:param name="deleted" value="${deletedFilter}"/></c:url><a href="<c:out value='${prevUrl}'/>">上一页</a></c:if>
        <c:if test="${result.totalPages gt 0}">
          <c:set var="startPage" value="${result.page - 2}"/><c:if test="${startPage lt 1}"><c:set var="startPage" value="1"/></c:if>
          <c:set var="endPage" value="${result.page + 2}"/><c:if test="${endPage gt result.totalPages}"><c:set var="endPage" value="${result.totalPages}"/></c:if>
          <c:forEach begin="${startPage}" end="${endPage}" var="p">
            <c:choose><c:when test="${p == result.page}"><span class="is-current">${p}</span></c:when><c:otherwise><c:url var="pageUrl" value="${listPath}"><c:param name="page" value="${p}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="keyword" value="${keyword}"/><c:param name="approvalStatus" value="${approvalFilter}"/><c:param name="deleted" value="${deletedFilter}"/></c:url><a href="<c:out value='${pageUrl}'/>">${p}</a></c:otherwise></c:choose>
          </c:forEach>
        </c:if>
        <c:if test="${result.page lt result.totalPages}"><c:url var="nextUrl" value="${listPath}"><c:param name="page" value="${result.page + 1}"/><c:param name="pageSize" value="${result.pageSize}"/><c:param name="keyword" value="${keyword}"/><c:param name="approvalStatus" value="${approvalFilter}"/><c:param name="deleted" value="${deletedFilter}"/></c:url><a href="<c:out value='${nextUrl}'/>">下一页</a></c:if>
      </nav>
    </div>
  </section>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
