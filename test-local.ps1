$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
& (Join-Path $PSScriptRoot 'scripts\use-java21.ps1')
if (-not (Test-Path -LiteralPath 'backend\src\main\resources\application-local.properties')) {
    & (Join-Path $PSScriptRoot 'setup-local.ps1')
} else {
    & (Join-Path $PSScriptRoot 'start-database.ps1')
}
& (Join-Path $PSScriptRoot 'backend\mvnw.cmd') -f (Join-Path $PSScriptRoot 'pom.xml') --batch-mode --no-transfer-progress verify
exit $LASTEXITCODE
