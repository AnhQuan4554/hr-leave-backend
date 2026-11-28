$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$npmVersion = '11.19.1'
$toolsDir = Join-Path $PSScriptRoot ".runtime\npm\$npmVersion"
$npmCli = Join-Path $toolsDir 'package\bin\npm-cli.js'
$nodeExe = (Get-Command node -ErrorAction Stop).Source
$nodeVersion = [version]((& $nodeExe --version).TrimStart('v'))
if (-not (($nodeVersion.Major -eq 20 -and $nodeVersion.Minor -ge 19) -or
    ($nodeVersion.Major -eq 22 -and $nodeVersion.Minor -ge 12) -or $nodeVersion.Major -eq 24)) {
    throw 'Angular 21 requires Node.js 20.19+, 22.12+ or 24.x. Node.js 24 LTS is recommended.'
}
if (-not (Test-Path -LiteralPath $npmCli)) {
    New-Item -ItemType Directory -Path $toolsDir -Force | Out-Null
    $metadata = Invoke-RestMethod -Uri "https://registry.npmjs.org/npm/$npmVersion" -TimeoutSec 60
    $archivePath = Join-Path $toolsDir 'npm.tgz'
    Invoke-WebRequest -Uri "https://registry.npmjs.org/npm/-/npm-$npmVersion.tgz" -OutFile $archivePath -UseBasicParsing -TimeoutSec 300
    $hasher = [System.Security.Cryptography.SHA512]::Create()
    try { $integrity = 'sha512-' + [Convert]::ToBase64String($hasher.ComputeHash([IO.File]::ReadAllBytes($archivePath))) }
    finally { $hasher.Dispose() }
    if ($integrity -ne $metadata.dist.integrity) { throw 'npm archive integrity verification failed.' }
    & tar.exe -xf $archivePath -C $toolsDir
    if ($LASTEXITCODE -ne 0) { throw 'npm extraction failed.' }
}
Push-Location -LiteralPath (Join-Path $PSScriptRoot 'frontend')
try {
    $installCommand = 'install'
    if (Test-Path -LiteralPath 'package-lock.json') { $installCommand = 'ci' }
    $npmCache = Join-Path $PSScriptRoot '.runtime\npm-cache'
    & $nodeExe $npmCli $installCommand --no-audit --no-fund --registry=https://registry.npmjs.org "--cache=$npmCache"
    if ($LASTEXITCODE -ne 0) { throw 'Angular dependency installation failed.' }
} finally { Pop-Location }
