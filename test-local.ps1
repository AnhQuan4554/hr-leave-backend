$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
& (Join-Path $PSScriptRoot 'scripts\use-java21.ps1')
if (-not (Test-Path -LiteralPath 'src\main\resources\application-local.properties')) {
    & (Join-Path $PSScriptRoot 'setup-local.ps1')
} else {
    & (Join-Path $PSScriptRoot 'start-database.ps1')
}
& (Join-Path $PSScriptRoot 'mvnw.cmd') --batch-mode --no-transfer-progress verify
exit $LASTEXITCODE
