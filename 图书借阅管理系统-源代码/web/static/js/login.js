(() => {
  'use strict';
  const form = document.getElementById('login-form');
  if (!form) return;
  const username = document.getElementById('username');
  const password = document.getElementById('password');
  const button = document.getElementById('login-button');
  const idleButtonHtml = button.innerHTML;
  form.noValidate = true;
  function error(input, text) {
    document.getElementById(input.id + '-error').textContent = text;
    input.setAttribute('aria-invalid', text ? 'true' : 'false');
  }
  form.addEventListener('submit', event => {
    username.value = username.value.trim();
    const usernameError = !username.value ? '请输入用户名'
      : !/^[A-Za-z0-9_]{4,50}$/.test(username.value) ? '用户名为4—50位字母、数字或下划线' : '';
    const passwordError = !password.value ? '请输入密码'
      : !/^[\x20-\x7E]{1,64}$/.test(password.value) ? '密码最多64个可打印ASCII字符' : '';
    error(username, usernameError);
    error(password, passwordError);
    if (usernameError || passwordError) {
      event.preventDefault();
      (usernameError ? username : password).focus();
      return;
    }
    button.disabled = true;
    button.textContent = '正在登录…';
  });
  window.addEventListener('pageshow', () => {
    button.disabled = false;
    button.innerHTML = idleButtonHtml;
  });
})();
