(() => {
  'use strict';
  // 修改只走已有POST表单；取消确认时不发送请求，不模拟成功。
  // 使用自定义确认弹窗替代浏览器原生 confirm，视觉与本系统一致。
  let activeForm = null;
  let modal = null;

  function buildModal() {
    if (modal) return modal;
    modal = document.createElement('div');
    modal.className = 'confirm-backdrop';
    modal.setAttribute('hidden', '');
    modal.innerHTML =
      '<div class="confirm-dialog" role="dialog" aria-modal="true" aria-labelledby="confirm-title">' +
      '<h2 id="confirm-title" class="confirm-title">操作确认</h2>' +
      '<p class="confirm-message"></p>' +
      '<div class="confirm-actions">' +
      '<button type="button" class="confirm-cancel">取消</button>' +
      '<button type="button" class="confirm-ok">确定</button>' +
      '</div></div>';
    document.body.appendChild(modal);

    modal.querySelector('.confirm-cancel').addEventListener('click', close);
    modal.querySelector('.confirm-ok').addEventListener('click', () => {
      const form = activeForm;
      close();
      if (!form) return;
      form.removeAttribute('data-confirm');
      if (typeof form.requestSubmit === 'function') form.requestSubmit();
      else form.submit();
    });
    modal.addEventListener('click', event => { if (event.target === modal) close(); });
    document.addEventListener('keydown', event => {
      if (event.key === 'Escape' && !modal.hasAttribute('hidden')) close();
    });
    return modal;
  }

  function open(form) {
    activeForm = form;
    const view = buildModal();
    const message = form.dataset.confirm || '确认执行该操作？';
    view.querySelector('.confirm-message').textContent = message;
    view.querySelector('.confirm-dialog').classList.toggle('is-danger', message.indexOf('删除') !== -1);
    view.querySelector('.confirm-ok').textContent = message.indexOf('删除') !== -1 ? '确认删除' : '确定';
    view.removeAttribute('hidden');
    requestAnimationFrame(() => view.classList.add('is-open'));
    view.querySelector('.confirm-ok').focus();
  }

  function close() {
    if (!modal) return;
    modal.classList.remove('is-open');
    modal.setAttribute('hidden', '');
    activeForm = null;
  }

  document.addEventListener('submit', event => {
    const form = event.target;
    if (form instanceof HTMLFormElement && form.dataset.confirm) {
      event.preventDefault();
      open(form);
    }
  });
})();
