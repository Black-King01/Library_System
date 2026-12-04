# 图书借阅管理系统

当前依据工作区“项目文档参考/图书借阅管理系统_系统设计说明文档.md”第3章建立工程；采用JDK 17、Tomcat 9、javax.servlet、JSP、JDBC，不使用Maven。

## 1. 当前完成范围

| 部分 | 状态 |
|---|---|
| 六类实体与四个枚举 | 已建立，与数据库六表61字段对应；LocalDate、LocalDateTime、BigDecimal、可空包装类型 |
| DTO | 登录摘要、分页参数与结果、响应、图书／借阅／统计视图及查询条件 |
| DAO、Service | 登录、注册、读者状态、图书/分类管理及统计已接入对应JDBC DAO/Service；Connection及事务由Service管理 |
| Servlet与路由 | 11个模块控制器，39项方法路径（新增读者状态POST）；另有未知API的JSON 404兜底，其他未实现业务明确501 |
| Filter | UTF-8、登录与角色限制；每次受保护访问重读账号有效性和角色，失效注销Session |
| 启动监听器 | 校验外置配置、运行目录与数据库规则id=1，注入认证Service；只读，不建表或初始化数据 |
| 公共工具 | BCryptPasswordUtil、字段与回跳校验、配置、JDBC、CSRF、分页及日期／金额／额度计算；ImageValidator仍为契约 |
| JSP与静态资源 | 登录/注册/审核/账号状态、图书/分类管理、目录、统计及本人资格使用真实数据；借阅/规则业务仍未实现 |
| 构建与验证 | 手动JAR校验、JDK17编译、WAR打包、JDK契约检查及JUnit依赖兼容测试；另有可选Python标准库HTTP探测 |

**登录和退出已实现**：GET /login取得匿名CSRF；POST /login执行真实BCrypt校验，成功更新Session ID与token，以303跳转ADMIN的/admin/stats或READER的/reader/borrows。字段错误400，凭据或停用/删除账号统一401，CSRF失败403，服务失败500。登录失败保留用户名、不回显密码；不接受客户端role/userId。Session空闲30分钟失效，Cookie使用HttpOnly和SameSite=Lax。浏览器标签共享JSESSIONID；另一标签登录不同角色会切换整个浏览器会话，旧标签不再保留旧角色。此时网页自动返回当前角色工作台并提示会话已切换，未授权JSON请求仍403。

待审核、审核拒绝或仅档案停用的读者仍可登录；账号本身停用/删除、读者档案缺失/删除不能登录。注册已经实现：账号与PENDING档案同一事务创建、成功303回登录、不自动登录。管理员可审核读者、分页筛选所有读者账号、独立控制账号/档案启停，并逻辑删除/恢复或切换全部审核状态。借还续、规则等仍待实现；统计只读查询已经接入，不输出虚构业务数据。

| 功能入口 | 路径 | 说明 |
|---|---|---|
| 注册读者 | GET/POST /register | 用户自行设置密码；同名409，失败回滚；不保存明文密码 |
| 待读者审核 | /admin/readers?approvalStatus=PENDING | 管理员登录后“审核读者申请”；可通过/拒绝，拒绝原因必填 |
| 读者账号管理 | /admin/users?deleted=all | 管理员登录后“读者账号管理”；含删除记录，可按姓名/用户名/读者号检索与分页 |
| 编辑读者状态 | /admin/users?mode=edit&id=账号ID | 分别展示账号启停、档案启停、删除和审核状态 |
| 保存完整状态 | POST /admin/user/status | id、enabled、readerEnabled、deleted、approvalStatus、approvalNote、csrfToken；不修改管理员/角色/密码 |

deleted=true强制两表停用并逻辑删除；deleted=false恢复两表，启停与审核状态以管理员显式提交为准。保留原账号、密码和借阅历史。审批与启停独立：APPROVED不会自动启用被停用的账号；仅启用账号也不会自动批准资格。管理列表仅包含READER，不提供管理员状态修改。多个管理员同时保存以最后提交字段为准，编辑前应刷新核对。

