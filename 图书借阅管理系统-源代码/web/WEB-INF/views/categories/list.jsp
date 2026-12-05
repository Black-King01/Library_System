<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 分类管理</title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body books-admin categories-admin"><c:set var="workspaceSection" value="categories"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="cat-page">
  <div class="cat-head">
    <div><h1>分类管理</h1><p>维护分类名称与启用状态；存在上架图书时不能停用，被图书引用时不能删除。</p></div>
    <a class="cat-primary" href="${pageContext.request.contextPath}/admin/categories?mode=create">新增分类</a>
  </div>
  <c:if test="${not empty sessionScope.flash}"><div class="notice" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
  <section class="cat-card">
    <form class="cat-toolbar" method="get" action="${pageContext.request.contextPath}/admin/categories">
      <label class="cat-page-size">每页条数
        <select name="pageSize"><option value="5" ${result.pageSize == 5 ? 'selected' : ''}>5</option><option value="10" ${result.pageSize == 10 ? 'selected' : ''}>10</option><option value="20" ${result.pageSize == 20 ? 'selected' : ''}>20</option></select>
      </label>
      <button class="cat-btn-query" type="submit">查询</button>
      <a class="cat-btn-reset" href="${pageContext.request.contextPath}/admin/categories">重置</a>
    </form>
    <div class="cat-table-wrap">
      <table class="cat-table">
        <thead><tr><th>编号</th><th>分类名称</th><th>状态</th><th>操作</th></tr></thead>
        <tbody>
        <c:forEach var="category" items="${result.items}">
          <tr data-category-id="${category.id}">
            <td class="cat-id"><c:out value="${category.id}"/></td>
            <td class="cat-name"><c:out value="${category.name}"/></td>
            <td><span class="cat-badge ${category.enabled ? 'is-on' : 'is-off'}">${category.enabled ? '启用' : '停用'}</span></td>
            <td><div class="cat-actions">
              <a class="cat-act view" href="${pageContext.request.contextPath}/admin/categories?mode=detail&amp;id=${category.id}">查看</a>
              <a class="cat-act edit" href="${pageContext.request.contextPath}/admin/categories?mode=edit&amp;id=${category.id}">编辑</a>
              <form method="post" action="${pageContext.request.contextPath}/admin/category/save" data-confirm="确认${category.enabled ? '停用' : '启用'}分类“<c:out value='${category.name}'/>”？">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${category.id}"><input type="hidden" name="name" value="<c:out value='${category.name}'/>"><input type="hidden" name="enabled" value="${category.enabled ? 'false' : 'true'}"><button type="submit" class="cat-act toggle">${category.enabled ? '停用' : '启用'}</button>
              </form>
              <form method="post" action="${pageContext.request.contextPath}/admin/category/delete" data-confirm="确认删除分类“<c:out value='${category.name}'/>”？被任何图书引用时不能删除。">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${category.id}"><button type="submit" class="cat-act del">删除</button>
              </form>
            </div></td>
          </tr>
        </c:forEach>
        <c:if test="${empty result.items}"><tr><td colspan="4" class="cat-empty">${result.total == 0 ? '还没有分类，请新增分类。' : '该页没有记录，请返回有效页码。'}</td></tr></c:if>
        </tbody>
      </table>
    </div>
    <div class="cat-foot">
      <span>共 ${result.total} 条记录 · 每页 ${result.pageSize} 条</span>
      <nav class="cat-pager" aria-label="分类分页">
        <c:if test="${result.page > 1 and result.totalPages > 0}"><c:url var="cp" value="/admin/categories"><c:param name="page" value="${result.page - 1}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${cp}'/>">上一页</a></c:if>
        <c:forEach begin="1" end="${result.totalPages}" var="p">
          <c:choose><c:when test="${p == result.page}"><span class="is-current">${p}</span></c:when><c:otherwise><c:url var="cp" value="/admin/categories"><c:param name="page" value="${p}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${cp}'/>">${p}</a></c:otherwise></c:choose>
        </c:forEach>
        <c:if test="${result.page < result.totalPages}"><c:url var="cp" value="/admin/categories"><c:param name="page" value="${result.page + 1}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${cp}'/>">下一页</a></c:if>
        <c:if test="${result.totalPages > 0 and result.page != result.totalPages}"><c:url var="cp" value="/admin/categories"><c:param name="page" value="${result.totalPages}"/><c:param name="pageSize" value="${result.pageSize}"/></c:url><a href="<c:out value='${cp}'/>">末页</a></c:if>
      </nav>
    </div>
  </section>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
