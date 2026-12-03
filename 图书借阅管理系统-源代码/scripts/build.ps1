param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [string]$JdkHome = ''
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $JdkHome) { $JdkHome = Split-Path -Parent (Split-Path -Parent (Get-Command javac -ErrorAction Stop).Source) }
$javaBin = Join-Path $JdkHome 'bin'
$javacPath = Join-Path $javaBin 'javac.exe'
$jarPath = Join-Path $javaBin 'jar.exe'
$servletApi = Join-Path $TomcatHome 'lib/servlet-api.jar'
foreach ($toolPath in @($javacPath, $jarPath, $servletApi)) {
    if (-not (Test-Path -LiteralPath $toolPath -PathType Leaf)) { throw "Required tool missing: $toolPath" }
}
$servletEntries = & $jarPath tf $servletApi
if ($LASTEXITCODE -ne 0 -or $servletEntries -notcontains 'javax/servlet/http/HttpServlet.class') {
    throw 'Tomcat 9 javax.servlet API is required; Jakarta API cannot be used.'
}
$manifest = Get-Content -LiteralPath (Join-Path $projectRoot 'docs/dependencies.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$runtimeDependencies = @($manifest | Where-Object { $_.scope -eq 'runtime' })
if ($runtimeDependencies.Count -eq 0 -or @($manifest | Where-Object { $_.scope -notin @('runtime', 'test') }).Count -gt 0) {
    throw 'Dependency manifest must use explicit runtime/test scopes.'
}
$libDir = Join-Path $projectRoot 'web/WEB-INF/lib'
foreach ($dependency in $runtimeDependencies) {
    $jarFile = Join-Path $libDir $dependency.file
    if (-not (Test-Path -LiteralPath $jarFile -PathType Leaf)) { throw "Missing dependency: $($dependency.file)" }
    if ((Get-FileHash -LiteralPath $jarFile -Algorithm SHA256).Hash -ne $dependency.sha256) { throw "Dependency checksum mismatch: $($dependency.file)" }
}
$actualJars = @(Get-ChildItem -LiteralPath $libDir -Filter '*.jar' -File)
if ($actualJars.Count -ne $runtimeDependencies.Count) { throw 'Runtime JAR set differs from dependencies.json; review additions before building.' }
$runDir = Join-Path $projectRoot ('build/run-' + [guid]::NewGuid().ToString('N'))
$stageDir = Join-Path $runDir 'war'
$classesDir = Join-Path $stageDir 'WEB-INF/classes'
New-Item -ItemType Directory -Path $classesDir -Force | Out-Null
Get-ChildItem -LiteralPath (Join-Path $projectRoot 'web') -Force | Copy-Item -Destination $stageDir -Recurse -Force
Copy-Item -LiteralPath (Join-Path $projectRoot 'resources/logback.xml') -Destination $classesDir
$sourceList = Join-Path $runDir 'sources.txt'
$sources = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src') -Recurse -Filter '*.java' -File)
$sourceLines = @($sources | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' })
[IO.File]::WriteAllLines($sourceList, $sourceLines, [Text.UTF8Encoding]::new($false))
$classPath = $servletApi + ';' + (Join-Path $libDir '*')
& $javacPath '-J-Dfile.encoding=UTF-8' '-J-Duser.language=en' '-encoding' 'UTF-8' '--release' '17' '-classpath' $classPath '-d' $classesDir ('@' + $sourceList)
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
$warPath = Join-Path $projectRoot 'build/library.war'
& $jarPath '--create' '--file' $warPath '-C' $stageDir '.'
if ($LASTEXITCODE -ne 0) { throw 'WAR packaging failed.' }
Write-Host ("Compiled {0} Java files. WAR: {1}" -f $sources.Count, $warPath)
[pscustomobject]@{ WarPath = $warPath; ClassesPath = $classesDir; JavaBin = $javaBin; ServletApi = $servletApi; RunDirectory = $runDir }
