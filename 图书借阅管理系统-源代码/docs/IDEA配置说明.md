# IDEA工程配置说明

## 1. SDK与目录

项目SDK使用当前IDEA已经注册的17，语言级别及目标字节码均为17。不修改IDEA全局SDK定义或系统环境变量。

| 目录 | 配置 |
|---|---|
| src | Java源码 |
| test | 测试源码 |
| resources | Java资源 |
| web | Web Facet资源根目录，部署路径/ |
| web/WEB-INF/web.xml | Web部署描述符 |
| build、out | 排除目录，不作为独立模块或依赖来源 |

## 2. 模块依赖

| 库 | IDEA作用域 | 来源 |
|---|---|---|
| Project runtime JARs | Compile | 本模块web/WEB-INF/lib，自动识别该目录JAR |
| JUnit and Hamcrest | Test | 本模块test-lib |
| Tomcat 9 API (provided) | Provided | 本机Tomcat 9的servlet-api.jar、jsp-api.jar、el-api.jar |

Tomcat API由容器提供，不能为解决编辑器报红而放进WEB-INF/lib，也不能将javax.servlet改成jakarta.servlet。当前机器的Tomcat路径为C:/code_compiler/apache-tomcat-9.0.124；换机器后应在模块依赖中调整Provided路径，或绑定当地Tomcat的同等API库。

此前IDEA的lib、lib2、lib3依赖指向多次构建生成的build/run-*/war/WEB-INF/lib，lib4也只包含旧六个JAR。当前模块已解除这些依赖引用，改用稳定的运行和测试目录；旧项目库定义保留，但不再作为该模块依赖。

## 3. 配置重新加载

如IDEA提示项目文件发生外部变更，选择重新加载；没有自动生效时关闭并重新打开此源码工程，再执行“构建 → 重新构建项目”。不必先清缓存。

如果IDEA在保存旧窗口时覆盖了外部修改，可按本说明在“项目结构 → 模块 → 依赖”中重新配置三组库，并把项目SDK、语言级别、Java编译器目标字节码统一设为17。

## 4. Tomcat启动配置

在“运行／调试配置 → Tomcat → 服务器”中选择Tomcat 9.0.124、JDK17，并在虚拟机选项中填写以下参数。不是填写到程序参数或环境变量中。

```text
-Dfile.encoding=UTF-8 -Dlibrary.config="C:/code/00_Agent_共同工作区/项目开发/主开发/JavaEE项目/图书借阅管理系统-源代码/config/application.properties"
```

该配置文件是本机私有配置，已由Git忽略。`runtime.root` 指向本源码工程目录下的 `runtime/`，用于保存日志、上传封面、临时文件和备份；该目录已由Git忽略，不作为源码提交。本机配置如下：

```properties
runtime.root=C:/code/00_Agent_共同工作区/项目开发/主开发/JavaEE项目/图书借阅管理系统-源代码/runtime
```

数据库连接信息按本机实际配置填写，不写入共享文档。应用启动前必须完成数据库初始化；启动监听器只读检查连接及唯一规则，不自动初始化或迁移。修改 `runtime.root` 后停止并重新运行Tomcat，新进程才会使用新目录。

缺少library.config、文件不存在或runtime.root无效时，AppStartupListener会拒绝应用启动。Tomcat进程启动成功不等于应用部署成功；TldScanner提示不含TLD的JAR是信息日志，不是本次失败原因。

点击应用后停止并重新运行Tomcat，使JVM参数生效。部署页应用程序上下文和浏览器URL需一致；使用/library时URL为http://localhost:8080/library/login。换机器时修改配置文件路径和runtime.root，不复制真实数据库口令进公共文档。
