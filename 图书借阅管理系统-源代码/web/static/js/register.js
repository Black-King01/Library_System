(() => {
  'use strict';
  const form = document.getElementById('register-form');
  if (!form) return;
  form.noValidate = true;
  const fields = ['username', 'password', 'name'].map(id => document.getElementById(id));
  const button = document.getElementById('register-button');
  form.addEventListener('submit', event => {
    const [username, password, name] = fields;
    username.value = username.value.trim();
    name.value = name.value.trim();
    const errors = [
      /^[A-Za-z0-9_]{4,50}$/.test(username.value) ? '' : '用户名为4—50位字母、数字或下划线',
      /^[\x20-\x7E]{8,64}$/.test(password.value) ? '' : '密码须为8—64个可打印ASCII字符',
      name.value && [...name.value].length <= 50 ? '' : '姓名须为1—50个字符'
    ];
    fields.forEach((field, index) => {
      document.getElementById(field.id + '-error').textContent = errors[index];
      field.setAttribute('aria-invalid', errors[index] ? 'true' : 'false');
    });
    const invalid = errors.findIndex(Boolean);
    if (invalid >= 0) { event.preventDefault(); fields[invalid].focus(); return; }
    button.disabled = true;
    button.textContent = '正在注册…';
  });
  window.addEventListener('pageshow', () => { button.disabled = false; button.textContent = '注册'; });
})();
