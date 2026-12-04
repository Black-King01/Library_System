<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>图书借阅管理系统 · 审核未完成</title><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/management.css"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css"><script defer src="${pageContext.request.contextPath}/static/js/workspace.js"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body class="workspace-body"><c:set var="workspaceSection" value="reviews"/><%@ include file="../common/workspace-header.jspf" %><main class="management-main"><h1>审核未完成</h1><section class="edit-card"><div class="notice error" role="alert"><c:out value="${message}"/></div>
<form class="edit-form" method="post" action="${pageContext.request.contextPath}/admin/reader/approve">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="readerId" value="<c:out value='${reviewReaderId}'/>">
<label>审核原因<textarea name="approvalNote" maxlength="200"><c:out value="${reviewNote}"/></textarea></label>
<div class="review-actions"><button class="primary" name="approvalStatus" value="APPROVED" type="submit">通过</button><button name="approvalStatus" value="REJECTED" type="submit">拒绝</button><a class="action-link" href="${pageContext.request.contextPath}/admin/readers?approvalStatus=PENDING">返回审核列表</a></div>
</form></section></main><%@ include file="../common/workspace-footer.jspf" %></body></html>
