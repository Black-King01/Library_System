(() => {
  'use strict';
  // 修改只走已有POST表单；取消确认时不发送请求，不模拟成功。
  document.addEventListener('submit', event => {
    const form = event.target;
    if (form instanceof HTMLFormElement && form.dataset.confirm && !window.confirm(form.dataset.confirm)) event.preventDefault();
  });
})();
