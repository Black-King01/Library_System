"""Optional local Tomcat smoke test. Python standard library only; no DB access."""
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

parser = argparse.ArgumentParser()
parser.add_argument("--tomcat-home", type=Path, required=True)
parser.add_argument("--jdk-home", type=Path, required=True)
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
for name in ["web.xml", "catalina.properties", "logging.properties"]:
    shutil.copyfile(home / "conf" / name, base / "conf" / name)
with socket.socket() as sock:
    sock.bind(("127.0.0.1", 0))
    port = sock.getsockname()[1]
server = f'''<Server port="-1"><Service name="Catalina">
<Connector address="127.0.0.1" port="{port}" protocol="HTTP/1.1" connectionTimeout="10000"/>
<Engine name="Catalina" defaultHost="localhost"><Host name="localhost" appBase="webapps" autoDeploy="false" deployOnStartup="true" unpackWARs="false">
<Context path="/library" docBase="{html.escape(str(war), quote=True)}">
<CookieProcessor className="org.apache.tomcat.util.http.Rfc6265CookieProcessor" sameSiteCookies="lax"/>
</Context></Host></Engine></Service></Server>'''
(base / "conf/server.xml").write_text(server, encoding="utf-8")
config = base / "application.properties"
config.write_text("runtime.root=" + str(base / "runtime").replace("\\", "/") + "\n", encoding="utf-8")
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
        response = opener.open(req, timeout=3)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        return response.status, dict(response.headers), response.read().decode("utf-8", errors="replace")
checks = []
def check(name, condition):
    if not condition:
        raise AssertionError(name)
    checks.append(name)
with (base / "console.log").open("wb") as output:
    process = subprocess.Popen(command, stdout=output, stderr=subprocess.STDOUT, cwd=project)
    last_response = None
    try:
        deadline = time.monotonic() + 45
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
        status, _, _ = request("/login", "POST", ("csrfToken=" + token + "&username=reader01&password=exampleonly").encode())
        check("Authentication not faked", status == 501)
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
        check("External rolling log", log.is_file() and "Skeleton started" in log.read_text(encoding="utf-8"))
        check("Smoke config has no DB connection", "db." not in config.read_text(encoding="utf-8"))
        report = {"passed":len(checks), "checks":checks, "tomcat":home.name,
                  "database_connected":False, "runtime_directory":str(base)}
        (project / "build/smoke-result.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
        print(json.dumps(report, ensure_ascii=False, indent=2))
    finally:
        process.terminate()
        try:
            process.wait(timeout=8)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=5)
