param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [string]$JdkHome = '',
    [switch]$IncludeIntegration
)
$ErrorActionPreference = 'Stop'
if ($IncludeIntegration) { throw 'This script runs offline tests only. Use smoke-test.py with an explicit local private config for read-only authentication integration tests.' }
$build = & (Join-Path $PSScriptRoot 'build.ps1') -TomcatHome $TomcatHome -JdkHome $JdkHome
$projectRoot = Split-Path -Parent $PSScriptRoot
$manifest = Get-Content -LiteralPath (Join-Path $projectRoot 'docs/dependencies.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$testDependencies = @($manifest | Where-Object { $_.scope -eq 'test' })
$testLibDir = Join-Path $projectRoot 'test-lib'
foreach ($dependency in $testDependencies) {
    $jarFile = Join-Path $testLibDir $dependency.file
    if (-not (Test-Path -LiteralPath $jarFile -PathType Leaf)) { throw "Missing test dependency: $($dependency.file)" }
    if ((Get-FileHash -LiteralPath $jarFile -Algorithm SHA256).Hash -ne $dependency.sha256) { throw "Test dependency checksum mismatch: $($dependency.file)" }
}
if ($testDependencies.Count -ne 2 -or @(Get-ChildItem -LiteralPath $testLibDir -Filter '*.jar' -File).Count -ne $testDependencies.Count) {
    throw 'Expected the locked JUnit 4.13.2 and Hamcrest Core 1.3 test dependencies.'
}
$testClasses = Join-Path $build.RunDirectory 'test-classes'
New-Item -ItemType Directory -Path $testClasses -Force | Out-Null
$testSources = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'test') -Recurse -Filter '*.java' -File)
$sourceList = Join-Path $build.RunDirectory 'test-sources.txt'
$sourceLines = @($testSources | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' })
[IO.File]::WriteAllLines($sourceList, $sourceLines, [Text.UTF8Encoding]::new($false))
$runtimeLibs = Join-Path $projectRoot 'web/WEB-INF/lib/*'
$classPath = $build.ClassesPath + ';' + $build.ServletApi + ';' + $runtimeLibs + ';' + (Join-Path $testLibDir '*')
& (Join-Path $build.JavaBin 'javac.exe') '-J-Dfile.encoding=UTF-8' '-J-Duser.language=en' '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $testClasses ('@' + $sourceList)
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
& (Join-Path $build.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' '-classpath' ($testClasses + ';' + $classPath) 'com.course.library.CoreContractTest' $build.RunDirectory
if ($LASTEXITCODE -ne 0) { throw 'Skeleton contract tests failed.' }
& (Join-Path $build.JavaBin 'java.exe') '-Dfile.encoding=UTF-8' ("-Dlibrary.log.dir=" + (Join-Path $build.RunDirectory 'test-logs')) '-classpath' ($testClasses + ';' + $classPath) 'org.junit.runner.JUnitCore' 'com.course.library.DependencySmokeTest' 'com.course.library.AuthenticationTest' 'com.course.library.SessionSecurityTest' 'com.course.library.JdbcClassLoaderTest' 'com.course.library.RegistrationValidationTest' 'com.course.library.BookValidationTest' 'com.course.library.CategoryValidationTest'
if ($LASTEXITCODE -ne 0) { throw 'JUnit dependency, authentication or session-security tests failed.' }
