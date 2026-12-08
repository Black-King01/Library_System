<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>图书借阅管理系统 · <c:out value="${homeTitle}"/></title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/workspace.css?v=20261205k">
<c:if test="${not empty summary}"><link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/stats.css?v=20261205k"><script defer src="${pageContext.request.contextPath}/static/js/stats.js?v=20261205k"></script></c:if>
<script defer src="${pageContext.request.contextPath}/static/js/workspace.js?v=20261205k"></script><script defer data-hierarchy-navigation data-context="${pageContext.request.contextPath}" src="${pageContext.request.contextPath}/static/js/hierarchy-navigation.js?v=20261205k"></script></head>
<body class="workspace-body${not empty summary ? ' stats-dashboard' : ''}">
<%@ include file="workspace-header.jspf" %>
<main class="workspace-main" id="workspace-preview" data-role="${principal.role}">
<c:if test="${not empty sessionScope.flash}"><p class="workspace-flash" role="status"><c:out value="${sessionScope.flash}"/></p><c:remove var="flash" scope="session"/></c:if>
<c:if test="${not empty readerAccount}"><section class="workspace-qualification" aria-label="读者资格"><p>审核状态：<strong><c:out value="${readerAccount.approvalLabel}"/></strong></p>
<p>档案状态：${readerAccount.readerEnabled ? '启用' : '停用'}</p>
<c:if test="${not empty readerAccount.approvalNote}"><p class="workspace-qualification-note">审核说明：<c:out value="${readerAccount.approvalNote}"/></p></c:if>
<c:if test="${readerAccount.approvalStatus != 'APPROVED' or not readerAccount.readerEnabled}"><p class="workspace-qualification-note">当前不具备新借和续借资格。</p></c:if></section></c:if>
<c:if test="${not empty summary}"><template id="workspace-summary"><%@ include file="../stats/summary.jspf" %></template></c:if>
<div id="workspace-view"><c:choose><c:when test="${not empty summary}"><%@ include file="../stats/summary.jspf" %></c:when><c:otherwise><h1><c:out value="${homeTitle}"/></h1><div class="workspace-banner" role="alert"><strong>该功能接口尚未实现</strong></div></c:otherwise></c:choose></div>
<noscript><p class="workspace-banner">请启用JavaScript查看各导航页面。审核、账号管理及退出可使用左侧入口。</p></noscript>
</main>
<dialog id="workspace-dialog" class="workspace-dialog" aria-labelledby="workspace-dialog-title"><header><h2 id="workspace-dialog-title"></h2><button class="workspace-dialog-close" type="button" data-close-workspace-dialog>关闭</button></header><div id="workspace-dialog-content"></div></dialog>
<%@ include file="workspace-footer.jspf" %>
</body></html>
