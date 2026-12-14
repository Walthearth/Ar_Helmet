# Run in an elevated PowerShell for restarting the backend on port 8706.
[CmdletBinding(PositionalBinding = $false)]
param(
    [string]$MysqlClient = 'F:\MySQL\MySQL Server 8.0\bin\mysql.exe',
    [ValidatePattern('\A[A-Za-z0-9_]{1,64}\z')]
    [string]$Database = 'train_control_restored'
)

$ErrorActionPreference = 'Stop'
$jar = Join-Path $PSScriptRoot 'backend-local\train_operate-0.0.1-SNAPSHOT.jar'
$oldJar = Join-Path $PSScriptRoot 'train_operate-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) { throw "Local backend JAR is missing: $jar" }
if (-not (Test-Path -LiteralPath $MysqlClient -PathType Leaf)) {
    throw "mysql.exe was not found at '$MysqlClient'. Specify its path with the named -MysqlClient parameter."
}
$java = 'C:\jdk17\bin\java.exe'
if (-not (Test-Path -LiteralPath $java -PathType Leaf)) {
    $java = (Get-Command java.exe -CommandType Application -ErrorAction Stop |
        Select-Object -First 1).Source
}
if ($java -isnot [string] -or -not (Test-Path -LiteralPath $java -PathType Leaf)) {
    throw 'A single Java executable could not be resolved.'
}
$credential = Get-Credential -UserName 'train_app' -Message "Enter a local MySQL account for $Database"
if (-not $credential -or $credential.Password.Length -eq 0) {
    throw 'Local database credentials were not entered. The backend was not restarted.'
}

$names = @('MYSQL_PWD', 'SPRING_DATASOURCE_URL', 'SPRING_DATASOURCE_USERNAME', 'SPRING_DATASOURCE_PASSWORD')
$original = @{}
foreach ($name in $names) {
    $original[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}

try {
    $env:MYSQL_PWD = $credential.GetNetworkCredential().Password
    try {
        $dbArgs = @(
            '--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=3306', '--connect-timeout=4',
            "--user=$($credential.UserName)", "--database=$Database", '--batch', '--skip-column-names',
            '--execute=SELECT COUNT(*) FROM tb_user WHERE 1=0'
        )
        & $MysqlClient @dbArgs | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "The account cannot access the local $Database.tb_user table." }
    } finally {
        [Environment]::SetEnvironmentVariable('MYSQL_PWD', $original['MYSQL_PWD'], 'Process')
    }

    $env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:3306/${Database}?serverTimezone=GMT%2B8&characterEncoding=utf-8&zeroDateTimeBehavior=convertToNull"
    $env:SPRING_DATASOURCE_USERNAME = $credential.UserName
    $env:SPRING_DATASOURCE_PASSWORD = $credential.GetNetworkCredential().Password

    $logDir = (New-Item -ItemType Directory -Force (Join-Path $PSScriptRoot 'logs')).FullName
    $stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
    $stdout = Join-Path $logDir "train_operate.local.$stamp.out.log"
    $stderr = Join-Path $logDir "train_operate.local.$stamp.err.log"
    $launch = @{
        FilePath = $java
        ArgumentList = @('-jar', ('"' + $jar + '"'), '--spring.profiles.active=dev')
        WorkingDirectory = $PSScriptRoot
        WindowStyle = 'Hidden'
        RedirectStandardOutput = $stdout
        RedirectStandardError = $stderr
        PassThru = $true
    }

    $listeners = netstat -ano | Select-String '^\s*TCP\s+\S+:8706\s+\S+\s+LISTENING\s+(\d+)\s*$'
    $owners = @($listeners | ForEach-Object { [int]$_.Matches[0].Groups[1].Value } | Sort-Object -Unique)
    if ($owners.Count -gt 1) { throw 'Multiple processes are listening on port 8706.' }
    if ($owners.Count -eq 1) {
        $ownerId = $owners[0]
        $process = Get-CimInstance Win32_Process -Filter "ProcessId=$ownerId"
        $jarPaths = (@($jar, $oldJar) | ForEach-Object { [regex]::Escape($_) }) -join '|'
        $jarPattern = '-jar\s+(?:"(?:' + $jarPaths + ')"|(?:' + $jarPaths + '))(?:\s|$)'
        if ($process.Name -ne 'java.exe' -or $process.CommandLine -notmatch $jarPattern) {
            throw 'Port 8706 is occupied by a different process.'
        }
        $old = Get-Process -Id $ownerId
        Stop-Process -InputObject $old
        if (-not $old.WaitForExit(5000)) { throw 'The old backend did not exit.' }
    }

    Write-Host "Backend package: $jar"
    $backend = Start-Process @launch
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        $backend.Refresh()
        if ($backend.HasExited) { break }
        if (Select-String -LiteralPath $stdout -Pattern 'Started TrainOperateApplication' -Quiet) {
            Write-Host "Local backend ready on 8706. Log: $stdout"
            Write-Host "MySQL database: $Database"
            return
        }
        Start-Sleep -Seconds 1
    }
    throw "The backend did not report ready. Logs: $stdout and $stderr"
} finally {
    foreach ($name in $names) {
        [Environment]::SetEnvironmentVariable($name, $original[$name], 'Process')
    }
}
