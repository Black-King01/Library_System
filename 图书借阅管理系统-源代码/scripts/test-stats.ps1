param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [Parameter(Mandatory = $true)][string]$Config,
    [string]$JdkHome = ''
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$statsBuild = & (Join-Path $PSScriptRoot 'build.ps1') -TomcatHome $TomcatHome -JdkHome $JdkHome
$classes = Join-Path $statsBuild.RunDirectory 'stats-integration-classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$classPath = $statsBuild.ClassesPath + ';' + (Join-Path $projectRoot 'web/WEB-INF/lib/*')
& (Join-Path $statsBuild.JavaBin 'javac.exe') '-J-Dfile.encoding=UTF-8' '-J-Duser.language=en' '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $classes (Join-Path $projectRoot 'test/com/course/library/StatsIntegrationTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Statistics integration compilation failed.' }
# 仅显式新建本机统计测试库及空库，不写原library_db，不自动删库。
& (Join-Path $statsBuild.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' '-classpath' ($classes + ';' + $classPath) 'com.course.library.StatsIntegrationTest' $projectRoot (Resolve-Path -LiteralPath $Config).Path
if ($LASTEXITCODE -ne 0) { throw 'Statistics checks failed; inspect the isolated test databases.' }
