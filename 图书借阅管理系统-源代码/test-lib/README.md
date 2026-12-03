# 测试依赖

已引入JUnit 4.13.2和hamcrest-core 1.3，固定版本来自Maven Central，校验信息见../docs/dependencies.json中scope=test的条目。

scripts/test.ps1校验两个测试JAR的SHA-256，先执行CoreContractTest的15项JDK契约检查，再调用org.junit.runner.JUnitCore执行DependencySmokeTest的5项兼容测试。测试classpath包含test-lib，WAR不包含测试JAR或测试类。

数据库集成测试仍未实现，-IncludeIntegration直接失败，不会默认连接演示库。JUnit依赖测试通过不等于注册登录、借还事务或MySQL连接已经通过验收。
