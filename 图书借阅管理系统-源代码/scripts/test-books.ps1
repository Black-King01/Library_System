param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [Parameter(Mandatory = $true)][string]$Config,
    [string]$JdkHome = ''
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$bookBuild = & (Join-Path $PSScriptRoot 'build.ps1') -TomcatHome $TomcatHome -JdkHome $JdkHome
$classes = Join-Path $bookBuild.RunDirectory 'book-integration-classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$classPath = $bookBuild.ClassesPath + ';' + (Join-Path $projectRoot 'web/WEB-INF/lib/*')
& (Join-Path $bookBuild.JavaBin 'javac.exe') '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $classes (Join-Path $projectRoot 'test/com/course/library/BookIntegrationTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Book integration test compilation failed.' }
# 显式执行仅新建本机library_book_test_*库；原库只读，测试库保留，不自动删库。
& (Join-Path $bookBuild.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' '-classpath' ($classes + ';' + $classPath) 'com.course.library.BookIntegrationTest' $projectRoot (Resolve-Path -LiteralPath $Config).Path
if ($LASTEXITCODE -ne 0) { throw 'Book integration checks failed; inspect the isolated test database.' }
