<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 分类管理</title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body"><c:set var="workspaceSection" value="categories"/><%@ include file="../common/workspace-header.jspf" %>
<main class="management-main book-main"><div class="book-heading"><div><h1>分类管理</h1><p class="muted">维护分类名称和启用状态；存在上架图书时不能停用，被图书引用时不能删除。</p></div><a class="action-link" href="${pageContext.request.contextPath}/admin/categories?mode=create">新增分类</a></div>
<c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
<form class="filters" method="get" action="${pageContext.request.contextPath}/admin/categories"><label>每页条数<select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select></label><button type="submit" class="primary">查询</button></form>
<div class="table-wrap"><table><thead><tr><th>分类名称</th><th>状态</th><th>操作</th></tr></thead><tbody>
<c:forEach var="category" items="${result.items}"><tr data-category-id="${category.id}"><td><c:out value="${category.name}"/></td><td>${category.enabled ? '启用' : '停用'}</td><td><div class="book-actions">
<a class="action-link" href="${pageContext.request.contextPath}/admin/categories?mode=detail&amp;id=${category.id}">详情</a><a class="action-link" href="${pageContext.request.contextPath}/admin/categories?mode=edit&amp;id=${category.id}">编辑</a>
<form method="post" action="${pageContext.request.contextPath}/admin/category/save" data-confirm="确认${category.enabled ? '停用' : '启用'}分类“<c:out value='${category.name}'/>”？">
<input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${category.id}"><input type="hidden" name="name" value="<c:out value='${category.name}'/>"><input type="hidden" name="enabled" value="${category.enabled ? 'false' : 'true'}"><button type="submit">${category.enabled ? '停用' : '启用'}</button></form>
<form method="post" action="${pageContext.request.contextPath}/admin/category/delete" data-confirm="确认删除分类“<c:out value='${category.name}'/>”？被任何图书引用时不能删除。"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${category.id}"><button type="submit" class="book-danger">删除</button></form>
</div></td></tr></c:forEach><c:if test="${empty result.items}"><tr><td colspan="3">${result.total == 0 ? '还没有分类，请新增分类。' : '该页没有记录，请返回有效页码。'}</td></tr></c:if>
</tbody></table></div>
<nav class="pagination" aria-label="分类分页"><span>共 ${result.total} 条 · 第 ${result.page} 页 / 共 ${result.totalPages} 页</span>
<c:if test="${result.page > 1 and result.totalPages > 0}"><c:url var="previous" value="/admin/categories"><c:param name="page" value="${result.page - 1}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${previous}'/>">上一页</a></c:if>
<c:if test="${result.page < result.totalPages}"><c:url var="next" value="/admin/categories"><c:param name="page" value="${result.page + 1}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${next}'/>">下一页</a></c:if>
<c:if test="${result.totalPages > 0 and result.page != result.totalPages}"><c:url var="last" value="/admin/categories"><c:param name="page" value="${result.totalPages}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${last}'/>">末页</a></c:if>
</nav></main><%@ include file="../common/workspace-footer.jspf" %></body></html>