### 1.1 前端导航与接口完成状态

**运行页面不放置任何示例记录、模拟统计、虚构分类或默认规则数据**。已实现模块查询真实数据库；未实现模块数值为“—”，统一显示“该功能接口尚未实现”，不会用“0条”伪装查询成功。已实现查询确实无结果时才显示真实空列表。

| 身份 | 导航 | 数据状态 |
|---|---|---|
| 管理员 | 借阅管理、借阅规则 | 只渲染布局、筛选/表单及错误状态，尚未接入数据库；保存/查询不会发出业务请求 |
| 管理员 | 统计首页 | JSP展示真实统计，/api/admin/stats支持只读局部刷新，空库真实0，失败明确不可用 |
| 管理员 | 图书管理、分类管理、读者审核、读者账号管理 | 真实数据库列表、分页与表单提交；筛选按各自接口文档支持 |
| 读者 | 我的借阅 | 已有资格/档案状态显示真实值；借阅列表、数量、额度、逾期尚未接入，显示未实现提示 |
| 读者 | 图书检索 | /books展示真实上架图书，支持分类/关键词组合分页和详情；下架/删除对象不可见 |

图书管理使用/admin/books，分类管理使用/admin/categories，读者检索使用/books，原有#books/#categories/#catalog书签兼容跳转到真实路由。其余未实现导航仍使用首页URL片段，例如/admin/stats#rules。左侧标签标明完成范围；直接请求尚未实现的数据/写入接口仍返回HTTP501和“该功能接口尚未实现”；首页HTML可渲染不代表数据接口已完成。

新增文件为web/static/css/workspace.css、web/static/js/workspace.js与common/workspace-header.jspf、workspace-footer.jspf。业务数据尚未接入的模块没有内置数据集、网络请求、浏览器存储或成功模拟；未来接入时可以直接实现实际数据来源，无须清理示例数据。登录、注册和现有管理接口的Java逻辑、web.xml路由、请求字段及管理表单保持不变。

### 1.2 浏览器按页面层级后退

站内导航通过hierarchy-navigation.js维护当前页面的父级路径。浏览器后退遵循“账号状态编辑 → 账号列表 → 管理员统计首页 → 登录页”；其他管理模块/审核列表返回统计首页，读者图书检索返回我的借阅，再返回登录页。横向切换模块、列表筛选和分页替换同级位置，不按横向访问先后倒退。直接进入子页或刷新后也会建立父级路径。

仅接管普通站内链接及现有管理列表的GET检索跳转，不接管POST注册、登录、审核、保存和退出；校验失败保留错误与已填字段。返回登录页只改变页面，退出会话仍须点击“退出登录”。sessionStorage仅保存本站页面URL与导航层级，不保存业务数据、口令、token或登录态；外链、新标签页和浏览器站外历史不属于本系统层级导航范围。

已在本机Edge的桌面与手机视口验证28项层级导航检查、50项前端/真实接口回归；其他浏览器未实测。IDE中需重新构建Web exploded并重新部署/启动Tomcat才能使用新资源，未替换用户现有运行部署。

导航修复补充：已修复从读者审核/账号管理返回带hash栏目时“地址改变但内容不变”的问题。跨文档先加载无hash目标，再恢复栏目，新增42项导航回归通过；更新部署后建议Ctrl+F5强制刷新，确保载入最新JS。

同级菜单直接替换当前历史位置并进入目标，不再先回统计首页；目标加载期间保留来源页面。新增33项延迟响应/切换过程检查通过，原有层级后退行为保持。

### 1.3 图书管理与七步验收

