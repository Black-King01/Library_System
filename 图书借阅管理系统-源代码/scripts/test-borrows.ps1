param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [Parameter(Mandatory = $true)][string]$Config,
    [string]$JdkHome = ''
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$borrowBuild = & (Join-Path $PSScriptRoot 'build.ps1') -TomcatHome $TomcatHome -JdkHome $JdkHome
$classes = Join-Path $borrowBuild.RunDirectory 'borrow-integration-classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$classPath = $borrowBuild.ClassesPath + ';' + (Join-Path $projectRoot 'web/WEB-INF/lib/*')
& (Join-Path $borrowBuild.JavaBin 'javac.exe') '-J-Dfile.encoding=UTF-8' '-J-Duser.language=en' '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $classes (Join-Path $projectRoot 'test/com/course/library/BorrowIntegrationTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Borrow integration test compilation failed.' }
# 仅显式新建library_borrow_test_*隔离库；原library_db只读核对，测试库保留，不自动删除。
& (Join-Path $borrowBuild.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' ("-Dlibrary.log.dir=" + (Join-Path $borrowBuild.RunDirectory 'borrow-test-logs')) '-classpath' ($classes + ';' + $classPath) 'com.course.library.BorrowIntegrationTest' $projectRoot (Resolve-Path -LiteralPath $Config).Path
if ($LASTEXITCODE -ne 0) { throw 'Borrow integration checks failed; inspect the isolated test database.' }
