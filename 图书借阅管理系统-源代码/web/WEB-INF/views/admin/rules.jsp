<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><title>图书借阅管理系统 · 借阅规则</title><%@ include file="../books/head.jspf" %></head>
<body class="workspace-body books-admin detail-admin"><c:set var="workspaceSection" value="rules"/><c:set var="showTopnav" value="true"/><%@ include file="../common/workspace-header.jspf" %>
<main class="detail-page">
  <div class="detail-head">
    <div><h1>借阅规则</h1><p class="detail-sub">修改后的借阅规则只作用于之后的新借阅；既有借阅保留创建时的规则快照。</p></div>
    <span class="detail-badge">当前版本 v<c:out value="${rule.version}"/></span>
  </div>
  <c:if test="${not empty sessionScope.flash}"><div class="books-flash" role="status"><c:out value="${sessionScope.flash}"/></div><c:remove var="flash" scope="session"/></c:if>
  <c:if test="${not empty message}"><div class="book-form-alert" role="alert"><c:out value="${message}"/></div></c:if>
  <c:if test="${versionConflict}"><div class="book-form-alert" role="alert"><strong>规则已更新</strong><p>页面已刷新为数据库中的最新规则。请核对这些值，按需重新修改后再保存；本次没有提交旧表单内容。</p></div></c:if>
  <section class="detail-card" aria-label="全局借阅规则">
    <form class="edit-form" method="post" action="${pageContext.request.contextPath}/admin/rules/save" novalidate>
      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="version" value="<c:out value='${not empty form ? form.version : rule.version}'/>">
      <h2 class="detail-section-title">规则参数</h2>
      <div class="book-form-rows">
        <label class="book-form-field"><span class="book-form-label">每位读者最多借阅 / 本</span><span class="book-form-control"><input type="number" name="maxBorrow" required min="1" max="50" step="1" value="<c:out value='${not empty form ? form.maxBorrow : rule.maxBorrow}'/>" aria-describedby="maxBorrow-error" aria-invalid="${not empty fieldErrors.maxBorrow}"><span id="maxBorrow-error" class="book-field-error"><c:out value="${fieldErrors.maxBorrow}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">初始借期 / 天</span><span class="book-form-control"><input type="number" name="borrowDays" required min="1" max="180" step="1" value="<c:out value='${not empty form ? form.borrowDays : rule.borrowDays}'/>" aria-describedby="borrowDays-error" aria-invalid="${not empty fieldErrors.borrowDays}"><span id="borrowDays-error" class="book-field-error"><c:out value="${fieldErrors.borrowDays}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">单次续借天数</span><span class="book-form-control"><input type="number" name="renewDays" required min="1" max="90" step="1" value="<c:out value='${not empty form ? form.renewDays : rule.renewDays}'/>" aria-describedby="renewDays-error" aria-invalid="${not empty fieldErrors.renewDays}"><span id="renewDays-error" class="book-field-error"><c:out value="${fieldErrors.renewDays}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">最多续借次数</span><span class="book-form-control"><input type="number" name="maxRenewCount" required min="0" max="5" step="1" value="<c:out value='${not empty form ? form.maxRenewCount : rule.maxRenewCount}'/>" aria-describedby="maxRenewCount-error" aria-invalid="${not empty fieldErrors.maxRenewCount}"><span id="maxRenewCount-error" class="book-field-error"><c:out value="${fieldErrors.maxRenewCount}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">有逾期时禁止新借</span><span class="book-form-control"><select name="blockBorrowWhenOverdue" required aria-describedby="blockBorrowWhenOverdue-error" aria-invalid="${not empty fieldErrors.blockBorrowWhenOverdue}"><option value="true" ${not empty form ? (form.blockBorrowWhenOverdue == 'true' ? 'selected' : '') : (rule.blockBorrowWhenOverdue ? 'selected' : '')}>是</option><option value="false" ${not empty form ? (form.blockBorrowWhenOverdue == 'false' ? 'selected' : '') : (not rule.blockBorrowWhenOverdue ? 'selected' : '')}>否</option></select><span id="blockBorrowWhenOverdue-error" class="book-field-error"><c:out value="${fieldErrors.blockBorrowWhenOverdue}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">允许逾期续借</span><span class="book-form-control"><select name="allowRenewWhenOverdue" required aria-describedby="allowRenewWhenOverdue-error" aria-invalid="${not empty fieldErrors.allowRenewWhenOverdue}"><option value="true" ${not empty form ? (form.allowRenewWhenOverdue == 'true' ? 'selected' : '') : (rule.allowRenewWhenOverdue ? 'selected' : '')}>是</option><option value="false" ${not empty form ? (form.allowRenewWhenOverdue == 'false' ? 'selected' : '') : (not rule.allowRenewWhenOverdue ? 'selected' : '')}>否</option></select><span id="allowRenewWhenOverdue-error" class="book-field-error"><c:out value="${fieldErrors.allowRenewWhenOverdue}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">启用逾期金额估算</span><span class="book-form-control"><select name="fineEnabled" required aria-describedby="fineEnabled-error" aria-invalid="${not empty fieldErrors.fineEnabled}"><option value="true" ${not empty form ? (form.fineEnabled == 'true' ? 'selected' : '') : (rule.fineEnabled ? 'selected' : '')}>是</option><option value="false" ${not empty form ? (form.fineEnabled == 'false' ? 'selected' : '') : (not rule.fineEnabled ? 'selected' : '')}>否</option></select><span id="fineEnabled-error" class="book-field-error"><c:out value="${fieldErrors.fineEnabled}"/></span></span></label>
        <label class="book-form-field"><span class="book-form-label">每日估算金额 / 元/天</span><span class="book-form-control"><input type="text" name="dailyFine" inputmode="decimal" required maxlength="6" value="<c:out value='${not empty form ? form.dailyFine : rule.dailyFine}'/>" aria-describedby="dailyFine-error" aria-invalid="${not empty fieldErrors.dailyFine}"><span id="dailyFine-error" class="book-field-error"><c:out value="${fieldErrors.dailyFine}"/></span></span></label>
      </div>
      <p class="detail-sub">额度 1—50 本；借期 1—180 天；续借 1—90 天、0—5 次；估算金额 0.00—5.00 元/天且最多两位小数，单笔估算封顶 ¥20.00。金额仅用于展示估算，不涉及实际收付款。</p>
      <div class="detail-actions"><a class="detail-btn ghost" href="${pageContext.request.contextPath}/admin/rules">刷新当前规则</a><button class="detail-btn primary" type="submit">保存规则</button></div>
    </form>
    <form class="detail-actions" method="post" action="${pageContext.request.contextPath}/admin/rules/reset" data-confirm="恢复借阅规则默认值？此操作会递增版本，但不会改写已有借阅的规则快照。">
      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="version" value="<c:out value='${rule.version}'/>"><button class="detail-btn ghost" type="submit">恢复默认</button>
    </form>
  </section>
  <section class="detail-card rule-defaults">
    <h2 class="detail-section-title">默认值</h2>
    <dl class="detail-grid">
      <div><dt>借阅额度</dt><dd>5 本</dd></div><div><dt>初始借期</dt><dd>30 天</dd></div>
      <div><dt>单次续借</dt><dd>15 天</dd></div><div><dt>最多续借</dt><dd>1 次</dd></div>
      <div><dt>逾期禁借</dt><dd>是</dd></div><div><dt>逾期续借</dt><dd>否</dd></div>
      <div><dt>金额估算</dt><dd>关闭</dd></div><div><dt>每日估算金额</dt><dd>0.20 元</dd></div>
    </dl>
  </section>
</main>
<%@ include file="../common/workspace-footer.jspf" %></body></html>
