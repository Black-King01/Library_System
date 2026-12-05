<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>请求未完成</title>
<style>
*{box-sizing:border-box}
body{margin:0;min-height:100vh;background:#f3f6f5;color:#1f2b2c;font-family:"Segoe UI","Microsoft YaHei",system-ui,sans-serif}
.err-top{display:flex;align-items:center;gap:10px;height:60px;padding:0 28px;background:#fff;border-bottom:1px solid #e7ecea}
.err-logo{width:30px;height:30px;display:grid;place-items:center;border-radius:8px;background:#0d5c5a;color:#fff;font-size:14px;font-weight:700}
.err-brand{font-size:16px;font-weight:600}
.err-main{max-width:920px;margin:44px auto;padding:0 20px}
.err-crumb{margin-bottom:12px;color:#8a9897;font-size:13px}
.err-card{display:grid;grid-template-columns:minmax(0,1.5fr) minmax(0,1fr);gap:30px;padding:36px 40px;border:1px solid #e7ecea;border-radius:14px;background:#fff;box-shadow:0 12px 34px rgba(31,43,44,.06)}
.err-icon{display:grid;place-items:center;width:56px;height:56px;border-radius:50%;background:#e9f5f3;color:#0d5c5a}
.err-left h1{margin:16px 0 10px;font-size:24px;font-weight:600}
.err-badge{display:inline-block;margin-bottom:16px;padding:4px 12px;border-radius:999px;background:#fef3e2;color:#b7791f;font-size:13px;font-weight:600}
.err-msg{max-width:460px;margin:0 0 24px;color:#6b7a7a;font-size:15px;line-height:1.7}
.err-btn{display:inline-flex;align-items:center;justify-content:center;padding:10px 24px;border:1px solid transparent;border-radius:9px;font-family:inherit;font-size:15px;font-weight:600;text-decoration:none;cursor:pointer}
.err-btn.primary{background:#0d5c5a;color:#fff}
.err-btn.primary:hover{background:#0a4b49}
.err-side{border-left:1px solid #eef3f1;padding-left:30px}
.err-side h2{margin:4px 0 14px;font-size:15px;font-weight:600}
.err-side ul{margin:0;padding-left:18px;color:#6b7a7a;font-size:14px;line-height:2}
.err-side li::marker{color:#0d5c5a}
@media (max-width:760px){.err-main{margin:24px auto}.err-card{grid-template-columns:1fr;gap:22px;padding:26px 20px}.err-side{border-left:0;border-top:1px solid #eef3f1;padding-left:0;padding-top:20px}}
</style></head>
<body>
<header class="err-top"><span class="err-logo">图</span><span class="err-brand">图书借阅管理系统</span></header>
<main class="err-main">
  <nav class="err-crumb">系统功能 / 请求未完成</nav>
  <section class="err-card">
    <div class="err-left">
      <div class="err-icon"><svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 7.5v5.5"/><path d="M12 16.5h.01"/></svg></div>
      <h1>请求未完成</h1>
      <span class="err-badge">HTTP 状态：<c:out value="${pageContext.response.status}"/></span>
      <p class="err-msg"><c:out value="${empty errorMessage ? '请核对权限、请求参数或当前功能状态。' : errorMessage}"/></p>
      <a class="err-btn primary" href="javascript:history.back()">返回上一页</a>
    </div>
    <aside class="err-side">
      <h2>可尝试</h2>
      <ul>
        <li>阅读上方提示，确认是否满足办理条件</li>
        <li>返回上一页后可调整操作再试</li>
        <li>如持续异常，请联系管理员</li>
      </ul>
    </aside>
  </section>
</main>
</body></html>
