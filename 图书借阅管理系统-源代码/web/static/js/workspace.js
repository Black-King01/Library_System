(() => {
  'use strict';
  const unavailable = '该功能接口尚未实现';
  const toggle = document.getElementById('workspace-menu-toggle');
  const navigation = document.getElementById('workspace-navigation');
  if (toggle && navigation) {
    toggle.addEventListener('click', () => {
      const expanded = toggle.getAttribute('aria-expanded') === 'true';
      toggle.setAttribute('aria-expanded', String(!expanded));
      toggle.textContent = expanded ? '展开菜单' : '收起菜单';
      navigation.hidden = expanded;
    });
    window.matchMedia('(min-width: 761px)').addEventListener('change', event => {
      if (event.matches) {
        navigation.hidden = false;
        toggle.setAttribute('aria-expanded', 'true');
        toggle.textContent = '收起菜单';
      }
    });
  }

  // 已接入页面只共用导航布局；绝不拦截它们的注册、审核、账号或退出表单。
  const preview = document.getElementById('workspace-preview');
  if (!preview) return;
  const view = document.getElementById('workspace-view');
  const dialog = document.getElementById('workspace-dialog');
  const admin = preview.dataset.role === 'ADMIN';
  const escape = value => String(value).replace(/[&<>"']/g, character => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[character]);
  const error = () => `<div class="workspace-banner" role="alert"><strong>${unavailable}</strong></div>`;
  const button = (label, action = 'unavailable', primary = false) => `<button type="button" data-workspace-action="${action}"${primary ? ' class="primary"' : ''}>${escape(label)}</button>`;
  const options = choices => choices.map(label => `<option>${escape(label)}</option>`).join('');
  const select = (label, choices) => `<label>${escape(label)}<select aria-label="${escape(label)}">${options(choices)}</select></label>`;
  const search = (label, placeholder) => `<label class="workspace-search">${escape(label)}<input type="search" aria-label="${escape(label)}" placeholder="${escape(placeholder)}" maxlength="100"></label>`;
  const table = columns => `<div class="workspace-table-scroll"><table class="workspace-table"><thead><tr>${columns.map(label => `<th scope="col">${escape(label)}</th>`).join('')}</tr></thead><tbody><tr><td colspan="${columns.length}" class="workspace-empty-cell"><div class="workspace-empty" role="alert"><strong>${unavailable}</strong><p>数据尚不可用</p></div></td></tr></tbody></table></div>`;
  const pagination = () => '<div class="workspace-pagination"><span>总条数 — · 当前页 — / 总页数 —</span><button type="button" disabled>上一页</button><button type="button" disabled>下一页</button></div>';
  const heading = (title, description, partial = false) => `<div class="workspace-heading"><div><h1>${escape(title)}</h1><p class="workspace-subtitle">${escape(description)}</p></div><span class="workspace-badge">${partial ? '资格已接入 · 借阅接口未实现' : '接口未实现'}</span></div>`;
  const feedback = () => '<div id="workspace-action-feedback" hidden role="alert" class="workspace-banner"></div>';
  const field = (label, type = 'text', placeholder = '', attributes = '') => `<label class="workspace-field">${escape(label)}<input type="${type}" placeholder="${escape(placeholder)}" ${attributes}></label>`;
  const fieldSelect = (label, choices) => `<label class="workspace-field">${escape(label)}<select aria-label="${escape(label)}">${options(choices)}</select></label>`;

  function overview() {
    const summary = document.getElementById('workspace-summary');
    if (summary) return summary.innerHTML;
    return heading('统计首页', '全局借阅统计与热门图书') +
      `<div class="workspace-metrics">${['当前借出', '当前逾期', '累计借阅'].map(label => `<section class="workspace-metric"><span>${label}</span><strong aria-label="数据不可用">—</strong></section>`).join('')}</div>` +
      '<h2>热门图书 · 累计借阅前5名</h2>' + table(['排名', '图书名称', '累计借阅次数']) +
      '<div class="workspace-actions"><a class="workspace-button primary" href="' + navigation.querySelector('[data-workspace-section="reviews"]').href + '">审核读者申请</a><a class="workspace-button" href="' + navigation.querySelector('[data-workspace-section="accounts"]').href + '">读者账号管理</a></div>';
  }
  function books() {
    return heading(admin ? '图书管理' : '图书检索', admin ? '书目、分类、库存、封面与上下架维护' : '检索上架图书，查看图书详情与可借库存') +
      '<div class="workspace-toolbar">' + search('关键词', '书名、作者或ISBN') +
      select('分类', ['分类未获取']) + (admin ? select('图书状态', ['全部状态', '上架', '下架']) : '') +
      button('查询', 'unavailable', true) + (admin ? button('新增图书', 'new-book') : '') + '</div>' +
      table(admin ? ['书名 / ISBN', '作者 / 出版社', '分类', '可借 / 总库存', '状态', '操作'] : ['书名 / ISBN', '作者 / 出版社', '分类', '可借库存', '操作']) + pagination() + feedback();
  }
  function categories() {
    return heading('分类管理', '维护分类名称、启停状态及受控删除') + '<div class="workspace-toolbar">' +
      button('新增分类', 'new-category', true) + '</div>' + table(['分类名称', '状态', '操作']) + feedback();
  }
  function borrows() {
    return heading(admin ? '借阅管理' : '我的借阅', admin ? '全馆借阅查询、代办借还续借与已还归档' : '本人借阅、应还日期、逾期及续借归还', !admin) +
      (!admin ? '<div class="workspace-metrics"><section class="workspace-metric"><span>当前借阅</span><strong>—</strong></section><section class="workspace-metric"><span>当前逾期</span><strong>—</strong></section><section class="workspace-metric"><span>有效借阅额度</span><strong>—</strong></section></div>' : '') +
      '<div class="workspace-toolbar">' + (admin ? search('读者', '选择或检索目标读者') : '') +
      select('借阅状态', ['全部状态', '未归还', '已归还']) + select('逾期筛选', ['全部记录', '只看当前逾期']) +
      (admin ? select('归档筛选', ['未归档', '已归档']) : '') + button('查询', 'unavailable', true) +
      (admin ? button('办理借书', 'new-borrow') : '') + '</div>' +
      table(admin ? ['读者 / 图书', '借出时间', '应还日期', '归还时间', '状态 / 逾期', '续借次数 / 估算金额', '操作'] : ['图书', '借出时间', '应还日期', '归还时间', '状态 / 逾期', '续借次数 / 估算金额', '操作']) +
      pagination() + '<p class="workspace-help" style="margin-top:16px">金额仅作估算，不涉及实际收付款。</p>' + feedback();
  }
  function rules() {
    return heading('借阅规则', '统一借期、额度、续借及逾期规则') + error() + '<section class="workspace-panel"><div class="workspace-grid">' +
      field('最多借阅 / 本', 'number', '当前规则未获取', 'min="1" max="50"') + field('初始借期 / 天', 'number', '当前规则未获取', 'min="1" max="180"') +
      field('每次续借 / 天', 'number', '当前规则未获取', 'min="1" max="90"') + field('最多续借 / 次', 'number', '当前规则未获取', 'min="0" max="5"') +
      fieldSelect('有逾期禁止新借', ['当前规则未获取', '是', '否']) + fieldSelect('允许逾期续借', ['当前规则未获取', '是', '否']) +
      fieldSelect('启用金额估算', ['当前规则未获取', '是', '否']) + field('每日估算费率 / 元', 'number', '当前规则未获取', 'min="0" max="100" step="0.01"') +
      '</div><div class="workspace-actions">' + button('保存规则', 'unavailable', true) + button('恢复默认', 'unavailable') +
      '</div><p class="workspace-help" style="margin-top:16px">当前规则与版本尚未获取，修改不会提交或保存。</p></section>' + feedback();
  }

  const screens = admin ? { overview, books, categories, borrows, rules } : { borrows, catalog: books };
  function render() {
    const section = location.hash.slice(1);
    if ((admin && ['books', 'categories'].includes(section)) || (!admin && section === 'catalog')) {
      location.replace(navigation.querySelector('[data-workspace-section="' + section + '"]').href);
      return;
    }
    const selected = Object.hasOwn(screens, section) ? section : admin ? 'overview' : 'borrows';
    view.innerHTML = screens[selected]();
    navigation.querySelectorAll('[data-workspace-section]').forEach(link => {
      if (link.dataset.workspaceSection === selected) link.setAttribute('aria-current', 'page');
      else link.removeAttribute('aria-current');
    });
    document.title = '图书借阅管理系统 · ' + view.querySelector('h1').textContent;
  }
  window.addEventListener('hashchange', render);
  render();

  function showError() {
    const message = document.getElementById('workspace-action-feedback');
    if (message) { message.hidden = false; message.textContent = unavailable; }
  }
  function openDialog(action) {
    let title, content;
    if (action === 'new-book') {
      title = '新增图书';
      content = field('ISBN', 'text', '请输入ISBN-10或ISBN-13') + field('书名', 'text', '请输入书名', 'maxlength="150"') +
        field('作者', 'text', '请输入作者', 'maxlength="100"') + field('出版社', 'text', '请输入出版社', 'maxlength="100"') +
        fieldSelect('分类', ['分类未获取']) + field('总库存', 'number', '请输入总库存', 'min="0" max="10000"') + fieldSelect('图书状态', ['请选择', '上架', '下架']);
    } else if (action === 'new-category') {
      title = '新增分类';
      content = field('分类名称', 'text', '请输入分类名称', 'maxlength="50"') + fieldSelect('分类状态', ['请选择', '启用', '停用']);
    } else {
      title = '办理借书';
      content = fieldSelect('目标读者', ['读者信息未获取']) + fieldSelect('借阅图书', ['图书信息未获取']);
    }
    document.getElementById('workspace-dialog-title').textContent = title;
    document.getElementById('workspace-dialog-content').innerHTML = error() +
      '<form method="dialog" data-unimplemented-form novalidate><div class="workspace-grid">' + content +
      '</div><div class="workspace-actions"><button type="submit" class="primary">保存</button><button type="button" data-close-workspace-dialog>取消</button></div><p class="workspace-help" style="margin-top:12px">此功能尚未开放，填写内容不会提交或保存。</p></form>';
    dialog.showModal();
  }
  preview.addEventListener('click', event => {
    const button = event.target.closest('[data-workspace-action]');
    if (!button) return;
    if (button.dataset.workspaceAction === 'unavailable') showError();
    else openDialog(button.dataset.workspaceAction);
  });
  dialog.addEventListener('click', event => {
    if (event.target.closest('[data-close-workspace-dialog]')) dialog.close();
  });
  dialog.addEventListener('submit', event => {
    event.preventDefault();
    dialog.querySelector('[role="alert"] strong').textContent = unavailable;
  });
})();
