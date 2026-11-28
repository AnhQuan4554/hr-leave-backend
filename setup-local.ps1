$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$runtimeDir = Join-Path $PSScriptRoot '.runtime'
$version = '11.4.14'
$packageName = "mariadb-$version-winx64.zip"
# Published in https://archive.mariadb.org/mariadb-11.4.14/winx64-packages/sha256sums.txt
$expectedHash = '9d9b410eb7b65f6616f29d933d76ee90cf7af4ba179a2d437e0f09f5bf6650df'
$downloadDir = Join-Path $runtimeDir 'downloads'
$packagePath = Join-Path $downloadDir $packageName
$databaseHome = Join-Path $runtimeDir "mariadb-$version-winx64"
$dataDir = Join-Path $runtimeDir 'mariadb-data'
$rootConfig = Join-Path $runtimeDir 'client-root.ini'
$appConfig = Join-Path $runtimeDir 'client-app.ini'
New-Item -ItemType Directory -Path $downloadDir -Force | Out-Null

if (-not (Test-Path -LiteralPath (Join-Path $databaseHome 'bin\mariadbd.exe'))) {
    if (-not (Test-Path -LiteralPath $packagePath)) {
        Write-Host "Downloading MariaDB $version from the official archive..."
        Invoke-WebRequest -Uri "https://archive.mariadb.org/mariadb-$version/winx64-packages/$packageName" `
            -OutFile $packagePath -UseBasicParsing -TimeoutSec 600
    }
    if ((Get-FileHash -LiteralPath $packagePath -Algorithm SHA256).Hash -ne $expectedHash) {
        throw 'MariaDB archive checksum mismatch. Download a fresh copy before continuing.'
    }
    Write-Host 'Extracting verified MariaDB package...'
    Expand-Archive -LiteralPath $packagePath -DestinationPath $runtimeDir -Force
}

function New-LocalPassword {
    $bytes = New-Object byte[] 24
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes) } finally { $generator.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
}

if (-not (Test-Path -LiteralPath $rootConfig)) {
    if (Test-Path -LiteralPath (Join-Path $dataDir 'mysql')) {
        throw 'Database data already exists but root credentials are missing. Restore .runtime\client-root.ini.'
    }
    $rootPassword = New-LocalPassword
    @"
[client]
host=127.0.0.1
port=3307
protocol=tcp
user=root
password=$rootPassword
"@ | Set-Content -LiteralPath $rootConfig -Encoding ASCII
} else {
    $rootPassword = ((Get-Content -LiteralPath $rootConfig | Where-Object { $_ -like 'password=*' }) -split '=', 2)[1]
}

if (-not (Test-Path -LiteralPath (Join-Path $dataDir 'mysql'))) {
    Write-Host 'Initializing the project database...'
    & (Join-Path $databaseHome 'bin\mariadb-install-db.exe') "--datadir=$dataDir" `
        "--password=$rootPassword" --port=3307 *> (Join-Path $runtimeDir 'database-install.log')
    if ($LASTEXITCODE -ne 0) { throw 'Database initialization failed. See .runtime\database-install.log.' }
}

@"
[mysqld]
basedir=$($databaseHome.Replace('\', '/'))
datadir=$($dataDir.Replace('\', '/'))
port=3307
bind-address=127.0.0.1
character-set-server=utf8mb4
collation-server=utf8mb4_unicode_ci
innodb-buffer-pool-size=128M
log-error=$($runtimeDir.Replace('\', '/'))/mariadb-error.log
pid-file=$($runtimeDir.Replace('\', '/'))/mariadb.pid
"@ | Set-Content -LiteralPath (Join-Path $runtimeDir 'my.ini') -Encoding ASCII

& (Join-Path $PSScriptRoot 'start-database.ps1')
if (-not (Test-Path -LiteralPath $appConfig)) {
    $appPassword = New-LocalPassword
    @"
[client]
host=127.0.0.1
port=3307
protocol=tcp
user=hr_leave_app
password=$appPassword
database=hr_leave
"@ | Set-Content -LiteralPath $appConfig -Encoding ASCII
} else {
    $appPassword = ((Get-Content -LiteralPath $appConfig | Where-Object { $_ -like 'password=*' }) -split '=', 2)[1]
}

$sql = @"
CREATE DATABASE IF NOT EXISTS hr_leave CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hr_leave_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'hr_leave_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
ALTER USER 'hr_leave_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
GRANT ALL PRIVILEGES ON hr_leave.* TO 'hr_leave_app'@'127.0.0.1';
GRANT ALL PRIVILEGES ON hr_leave_test.* TO 'hr_leave_app'@'127.0.0.1';
"@
$sql | & (Join-Path $databaseHome 'bin\mariadb.exe') "--defaults-file=$rootConfig"
if ($LASTEXITCODE -ne 0) { throw 'Could not create the application database and user.' }

$localProperties = Join-Path $PSScriptRoot 'backend\src\main\resources\application-local.properties'
$jwtSecret = $null
if (Test-Path -LiteralPath $localProperties) {
    $jwtLine = Get-Content -LiteralPath $localProperties | Where-Object { $_ -like 'app.jwt.secret=*' }
    if ($jwtLine) { $jwtSecret = ($jwtLine -split '=', 2)[1] }
}
if (-not $jwtSecret) { $jwtSecret = New-LocalPassword }
@"
spring.datasource.url=jdbc:mariadb://127.0.0.1:3307/hr_leave
spring.datasource.username=hr_leave_app
spring.datasource.password=$appPassword
spring.jpa.open-in-view=false
app.jwt.secret=$jwtSecret
"@ | Set-Content -LiteralPath $localProperties -Encoding ASCII
Write-Host 'Local setup complete. Start the backend with run-local.cmd or Run in IntelliJ (JDK 21).'
