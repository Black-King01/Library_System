<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>图书借阅管理系统 · 管理读者状态</title><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/management.css?v=20261205t"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css?v=20261205t"><script defer src="${pageContext.request.contextPath}/static/js/workspace.js"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js"></script></head>
<body class="workspace-body"><c:set var="workspaceSection" value="accounts"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main"><h1>管理读者状态</h1><p><c:out value="${target.username}"/> · <c:out value="${target.name}"/> · <c:out value="${target.readerNo}"/></p>
<section class="edit-card"><c:if test="${not empty message}"><div class="notice error" role="alert"><c:out value="${message}"/></div></c:if>
<form class="edit-form" method="post" action="${pageContext.request.contextPath}/admin/user/status">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${target.userId}">
<c:set var="userEnabled" value="${empty statusForm ? target.enabled : statusForm.enabled[0] == 'true'}"/>
<c:set var="readerEnabled" value="${empty statusForm ? target.readerEnabled : statusForm.readerEnabled[0] == 'true'}"/>
<c:set var="deleted" value="${empty statusForm ? target.deleted : statusForm.deleted[0] == 'true'}"/>
<c:set var="approval" value="${empty statusForm ? target.approvalStatus : statusForm.approvalStatus[0]}"/>
<label>账号状态<select name="enabled"><option value="true" ${userEnabled ? 'selected' : ''}>启用</option><option value="false" ${not userEnabled ? 'selected' : ''}>停用</option></select><span class="status-help">账号停用后不能登录，已有登录会话在下次访问时失效。</span></label>
<label>读者档案状态<select name="readerEnabled"><option value="true" ${readerEnabled ? 'selected' : ''}>启用</option><option value="false" ${not readerEnabled ? 'selected' : ''}>停用</option></select><span class="status-help">仅停用档案不阻止登录，但不具备新借与续借资格。</span></label>
<label>删除状态<select name="deleted"><option value="false" ${not deleted ? 'selected' : ''}>未删除 / 恢复</option><option value="true" ${deleted ? 'selected' : ''}>逻辑删除</option></select><span class="status-help">逻辑删除会强制停用账号与档案，保留用户名和借阅历史；恢复时请明确选择上方启停状态。</span></label>
<label>审核资格<select name="approvalStatus"><option value="PENDING" ${approval == 'PENDING' ? 'selected' : ''}>待审核</option><option value="APPROVED" ${approval == 'APPROVED' ? 'selected' : ''}>审核通过</option><option value="REJECTED" ${approval == 'REJECTED' ? 'selected' : ''}>审核拒绝</option></select></label>
<label>审核原因<textarea name="approvalNote" maxlength="200" placeholder="拒绝时必填，最多200个字符"><c:out value="${empty statusForm ? target.approvalNote : statusForm.approvalNote[0]}"/></textarea></label>
<div class="review-actions"><button class="primary" type="submit">保存状态</button><a class="action-link" href="${pageContext.request.contextPath}/admin/users?deleted=all">取消</a></div>
</form></section></main><%@ include file="../common/workspace-footer.jspf" %></body></html>
