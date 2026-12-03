# 图书借阅管理系统工程骨架

当前依据工作区“项目文档参考/图书借阅管理系统_系统设计说明文档.md”第3章建立工程；采用JDK 17、Tomcat 9、javax.servlet、JSP、JDBC，不使用Maven。

## 1. 当前完成范围

| 部分 | 状态 |
|---|---|
| 六类实体与四个枚举 | 已建立，与数据库六表61字段对应；LocalDate、LocalDateTime、BigDecimal、可空包装类型 |
| DTO | 登录摘要、分页参数与结果、响应、图书／借阅／统计视图及查询条件 |
| DAO、Service | 明确Java接口；Connection由Service管理；未实现SQL、事务或业务成功路径 |
| Servlet与路由 | 设计中的11个模块控制器，38项方法路径；另有未知API的JSON 404兜底 |
| Filter | UTF-8、登录入口、角色限制；必须有真实UserService才能接受登录摘要 |
| 启动监听器 | 校验外置配置与运行目录，初始化日志；当前不连接数据库或检查默认规则行 |
| 公共工具 | 配置、JDBC连接入口、CSRF、分页及日期／金额／额度计算；PasswordUtil与ImageValidator目前仅定义契约 |
| JSP与静态资源 | 14个页面／片段，登录注册入口可编译；模块页尚未绑定业务数据 |
| 构建与验证 | 手动JAR校验、JDK17编译、WAR打包、JDK契约检查及JUnit依赖兼容测试；另有可选Python标准库HTTP探测 |

登录、注册、CRUD、借还续、业务JSON查询均尚未接入Service实现。未登录受保护页面跳转登录，API返回401；合法token的认证提交返回HTTP 501，不产生账号或登录态。501只作为骨架未实现状态，不修改正式业务契约；后续接入完成后应使用接口文档的成功／错误状态。

## 2. 目录

```text
src/com/course/library/
  entity/       六表实体、Role、ApprovalStatus、BookStatus、BorrowState
  dto/          查询、分页、登录摘要与对外视图
  dao/          六个JDBC DAO接口
  service/      八个Service接口
  servlet/      模块控制器及未知API兜底
  filter/       编码、登录、角色Filter
  listener/     AppStartupListener
  util/         配置、JDBC、CSRF、规则、协议等工具
resources/      application.properties.example、logback.xml
web/WEB-INF/    web.xml、views、lib
web/static/     本地基础CSS
scripts/        build.ps1、test.ps1、smoke-test.py
config/         私有配置目标目录（仅.gitkeep提交）
test/           CoreContractTest.java、DependencySmokeTest.java
test-lib/       JUnit 4.13.2、hamcrest-core 1.3，仅测试使用
sql/            数据脚本现有位置与后续初始化说明
build/          自动构建、WAR、HTTP验证运行目录，已被Git忽略
```

数据库脚本保留在工作区“数据库脚本/数据库结构初始化.sql”，没有复制或执行。当前还需要后续数据初始化建立borrow_rule的id=1默认行；骨架不能作为已完成数据库初始化的证据。

## 3. 构建与基础检查

在本源码目录的PowerShell中运行（以下Tomcat/JDK路径已在当前机器只读核验）：

```powershell
.\scripts\build.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124'
.\scripts\test.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124'
```

构建使用javac旁的JDK jar.exe，不能使用PATH里可能指向MinGW的jar。产物为build/library.war；每次构建使用新的临时子目录，避免旧class残留，不递归删除工作区文件。

当前test.ps1先执行15项JDK基础契约检查，再调用JUnitCore运行5项真实依赖兼容测试，验证BCrypt、JDBC驱动识别、JSTL描述文件、Jackson/Hamcrest及日志。通过这些检查不等于完成全部业务单元测试。-IncludeIntegration仍明确报尚未实现，绝不默认连接演示库。

可选的真实Tomcat HTTP验证需要本机已有Python 3，仅使用标准库，不是应用运行依赖：

```powershell
python -X utf8 .\scripts\smoke-test.py --tomcat-home 'C:\code_compiler\apache-tomcat-9.0.124' --jdk-home 'C:\code_compiler\jdk-17.0.20.1'
```

该脚本启动仅监听127.0.0.1随机端口的独立Tomcat进程，使用build下的CATALINA_BASE和配置，只验证骨架HTTP行为；结束后停止自己创建的进程。不修改Tomcat安装目录、系统环境变量、系统服务或数据库。结果保存build/smoke-result.json。

## 4. 手动运行的配置要求

resources/application.properties.example是UTF-8模板。本地私有配置放config/application.properties；runtime.root必须填写可写的绝对路径，Properties路径推荐正斜杠。当前骨架只读取运行根目录；后续JdbcUtil需要显式填写db.url、db.username、db.password，不能使用源码默认密码。

正常启动Tomcat时需在其进程Java参数中设置library.config为私有配置文件绝对路径。未设置时监听器拒绝启动，不能静默写到用户目录。部署library.war后访问/library/login。正式本地部署应单独执行，当前交付未修改现有Tomcat实例。

运行目录结构为config、data/covers、logs、temp、backups，均不放入WAR。日志按天及大小滚动，7天、单文件10MB、总量100MB。

## 5. 依赖现状

总方案所需依赖现已补齐：9个运行JAR、2个测试JAR。原六个包及Connector/J复用本机缓存，JSTL、jBCrypt、JUnit和Hamcrest从Maven Central按固定版本下载；不运行Maven，不升级原有包。文件、scope、来源、许可证和SHA-256见docs/dependencies.json及docs/依赖说明.md。

JSTL 1.2已在登录／注册页通过c:out渲染token；jBCrypt 0.4与Connector/J 8.0.30已能在测试中加载使用。Servlet/JSP/EL API由Tomcat提供，不打入WAR。PasswordUtil及ImageValidator目前仍为应用工具契约，依赖就绪不代表注册、密码工具或数据库业务已经实现；没有明文或弱哈希兜底。

## 6. 后续接入顺序

1. 既定JAR已补齐；后续更改版本须同步来源、许可证、scope及校验清单，不自动升级。
2. 实现UserDao、ReaderDao和AuthService/UserService，完成BCrypt与账号档案创建事务，接入ServletContext中的UserService；登录成功才建立SessionPrincipal并轮换Session ID与CSRF token。
3. 启动检查接入数据库配置、连接和borrow_rule的id=1读取；失败时不给出“业务可用”状态，仍不自动建库或迁移。
4. 逐模块实现DAO／Service／Servlet，使用同一Connection完成借还事务与记录归属检查，不直接将客户端提交实体写库。
5. 接入图片真实校验与文件保存、业务JSON输出、JSTL业务页面；扩充现有JUnit测试并加入独立测试库集成测试。

这些内容属于后续业务实现，不是本次已经完成的功能。本次没有执行Git提交或推送。
