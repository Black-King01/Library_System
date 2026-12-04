(() => {
  'use strict';
  const fields = ['currentBorrowed', 'overdueCount', 'totalBorrowCount'];
  function valid(data) {
    return data && fields.every(key => Number.isSafeInteger(data[key]) && data[key] >= 0) &&
      data.overdueCount <= data.currentBorrowed && data.currentBorrowed <= data.totalBorrowCount &&
      Array.isArray(data.topBooks) && data.topBooks.length <= 5 && data.topBooks.every(book =>
        Number.isSafeInteger(book.bookId) && book.bookId > 0 && typeof book.title === 'string' &&
        Number.isSafeInteger(book.borrowCount) && book.borrowCount > 0);
  }
  function table(panel, books, message) {
    const body = panel.querySelector('[data-stats-top]');
    body.replaceChildren();
    books.forEach((book, index) => {
      const row = document.createElement('tr');
      row.dataset.statBookId = String(book.bookId);
      [index + 1, book.title, book.borrowCount].forEach(value => { const cell = document.createElement('td'); cell.textContent = String(value); row.append(cell); });
      body.append(row);
    });
    if (!books.length) {
      const row = document.createElement('tr'), cell = document.createElement('td');
      cell.colSpan = 3; cell.className = 'workspace-empty-cell'; cell.textContent = message; row.append(cell); body.append(row);
    }
  }
  async function refresh(button) {
    if (button.disabled) return;
    const panel = button.closest('[data-stats-panel]'), feedback = panel.querySelector('[data-stats-feedback]');
    const controller = new AbortController(), timeout = setTimeout(() => controller.abort(), 15000);
    button.disabled = true; button.textContent = '刷新中…'; panel.setAttribute('aria-busy', 'true'); feedback.hidden = true;
    try {
      const response = await fetch(panel.dataset.statsApi, { method: 'GET', credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' }, signal: controller.signal });
      const result = await response.json();
      if (!response.ok || result.code !== 'OK' || !valid(result.data)) throw new Error(response.status === 401 ? '请重新登录后查看统计' : '统计暂时不可用，请稍后重试');
      if (!panel.isConnected) return;
      fields.forEach(key => { panel.querySelector('[data-stat="' + key + '"]').textContent = String(result.data[key]); });
      table(panel, result.data.topBooks, '暂无借阅记录');
      feedback.textContent = '统计已更新'; feedback.setAttribute('role', 'status'); feedback.hidden = false;
    } catch (error) {
      if (!panel.isConnected) return;
      // 查询失败明确显示不可用，不能把失败当成零借阅或继续标记旧数据为已更新。
      fields.forEach(key => { panel.querySelector('[data-stat="' + key + '"]').textContent = '—'; });
      table(panel, [], '统计暂时不可用');
      feedback.textContent = error.message === '请重新登录后查看统计' ? error.message : '统计暂时不可用，请稍后重试';
      feedback.setAttribute('role', 'alert'); feedback.hidden = false;
    } finally {
      clearTimeout(timeout); button.disabled = false; button.textContent = '刷新统计'; panel.removeAttribute('aria-busy');
      // hash导航回来仍保留本页最后一次真实查询的结果或明确错误状态。
      const template = document.getElementById('workspace-summary');
      if (panel.isConnected && template) template.innerHTML = panel.outerHTML;
    }
  }
  document.addEventListener('click', event => {
    const button = event.target.closest('[data-refresh-stats]');
    if (button) refresh(button);
  });
})();
