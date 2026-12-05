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
  function setField(panel, key, value) {
    panel.querySelectorAll('[data-stat="' + key + '"]').forEach(node => { node.textContent = String(value); });
  }
  function table(panel, books, message) {
    const body = panel.querySelector('[data-stats-top]');
    body.replaceChildren();
    books.forEach((book, index) => {
      const row = document.createElement('tr');
      row.dataset.statBookId = String(book.bookId);
      const rankCell = document.createElement('td');
      const rank = document.createElement('span');
      rank.className = 'stats-rank';
      rank.textContent = String(index + 1);
      rankCell.append(rank);
      const titleCell = document.createElement('td');
      const cover = document.createElement('span');
      cover.className = 'stats-book-cover';
      cover.setAttribute('aria-hidden', 'true');
      cover.textContent = '书';
      const title = document.createElement('span');
      title.className = 'stats-book-title';
      title.textContent = book.title;
      titleCell.append(cover, title);
      const countCell = document.createElement('td');
      countCell.textContent = String(book.borrowCount);
      row.append(rankCell, titleCell, countCell);
      body.append(row);
    });
    if (!books.length) {
      const row = document.createElement('tr'), cell = document.createElement('td');
      cell.colSpan = 3;
      cell.className = 'stats-empty-cell';
      cell.textContent = message;
      row.append(cell);
      body.append(row);
    }
  }
  function bars(panel, books, message) {
    const host = panel.querySelector('[data-stats-bars]');
    host.replaceChildren();
    if (!books.length) {
      const empty = document.createElement('div');
      empty.className = 'stats-chart-empty';
      empty.textContent = message;
      host.append(empty);
      return;
    }
    const max = Math.max(...books.map(book => book.borrowCount), 1);
    books.forEach(book => {
      const item = document.createElement('div');
      item.className = 'stats-bar-item';
      const value = document.createElement('span');
      value.className = 'stats-bar-value';
      value.textContent = String(book.borrowCount);
      const track = document.createElement('div');
      track.className = 'stats-bar-track';
      const bar = document.createElement('i');
      bar.style.height = Math.max(4, Math.round(book.borrowCount * 100 / max)) + '%';
      track.append(bar);
      const label = document.createElement('small');
      label.title = book.title;
      label.textContent = book.title;
      item.append(value, track, label);
      host.append(item);
    });
  }
  function charts(panel, data) {
    const normal = data.currentBorrowed - data.overdueCount;
    setField(panel, 'normalCount', normal);
    setField(panel, 'topBorrowCount', data.topBooks.length ? data.topBooks[0].borrowCount : 0);
    const normalPct = data.currentBorrowed > 0 ? normal * 100 / data.currentBorrowed : 0;
    const donut = panel.querySelector('[data-stats-donut]');
    if (donut) {
      donut.classList.toggle('is-empty', data.currentBorrowed === 0);
      donut.style.setProperty('--normal', normalPct + '%');
      const center = donut.querySelector('strong');
      if (center) center.textContent = String(data.currentBorrowed);
    }
    const normalTrack = panel.querySelector('[data-stats-progress="normal"]');
    if (normalTrack) normalTrack.style.width = normalPct + '%';
    const overdueTrack = panel.querySelector('[data-stats-progress="overdue"]');
    if (overdueTrack) overdueTrack.style.width = (data.currentBorrowed > 0 ? 100 - normalPct : 0) + '%';
    bars(panel, data.topBooks, '暂无借阅记录');
  }
  function unavailable(panel) {
    fields.forEach(key => setField(panel, key, '—'));
    setField(panel, 'normalCount', '—');
    setField(panel, 'topBorrowCount', '—');
    const donut = panel.querySelector('[data-stats-donut]');
    if (donut) {
      donut.classList.add('is-empty');
      donut.style.setProperty('--normal', '0%');
      const center = donut.querySelector('strong');
      if (center) center.textContent = '—';
    }
    panel.querySelectorAll('[data-stats-progress]').forEach(node => { node.style.width = '0%'; });
    bars(panel, [], '统计暂时不可用');
    table(panel, [], '统计暂时不可用');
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
      fields.forEach(key => setField(panel, key, result.data[key]));
      table(panel, result.data.topBooks, '暂无借阅记录');
      charts(panel, result.data);
      feedback.textContent = '统计已更新'; feedback.setAttribute('role', 'status'); feedback.hidden = false;
    } catch (error) {
      if (!panel.isConnected) return;
      // 查询失败明确显示不可用，不能把失败当成零借阅或继续标记旧数据为已更新。
      unavailable(panel);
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