已实现/admin/books的list/create/edit/detail、POST /admin/book/save、/admin/book/status、/admin/book/delete，以及/books和/api/books真实查询。HTTP路径、请求与JSON字段沿用接口文档，无新增路由。关键词匹配书名/作者/ISBN，和分类、状态以AND组合；分页5/10/20，默认1/10，越末页为空且total不变。排序created_at DESC,id DESC，翻页保留条件。

ISBN去空白/连字符并校验10/13位校验位；唯一冲突409提示“ISBN 已存在”。保存必填与库存0—10000由服务端校验、逐字段红字并回显，成功303回列表提示“保存成功”。可借库存不接收客户端输入：新增等于总量，修改锁行按已借数量重算；总量低于已借数409。下架不改库存，读者目录与API下一次查询立即不可见。

删除和上下架均有确认弹窗；未归还借阅阻止删除，有历史则下架并逻辑删除，无引用才物理删除。封面上传/读取仍未实现，页面明确提示；借还续仍保留未实现状态。分类CRUD和统计的后续实现见1.4、1.5节。

已完成图片七步的58项浏览器/HTTP检查、42项独立MySQL检查，以及42项导航和33项延迟响应回归。浏览器为已有Edge/Playwright，桌面1440×1000、1366×900和手机390×844；其他浏览器未实测。长会话历史满容量时按当前页面父级恢复，避免误回登录。详情与证据见docs/骨架验证记录.md。私有测试库与口令不进入WAR，原library_db未写入，用户现有Tomcat未替换。

### 1.4 分类管理

分类管理导航已接通真实接口：GET /admin/categories支持list/create/edit/detail，POST /admin/category/save新增/改名/启停，POST /admin/category/delete受控物理删除。分页默认1/10，页大小5/10/20，越末页空列表但保留total；沿用文档，不增加分类JSON或检索参数。

名称去两端空白、1—50个Unicode字符并由唯一索引兜底重名409；enabled必须明确true/false。保存失败逐字段红字、保留输入；成功303与一次性提示。停用/删除需确认：有上架图书不允许停用，有任何图书引用（包括下架、逻辑删除图书）不允许删除。允许无上架引用的分类停用，不批量下架/删除图书，不修改库存或借阅历史。

分类改名立即反映在图书查询中；停用后不再作为新增图书的有效选项，不能向该分类新增/上架图书。写事务按操作者→分类→图书顺序锁定，独立测试已验证两个管理员并发停用与上架不会产生“停用分类下有上架图书”。

本轮76个Java编译、15项契约/33项JUnit、46项独立MySQL、56项浏览器HTTP、42项导航和33项慢响应检查通过，详见docs/分类管理验收说明.md。未写原library_db、未新增依赖/路由/表结构，未修改用户现有运行部署。

### 1.5 统计首页

GET /admin/stats及/api/admin/stats已按既定文档接入，仅ADMIN、无筛选参数。展示当前BORROWING数量、BORROWING且应还日期早于今天的数量、全部累计借阅次数、热门图书前5名。累计和排行包含归档、下架及逻辑删除图书历史；按借阅次数降序、图书ID升序排序。无记录返回真实0及空排行。

JdbcStatsService复核管理员身份，所有聚合复用JdbcBookDao，在同一Connection的只读REPEATABLE READ事务中查询计数和排行；不加业务写锁、不改表数据。逾期日期由服务端按Asia/Shanghai捕获并绑定，不依赖MySQL默认时区；应还当天不逾期。

页面以JSP主渲染，即使关闭JavaScript也可查看首屏真实统计。“刷新统计”只GET JSON，不整页重载；刷新失败清除数字为“—”并明确提示不可用，实际空库才显示0。返回统计栏目保留本页最后一次真实查询的结果，手动刷新可取最新快照。401提示重新登录；历史书名安全转义。未实现的借阅/规则导航继续明确提示。

