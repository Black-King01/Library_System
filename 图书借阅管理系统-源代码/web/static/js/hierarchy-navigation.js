(() => {
  'use strict';
  const script = document.querySelector('script[data-hierarchy-navigation]');
  if (!script) return;
  const context = script.dataset.context || '';
  const storagePrefix = 'library.pageHierarchy:' + context + ':';
  const documentUrl = location.pathname + location.search + location.hash;
  const loginUrl = context + '/login';
  const adminHome = context + '/admin/stats';
  const readerHome = context + '/reader/borrows';
  let loading = false;

  // 只存页面地址和层级，不存账号、密码、CSRF或登录态。
  function read(key) {
    try { return JSON.parse(sessionStorage.getItem(storagePrefix + key)); }
    catch (_) { return null; }
  }
  function write(key, value) {
    try { sessionStorage.setItem(storagePrefix + key, JSON.stringify(value)); }
    catch (_) { /* 浏览器禁止存储时，后续页面仍可重建自己的父级路径。 */ }
  }
  function remove(key) {
    try { sessionStorage.removeItem(storagePrefix + key); }
    catch (_) { }
  }
  function localUrl(value) {
    const url = new URL(value, location.origin);
    if (url.origin !== location.origin || !(url.pathname === context || url.pathname.startsWith(context + '/'))) return null;
    return url;
  }
  function relative(url) { return url.pathname + url.search + url.hash; }
  function chainFor(value) {
    const url = localUrl(value);
    if (!url) return null;
    const path = url.pathname.slice(context.length);
    const full = relative(url);
    if (path === '/login') return [loginUrl];
    if (path === '/register') return [loginUrl, full];
    if (['/admin/books', '/books', '/admin/categories'].includes(path)) {
      const home = path === '/admin/books' || document.querySelector('[data-workspace-section="overview"]') ? adminHome : readerHome;
      const list = context + path;
      return ['create', 'edit', 'detail'].includes(url.searchParams.get('mode'))
        ? [loginUrl, home, list, full] : [loginUrl, home, full];
    }
    if (path === '/admin/stats') {
      if (['#books', '#categories', '#borrows', '#rules'].includes(url.hash)) return [loginUrl, adminHome, full];
      return [loginUrl, full];
    }
    if (path === '/reader/borrows') {
      if (url.hash === '#catalog' || ['detail'].includes(url.searchParams.get('mode'))) return [loginUrl, readerHome, full];
      return [loginUrl, full];
    }
    if (path === '/admin/users') {
      const list = context + '/admin/users?deleted=all';
      return ['edit', 'detail'].includes(url.searchParams.get('mode'))
        ? [loginUrl, adminHome, list, full] : [loginUrl, adminHome, full];
    }
    if (path === '/admin/readers') {
      const list = context + '/admin/readers?approvalStatus=PENDING';
      return url.hash === '#review' || ['edit', 'detail', 'create'].includes(url.searchParams.get('mode'))
        ? [loginUrl, adminHome, list, full] : [loginUrl, adminHome, full];
    }
    if (path === '/admin/borrows') {
      const list = context + '/admin/borrows';
      return ['detail', 'create'].includes(url.searchParams.get('mode'))
        ? [loginUrl, adminHome, list, full] : [loginUrl, adminHome, full];
    }
    if (['/admin/books', '/admin/categories', '/admin/rules'].includes(path)) return [loginUrl, adminHome, full];
    // POST错误页只保留展示；后退/刷新使用可安全GET的父页或编辑页，不重放POST。
    if (path === '/admin/user/status') {
      const id = document.querySelector('form.edit-form input[name="id"]')?.value;
      if (id && /^[0-9]+$/.test(id)) return [loginUrl, adminHome, context + '/admin/users?deleted=all', context + '/admin/users?mode=edit&id=' + encodeURIComponent(id)];
    }
    if (path === '/admin/book/save') {
      const id = document.querySelector('form.book-form input[name="id"]')?.value;
      const formUrl = context + '/admin/books?mode=' + (id && /^[0-9]+$/.test(id) ? 'edit&id=' + encodeURIComponent(id) : 'create');
      return [loginUrl, adminHome, context + '/admin/books', formUrl];
    }
    if (path === '/admin/category/save') {
      const id = document.querySelector('form.category-form input[name="id"]')?.value;
      const formUrl = context + '/admin/categories?mode=' + (id && /^[0-9]+$/.test(id) ? 'edit&id=' + encodeURIComponent(id) : 'create');
      return [loginUrl, adminHome, context + '/admin/categories', formUrl];
    }
    if (path === '/admin/reader/approve') return [loginUrl, adminHome, context + '/admin/readers?approvalStatus=PENDING', context + '/admin/readers?approvalStatus=PENDING#review'];
    return null;
  }
  function key(value) {
    const url = localUrl(value);
    const path = url.pathname.slice(context.length);
    if (['/admin/books', '/books', '/admin/categories'].includes(path)) return path + (['create', 'edit', 'detail'].includes(url.searchParams.get('mode')) ? ':' + url.searchParams.get('mode') + ':' + (url.searchParams.get('id') || '') : '');
    if (path === '/admin/stats') return path + (['#books', '#categories', '#borrows', '#rules'].includes(url.hash) ? url.hash : '');
    if (path === '/reader/borrows') return path + (url.hash === '#catalog' ? '#catalog' : url.searchParams.get('mode') === 'detail' ? ':detail:' + url.searchParams.get('id') : '');
    if (path === '/admin/users') return path + (['edit', 'detail'].includes(url.searchParams.get('mode')) ? ':edit:' + url.searchParams.get('id') : '');
    if (path === '/admin/readers') return path + (url.hash === '#review' ? '#review' : '');
    if (path === '/admin/borrows') return path + (['create', 'detail'].includes(url.searchParams.get('mode')) ? ':' + url.searchParams.get('mode') + ':' + (url.searchParams.get('id') || '') : '');
    return path;
  }
  function stateFor(nodes, index, branch) {
    return { libraryHierarchy: 1, context, branch, index, nodes: nodes.slice(0, index + 1) };
  }
  function owned(state) {
    return state && state.libraryHierarchy === 1 && state.context === context && typeof state.branch === 'string'
      && Array.isArray(state.nodes) && state.index === state.nodes.length - 1 && state.index >= 0
      && state.nodes.every(value => typeof value === 'string' && localUrl(value));
  }
  function display(state, refresh = false) {
    if (loading) return;
    write('cursor', state);
    const target = state.nodes[state.index];
    // POST校验失败的HTML已是编辑页；其安全GET地址只用于历史记录，不能立即重载丢掉错误与输入。
    const before = localUrl(initial[initial.length - 1]);
    const after = localUrl(target);
    const workspace = document.getElementById('workspace-preview');
    if (workspace && before.pathname === after.pathname && before.search === after.search) {
      window.dispatchEvent(new Event('hashchange'));
      return;
    }
    if (!refresh && before.pathname === after.pathname && before.search === after.search) return;
    loading = true;
    // History API已改地址，但HTML可能还是审核/账号页。同地址带hash的replace只做页内跳转。
    // 先通过无hash地址发起GET加载，在新文档中恢复目标hash，确保地址、内容与选中导航一致。
    const loadUrl = after.pathname + after.search;
    write('handoff', { url: loadUrl, state, expires: Date.now() + 30000 });
    location.replace(loadUrl);
  }
  function apply(nodes, ancestor, branch) {
    history.replaceState(stateFor(nodes, ancestor, branch), '', nodes[ancestor]);
    for (let index = ancestor + 1; index < nodes.length; index++) history.pushState(stateFor(nodes, index, branch), '', nodes[index]);
    display(history.state);
  }
  function settle(event) {
    if (loading || !owned(history.state)) return;
    const current = history.state;
    const active = read('active');
    // 长会话达到浏览器历史容量时，部分合成父级条目可能被丢弃。
    // 遇到旧分支按当前页面的逻辑父级恢复，不能直接把仍有效的用户送回登录页。
    if (active && active !== current.branch) {
      const cursor = read('cursor');
      const nodes = owned(cursor) && cursor.branch === active && cursor.index > 0 ? cursor.nodes.slice(0, -1) : [loginUrl];
      const parent = stateFor(nodes, nodes.length - 1, active);
      history.replaceState(parent, '', nodes[nodes.length - 1]);
      display(parent);
      return;
    }
    const pending = read('pending');
    if (pending && pending.branch === current.branch && pending.ancestor === current.index) {
      remove('pending');
      apply(pending.nodes, current.index, current.branch);
      return;
    }
    display(current, event?.type === 'pageshow' && event.persisted && !document.getElementById('workspace-preview'));
  }
  function navigate(value) {
    const nodes = chainFor(value);
    const current = history.state;
    if (!nodes || !owned(current)) return false;
    let ancestor = -1;
    for (let index = 0; index < Math.min(nodes.length, current.nodes.length); index++) {
      if (key(nodes[index]) !== key(current.nodes[index])) break;
      ancestor = index;
    }
    if (ancestor < 0) return false;
    if (nodes.length === current.nodes.length && ancestor === current.index - 1) {
      // 同一父级的菜单直接替换当前位置，保留原父级供后退使用。
      // 不能先history.go回首页，否则hashchange会先渲染首页，并在目标JSP加载期间闪现。
      apply(nodes, current.index, current.branch);
    } else if (current.index > ancestor) {
      write('pending', { nodes, ancestor, branch: current.branch });
      history.go(ancestor - current.index);
    } else {
      apply(nodes, ancestor, current.branch);
    }
    return true;
  }

  const initial = chainFor(location.href);
  if (!initial) return;
  const handoff = read('handoff');
  remove('handoff');
  if (handoff && handoff.expires > Date.now() && handoff.url === documentUrl && owned(handoff.state)) {
    history.replaceState(handoff.state, '', handoff.state.nodes[handoff.state.index]);
    write('active', handoff.state.branch);
  } else if (!owned(history.state)) {
    const branch = crypto.randomUUID();
    history.replaceState(stateFor(initial, 0, branch), '', initial[0]);
    for (let index = 1; index < initial.length; index++) history.pushState(stateFor(initial, index, branch), '', initial[index]);
    write('active', branch);
  }
  window.addEventListener('popstate', settle);
  window.addEventListener('pageshow', settle);
  document.addEventListener('click', event => {
    if (event.defaultPrevented || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    const anchor = event.target.closest('a[href]');
    if (!anchor || anchor.hasAttribute('download') || (anchor.target && anchor.target !== '_self')) return;
    if (navigate(anchor.href)) event.preventDefault();
  });
  // 仅接管GET检索的页面跳转，不改字段，不接管任何POST业务提交。
  document.addEventListener('submit', event => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement) || form.method.toLowerCase() !== 'get' || (form.target && form.target !== '_self')) return;
    const target = localUrl(form.action);
    if (!target || !['/admin/users', '/admin/readers', '/admin/books', '/books', '/admin/categories'].includes(target.pathname.slice(context.length))) return;
    const query = new URLSearchParams();
    for (const [name, value] of new FormData(form)) if (typeof value === 'string') query.append(name, value);
    if (event.submitter?.name) query.append(event.submitter.name, event.submitter.value);
    target.search = query.toString();
    if (navigate(target.href)) event.preventDefault();
  });
  settle();
})();
