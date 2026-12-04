"""Isolated loopback Tomcat authentication checks; SELECT-only DB access, no data changes."""
import argparse
import html
import http.cookiejar
import json
from pathlib import Path
import re
import shutil
import socket
import subprocess
import time
import urllib.error
import urllib.request
import uuid
import urllib.parse

parser = argparse.ArgumentParser()
parser.add_argument("--tomcat-home", type=Path, required=True)
parser.add_argument("--jdk-home", type=Path, required=True)
parser.add_argument("--config", type=Path, required=True, help="Private local teaching DB configuration; never printed")
parser.add_argument("--accounts", type=Path, help="Private seed demo account file for positive authentication checks")
parser.add_argument("--keep-running", action="store_true", help="Keep this isolated test server for browser QA; caller must stop it")
args = parser.parse_args()
project = Path(__file__).resolve().parent.parent
home = args.tomcat_home.resolve()
java = args.jdk_home.resolve() / "bin/java.exe"
war = project / "build/library.war"
if not java.is_file() or not war.is_file():
    raise SystemExit("Build the WAR and provide a valid JDK first")
base = project / "build" / ("smoke-" + uuid.uuid4().hex)
for name in ["conf", "logs", "temp", "work", "webapps"]:
    (base / name).mkdir(parents=True, exist_ok=True)
# 独立复制构建产物，避免Windows下测试Tomcat锁住后续构建的library.war。
isolated_war = base / "webapps/library.war"
shutil.copyfile(war,isolated_war)
for name in ["web.xml", "catalina.properties", "logging.properties"]:
    shutil.copyfile(home / "conf" / name, base / "conf" / name)
with socket.socket() as sock:
    sock.bind(("127.0.0.1", 0))
    port = sock.getsockname()[1]
server = f'''<Server port="-1">
<Listener className="org.apache.catalina.core.JreMemoryLeakPreventionListener"/>
<Service name="Catalina">
<Connector address="127.0.0.1" port="{port}" protocol="HTTP/1.1" connectionTimeout="10000"/>
<Engine name="Catalina" defaultHost="localhost"><Host name="localhost" appBase="webapps" autoDeploy="false" deployOnStartup="true" unpackWARs="false">
<Context path="/library" docBase="{html.escape(str(isolated_war), quote=True)}">
<CookieProcessor className="org.apache.tomcat.util.http.Rfc6265CookieProcessor" sameSiteCookies="lax"/>
</Context></Host></Engine></Service></Server>'''
(base / "conf/server.xml").write_text(server, encoding="utf-8")
config = base / "application.properties"
private_config = args.config.read_text(encoding="utf-8-sig")
db_url = re.search(r"^db\.url\s*[=:]\s*(.+)$", private_config, re.M)
if not db_url:
    raise SystemExit("Missing db.url in private configuration")
parsed_url = urllib.parse.urlsplit(db_url[1].strip().removeprefix("jdbc:"))
if parsed_url.hostname not in ("127.0.0.1", "localhost", "::1") or parsed_url.path != "/library_db":
    raise SystemExit("Authentication smoke test only permits local library_db; no remote connection was opened")
isolated_config = re.sub(r"^runtime\.root\s*[=:].*$", "runtime.root=" + str(base / "runtime").replace("\\", "/"), private_config, flags=re.M)
config.write_text(isolated_config, encoding="utf-8")
command = [str(java), "-Dfile.encoding=UTF-8", "-Duser.language=en",
           f"-Dcatalina.home={home}", f"-Dcatalina.base={base}",
           f"-Djava.io.tmpdir={base / 'temp'}", f"-Dlibrary.config={config}",
           "-classpath", str(home / "bin/bootstrap.jar") + ";" + str(home / "bin/tomcat-juli.jar"),
           "org.apache.catalina.startup.Bootstrap", "start"]
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None
cookies = http.cookiejar.CookieJar()
# Loopback probes must never use a workstation or environment HTTP proxy.
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}),
    urllib.request.HTTPCookieProcessor(cookies), NoRedirect())
def request(path, method="GET", data=None):
    req = urllib.request.Request(f"http://127.0.0.1:{port}/library" + path, method=method, data=data)
    if data is not None:
        req.add_header("Content-Type", "application/x-www-form-urlencoded")
    try:
        response = opener.open(req, timeout=10)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        return response.status, dict(response.headers), response.read().decode("utf-8", errors="replace")
