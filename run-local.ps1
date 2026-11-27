$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

$javaCandidates = @($env:JAVA_HOME)
$jdkRoots = @((Join-Path $env:USERPROFILE '.jdks'), (Join-Path $env:ProgramFiles 'Java'), (Join-Path $env:ProgramFiles 'Microsoft'), (Join-Path $env:ProgramFiles 'Eclipse Adoptium'))
foreach ($jdkRoot in $jdkRoots) {
    if (Test-Path -LiteralPath $jdkRoot) {
        $javaCandidates += Get-ChildItem -LiteralPath $jdkRoot -Directory | Select-Object -ExpandProperty FullName
    }
}
$javaHome = $javaCandidates | Where-Object {
    $_ -and (Test-Path -LiteralPath (Join-Path $_ 'bin\javac.exe')) -and
    (Test-Path -LiteralPath (Join-Path $_ 'release')) -and
    (Select-String -LiteralPath (Join-Path $_ 'release') -Pattern '^JAVA_VERSION="21[."]' -Quiet)
} | Select-Object -First 1
if (-not $javaHome) { throw 'JDK 21 is required. Install it and set JAVA_HOME before running this script.' }
$env:JAVA_HOME = $javaHome
$env:PATH = "$javaHome\bin;$env:PATH"
$env:MAVEN_USER_HOME = Join-Path $PSScriptRoot '.runtime\maven'

if (-not (Test-Path -LiteralPath 'src\main\resources\application-local.properties')) {
    & (Join-Path $PSScriptRoot 'setup-local.ps1')
} else {
    & (Join-Path $PSScriptRoot 'start-database.ps1')
}
& (Join-Path $PSScriptRoot 'mvnw.cmd') --no-transfer-progress spring-boot:run
exit $LASTEXITCODE
