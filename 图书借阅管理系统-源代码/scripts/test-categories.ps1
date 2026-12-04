param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [Parameter(Mandatory = $true)][string]$Config,
    [string]$JdkHome = ''
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$categoryBuild = & (Join-Path $PSScriptRoot 'build.ps1') -TomcatHome $TomcatHome -JdkHome $JdkHome
$classes = Join-Path $categoryBuild.RunDirectory 'category-integration-classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$classPath = $categoryBuild.ClassesPath + ';' + (Join-Path $projectRoot 'web/WEB-INF/lib/*')
& (Join-Path $categoryBuild.JavaBin 'javac.exe') '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $classes (Join-Path $projectRoot 'test/com/course/library/CategoryIntegrationTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Category integration compilation failed.' }
& (Join-Path $categoryBuild.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' '-classpath' ($classes + ';' + $classPath) 'com.course.library.CategoryIntegrationTest' $projectRoot (Resolve-Path -LiteralPath $Config).Path
if ($LASTEXITCODE -ne 0) { throw 'Category checks failed; inspect the isolated test database.' }