77个Java编译、15项契约/33项JUnit、24项独立MySQL统计、42项界面/HTTP、42项导航及33项慢响应检查通过。细目见docs/统计首页验收说明.md；无新依赖、路由、JSON字段或表结构，未写原library_db，未修改用户现有部署。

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
test/           基础契约、依赖、认证边界及Session安全测试
test-lib/       JUnit 4.13.2、hamcrest-core 1.3，仅测试使用
sql/            数据脚本现有位置与后续初始化说明
build/          自动构建、WAR、HTTP验证运行目录，已被Git忽略
```

数据库脚本保留在工作区“数据库脚本”目录；运行前须自行完成结构与数据初始化，确保borrow_rule.id=1存在。本轮认证测试读取现有本机教学库，没有执行初始化、修改业务数据或重建表。

## 3. 构建与基础检查

在本源码目录的PowerShell中运行（以下Tomcat/JDK路径已在当前机器只读核验）：

```powershell
.\scripts\build.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124'
.\scripts\test.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124'
```

构建使用javac旁的JDK jar.exe，不能使用PATH里可能指向MinGW的jar。产物为build/library.war；每次构建使用新的临时子目录，避免旧class残留，不递归删除工作区文件。

当前test.ps1执行15项JDK基础契约检查及33项JUnit测试（原21项、图书校验6项、分类校验6项）；这条命令不连接业务数据库，类加载回归只探测本机未监听端口。数据库集成测试必须显式传入本机私有配置，不默认连接演示库。

统计集成测试新建library_stats_test_*和对应_empty两个独立库，覆盖日期边界、归档/下架历史、排行和并发快照；保留测试库，不自动删除，原library_db只读核验。私有配置与随机测试口令位于Git忽略的build/stats-test-state.local.json，不得提交或分享。

```powershell
.\scripts\test-stats.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124' -Config '.\config\application.properties'
```

分类事务集成测试仅新建library_category_test_*独立库并保留，原library_db只读核验；随机测试口令/配置只保存在Git忽略的build/category-test-state.local.json，不能提交或分享：

```powershell
.\scripts\test-categories.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124' -Config '.\config\application.properties'
```

图书写事务集成测试显式执行以下命令，仅新建library_book_test_*专用库并保留，不自动删库。原library_db只读核验；随机测试口令/连接信息存入Git忽略的build/book-test-state.local.json，不能提交或分享。

```powershell
.\scripts\test-books.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124' -Config '.\config\application.properties'
```

注册与管理写事务集成测试使用专用本机数据库，显式执行：

```powershell
.\scripts\test-accounts.ps1 -TomcatHome 'C:\code_compiler\apache-tomcat-9.0.124' -Config '.\config\application.properties'
```

此命令要求配置指向本机library_db且账户有创建测试库/表/触发器权限；只读取原库行数用于核对，写入全部发生在新建library_account_test_随机串数据库，绝不在原库注册或改状态。测试34项注册、回滚、并发、权限、删除恢复及历史保留。测试数据库保留，不自动删库；人工清理需先核对库名。临时触发器只在本次新建测试库内用于制造插入失败，验证后移除。含口令的测试状态文件build/account-test-state.local.json及配置副本均被Git忽略，不得提交或分享。浏览器联调使用该独立库，不使用现有演示账号进行写入。

可选的真实Tomcat HTTP验证需要本机已有Python 3，仅使用标准库，不是应用运行依赖：

```powershell
python -X utf8 .\scripts\smoke-test.py `
  --tomcat-home 'C:\code_compiler\apache-tomcat-9.0.124' `
  --jdk-home 'C:\code_compiler\jdk-17.0.20.1' `
  --config '.\config\application.properties' `
  --accounts '.\config\System_User.local.md'
