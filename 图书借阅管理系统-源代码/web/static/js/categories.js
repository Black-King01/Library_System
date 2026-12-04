(() => {
  'use strict';
  document.addEventListener('submit', event => {
    const form = event.target;
    if (form instanceof HTMLFormElement && form.matches('.category-form[data-existing="true"]') &&
        form.elements.namedItem('enabled')?.value === 'false' && !window.confirm('确认保存为停用状态？存在上架图书时系统会拒绝停用。')) event.preventDefault();
  });
})();
