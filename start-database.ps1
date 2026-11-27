$ErrorActionPreference = 'Stop'
$runtimeDir = Join-Path $PSScriptRoot '.runtime'
$serverExe = Join-Path $runtimeDir 'mariadb-11.4.14-winx64\bin\mariadbd.exe'
$clientExe = Join-Path $runtimeDir 'mariadb-11.4.14-winx64\bin\mariadb.exe'
$serverConfig = Join-Path $runtimeDir 'my.ini'
$rootConfig = Join-Path $runtimeDir 'client-root.ini'

if (-not (Test-Path -LiteralPath $serverConfig)) {
    throw 'Local database is not configured. Run .\setup-local.ps1 first.'
}

function Test-DatabasePort {
    $connection = New-Object System.Net.Sockets.TcpClient
    try {
        return $connection.ConnectAsync('127.0.0.1', 3307).Wait(500)
    } catch {
        return $false
    } finally {
        $connection.Dispose()
    }
}

if (-not (Test-DatabasePort)) {
    $serverProcess = Start-Process -FilePath $serverExe `
        -ArgumentList "--defaults-file=`"$serverConfig`"" `
        -WorkingDirectory $runtimeDir -WindowStyle Hidden -PassThru
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        if ($serverProcess.HasExited) {
            throw 'MariaDB could not start. See .runtime\mariadb-error.log.'
        }
        if (Test-DatabasePort) { break }
        Start-Sleep -Milliseconds 500
    }
}

& $clientExe "--defaults-file=$rootConfig" --connect-timeout=3 --batch --skip-column-names '--execute=SELECT 1' | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw 'Could not connect to the project MariaDB instance on 127.0.0.1:3307.'
}
Write-Host 'MariaDB is ready on 127.0.0.1:3307.'