```

该脚本只允许本机library_db，启动127.0.0.1随机端口的独立Tomcat，使用build内独立WAR副本、CATALINA_BASE和私有配置副本，检查真实认证；只读数据库，不创建测试账号。--accounts用于从本机私有文件读取种子演示口令，不把口令打印或写入结果。若省略--accounts，只执行不依赖正确口令的检查。结束后停止自己创建的进程，不改现有Tomcat、系统配置或数据库。结果保存build/smoke-result.json。

--keep-running仅供临时浏览器QA，会保留独立测试进程；调用者必须在QA完成后核对结果中的pid与runtime_directory并停止自己启动的进程。普通验证不要加该选项。Windows首次启动可能需要约1分钟，脚本允许100秒启动时间。

## 4. 手动运行的配置要求

resources/application.properties.example是UTF-8模板。本地私有配置放config/application.properties；runtime.root必须填写可写的绝对路径，Properties路径推荐正斜杠。启动要求显式提供db.url、db.username、db.password并能读取borrow_rule.id=1，否则拒绝启动；不能使用源码默认密码。JDBC连接/读超时默认5秒/10秒。

正常启动Tomcat时需在其进程Java参数中设置library.config为私有配置文件绝对路径。未设置时监听器拒绝启动，不能静默写到用户目录。重新构建或更新IDE Artifact并重启自己的Tomcat后访问/library/login（应用上下文为/library时）。本轮只生成build/library.war并在独立测试实例验证，没有替换用户运行中的部署。

账号口令查阅本机被Git忽略的config/System_User.local.md（原文件名seed-demo-accounts.local.md，现已更名），不要提交或分享此文件。启用管理员可用admin或librarian01，读者可用reader0001；SQL只有BCrypt哈希，没有统一默认明文密码。本轮不安装依赖或重设账号密码。新注册账号的口令由用户自行设置，不追加到该演示口令文件。

IDE部署报listener失败时，查看其CATALINA_BASE/logs/localhost.日期.log。2026-12-04曾出现数据库SQLState=08001：Tomcat先初始化DriverManager，Web应用内的Connector/J没有参与最初的SPI扫描。JdbcUtil现显式用应用类加载器初始化com.mysql.cj.jdbc.Driver，不依赖容器扫描顺序；无需把JAR复制到Tomcat/lib。更新代码后须在IDE重新构建Web exploded工件并重新启动/部署，命令行生成的build/library.war不会自动替换IDE的out/artifacts目录。

运行目录结构为config、data/covers、logs、temp、backups，均不放入WAR。日志按天及大小滚动，7天、单文件10MB、总量100MB。

## 5. 依赖现状

总方案所需依赖现已补齐：9个运行JAR、2个测试JAR。原六个包及Connector/J复用本机缓存，JSTL、jBCrypt、JUnit和Hamcrest从Maven Central按固定版本下载；不运行Maven，不升级原有包。文件、scope、来源、许可证和SHA-256见docs/dependencies.json及docs/依赖说明.md。

JSTL 1.2通过c:out安全渲染页面字段；BCryptPasswordUtil与Connector/J 8.0.30已用于真实登录和注册。Servlet/JSP/EL API由Tomcat提供，不打入WAR。ImageValidator仍待实现；不提供明文或弱哈希兜底。

## 6. 后续接入顺序

1. 既定JAR已补齐；后续更改版本须同步来源、许可证、scope及校验清单，不自动升级。
2. 注册和读者状态维护已由ReaderAccountService/ReaderAccountDao实现；后续管理员直接建档、姓名修改、额度维护及其他旧DAO接口继续分模块接入，不把已授权状态管理扩成密码/角色编辑。
3. 启动数据库检查与认证Service注入已完成；后续继续业务规则与权限复核，不自动建库或迁移。
4. 逐模块实现DAO／Service／Servlet，使用同一Connection完成借还事务与记录归属检查，不直接将客户端提交实体写库。
5. 接入图片真实校验与文件保存、业务JSON输出、JSTL业务页面；扩充现有JUnit测试并加入独立测试库集成测试。

图书/借阅/统计数据和其他CRUD仍属于后续实现。本轮注册/审核/状态测试不代表借还业务通过验收。更新IDE Web exploded工件并重启后才能看到新增入口；没有替换用户现有部署，没有执行Git提交或推送。
