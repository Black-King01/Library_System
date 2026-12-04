param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [Parameter(Mandatory = $true)][string]$Config,
    [string]$JdkHome = ''
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$accountBuild = & (Join-Path $PSScriptRoot 'build.ps1') -TomcatHome $TomcatHome -JdkHome $JdkHome
$classes = Join-Path $accountBuild.RunDirectory 'account-integration-classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$classPath = $accountBuild.ClassesPath + ';' + (Join-Path $projectRoot 'web/WEB-INF/lib/*')
& (Join-Path $accountBuild.JavaBin 'javac.exe') '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $classes (Join-Path $projectRoot 'test/com/course/library/AccountIntegrationTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Account integration test compilation failed.' }
# 显式运行才新建本机library_account_test_*专用库；不写入原library_db，不自动删库。
& (Join-Path $accountBuild.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' '-classpath' ($classes + ';' + $classPath) 'com.course.library.AccountIntegrationTest' $projectRoot (Resolve-Path -LiteralPath $Config).Path
if ($LASTEXITCODE -ne 0) { throw 'Account integration tests failed; inspect the isolated test database before retrying.' }
