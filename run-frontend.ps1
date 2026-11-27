param([switch]$Build)
$ErrorActionPreference = 'Stop'
$frontendDir = Join-Path $PSScriptRoot 'frontend'
$angularCli = Join-Path $frontendDir 'node_modules\@angular\cli\bin\ng.js'
if (-not (Test-Path -LiteralPath $angularCli)) { & (Join-Path $PSScriptRoot 'setup-frontend.ps1') }
Set-Location -LiteralPath $frontendDir
if ($Build) { & node $angularCli build } else { & node $angularCli serve --host 127.0.0.1 }
exit $LASTEXITCODE