checks = []
keep = False
def check(name, condition):
    if not condition:
        raise AssertionError(name)
    checks.append(name)
with (base / "console.log").open("wb") as output:
    process = subprocess.Popen(command, stdout=output, stderr=subprocess.STDOUT, cwd=project,
                               creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    last_response = None
    try:
        deadline = time.monotonic() + 100
        while True:
            try:
                status, headers, body = request("/login")
                last_response = (status, body[:400])
                if status == 200:
                    break
            except (OSError, urllib.error.URLError):
                pass
            if process.poll() is not None or time.monotonic() > deadline:
                raise RuntimeError(f"Tomcat probe failed: {last_response}; logs: {base}")
            time.sleep(0.3)
        check("Login JSP compiles with UTF-8", "图书借阅管理系统" in body)
        token = re.search(r'name="csrfToken" value="([a-f0-9]{64})"', body)[1]
        check("Anonymous CSRF token", len(token) == 64)
        check("JSTL core tag rendered", "<c:out" not in body and "${sessionScope.csrfToken}" not in body)
        check("HttpOnly session cookie", any("httponly" in v.lower() for k,v in headers.items() if k.lower() == "set-cookie"))
        check("Session SameSite Lax", any("samesite=lax" in v.lower() for k,v in headers.items() if k.lower() == "set-cookie"))
        status, _, _ = request("/login", "POST", b"username=reader01&password=exampleonly")
        check("Missing CSRF rejected", status == 403)
        status, _, body = request("/login", "POST", ("csrfToken=" + token + "&username=reader01&password=exampleonly").encode())
        check("Unknown account uses uniform authentication rejection", status == 401 and "用户名或密码错误" in body)
        status, headers, _ = request("/login", "PUT")
        check("Method whitelist", status == 405 and "GET" in headers.get("Allow", ""))
        status, _, body = request("/register")
        check("Registration JSP compiles", status == 200 and "姓名" in body)
        status, headers, _ = request("/books")
        check("Protected page redirects to login", status == 302 and headers.get("Location", "").endswith("/library/login"))
        status, headers, body = request("/api/books")
        check("Unauthenticated API JSON 401", status == 401 and json.loads(body) == {"code":"UNAUTHENTICATED","message":"请先登录","data":None})
        check("JSON content type", "application/json" in headers.get("Content-Type", ""))
        status, _, body = request("/api/admin/stats")
        check("Admin API requires authentication", status == 401 and json.loads(body)["data"] is None)
        status, _, body = request("/api/undefined")
        check("Unknown API JSON 404", status == 404 and json.loads(body)["code"] == "NOT_FOUND")
        status, _, body = request("/static/css/base.css")
        check("Static assets", status == 200 and "body" in body)
        status, _, body = request("/WEB-INF/views/auth/login.jsp")
        check("WEB-INF cannot be requested directly", status in [302,404] and "<form" not in body)
        log = base / "runtime/logs/library.log"
        check("External rolling log", log.is_file() and "Authentication services started" in log.read_text(encoding="utf-8"))
        status, _, body = request("/login")
        token = re.search(r'name="csrfToken" value="([a-f0-9]{64})"', body)[1]
        def post_login(username, password, extra=None):
            fields = {"csrfToken": token, "username": username, "password": password}
            if extra: fields.update(extra)
            return request("/login", "POST", urllib.parse.urlencode(fields).encode())
        status, _, body = post_login("reader0001", "")
        check("Server rejects empty password with field feedback", status == 400 and "请输入密码" in body)
        status, _, body = post_login("reader0001", "x", {"role":"ADMIN"})
        check("Client cannot inject role", status == 400)
        status, _, body = request("/login", "POST", urllib.parse.urlencode([
            ("csrfToken",token),("username","reader0001"),("username","admin"),("password","x")]).encode())
        check("Duplicate parameters rejected", status == 400)
        status, _, body = post_login("<script>alert(1)</script>", "x")
        check("Username safely escaped on failure", status == 400 and "<script>alert(1)</script>" not in body and "&lt;script&gt;" in body)
        wrong_password = uuid.uuid4().hex
        status, _, body = post_login("reader0001", wrong_password)
        check("Password never echoed in HTML", status == 401 and wrong_password not in body and 'name="password"' in body)
        check("Failed login retains username", 'value="reader0001"' in body)
        if args.accounts:
            accounts = {}
            for line in args.accounts.read_text(encoding="utf-8").splitlines():
                cells = [item.strip().strip('`') for item in line.strip().strip('|').split('|')]
                if len(cells) == 3 and cells[0].isdigit(): accounts[cells[1]] = cells[2]
            for username in ["reader0010","reader0011","librarian02"]:
                status, _, body = post_login(username,accounts[username])
                check("Disabled/deleted account rejected: "+username,status == 401 and "用户名或密码错误" in body)
            for username in ["reader0012","reader0013","reader0009"]:
                status, _, body = request("/login")
                token = re.search(r'name="csrfToken" value="([a-f0-9]{64})"',body)[1]
                status, headers, _ = post_login(username,accounts[username])
                check("Pending/rejected/reader-disabled may login: "+username,status == 303 and headers.get("Location","").endswith("/reader/borrows"))
                status, _, body = request("/reader/borrows")
                check("Reader landing renders: "+username,status == 200 and username in body and "退出登录" in body)
            status, _, body = request("/login")
            token = re.search(r'name="csrfToken" value="([a-f0-9]{64})"',body)[1]
            anonymous_id = next(c.value for c in cookies if c.name=="JSESSIONID")
            old_token = token
            status, headers, _ = post_login("reader0001",accounts["reader0001"],{"redirect":"https://evil.invalid"})
            check("Reader success and redirect whitelist",status == 303 and headers.get("Location","").endswith("/reader/borrows"))
            check("Session ID rotated",next(c.value for c in cookies if c.name=="JSESSIONID") != anonymous_id)
            status, _, body = request("/reader/borrows")
            check("Authenticated reader home is usable",status == 200 and "我的借阅" in body)
            token = re.search(r'name="csrfToken" value="([a-f0-9]{64})"',body)[1]
            check("CSRF rotated after login",token != old_token)
            status, _, _ = request("/admin/stats")
            check("Reader cannot access admin page",status == 403)
            status, _, body = request("/api/admin/stats")
            check("Reader cannot access admin JSON",status == 403 and json.loads(body)["code"] == "FORBIDDEN")
            status, _, _ = request("/logout")
            check("GET logout forbidden",status == 405)
            status, _, _ = request("/logout","POST",urllib.parse.urlencode({"csrfToken":old_token}).encode())
            check("Old CSRF cannot logout current session",status == 403)
            status, headers, _ = request("/logout","POST",urllib.parse.urlencode({"csrfToken":token}).encode())
            check("Logout uses POST and 303",status == 303 and headers.get("Location","").endswith("/login"))
            status, _, _ = request("/reader/borrows")
            check("Logout invalidates authentication",status == 302)
            status, _, body = request("/login")
            token = re.search(r'name="csrfToken" value="([a-f0-9]{64})"',body)[1]
            status, headers, _ = post_login("admin",accounts["admin"])
            check("Admin lands on stats",status == 303 and headers.get("Location","").endswith("/admin/stats"))
            status, _, body = request("/admin/stats")
            check("Admin landing renders",status == 200 and "统计首页" in body and "退出登录" in body)
            status, _, _ = request("/reader/borrows")
            check("Admin cannot enter reader-only page",status == 403)
            # 不把演示凭据放进验证结果、stdout或日志。
            public_log = log.read_text(encoding="utf-8")
            check("Application log contains no demo passwords",all(secret not in public_log for secret in accounts.values()))
        report = {"passed":len(checks), "checks":checks, "tomcat":home.name,
                  "database_connected":True,"database_writes":False,"pid":process.pid,"port":port,
                  "url":f"http://127.0.0.1:{port}/library/login","runtime_directory":str(base)}
        (project / "build/smoke-result.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
        print(json.dumps(report, ensure_ascii=False, indent=2))
        keep = args.keep_running
    finally:
        if not keep:
            process.terminate()
            try:
                process.wait(timeout=8)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=5)
