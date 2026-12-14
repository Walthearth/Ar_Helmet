@echo off
setlocal EnableExtensions

rem One-click starter for frontend build, nginx, Redis, train_operate, and YOLO
rem Keep the console open so startup logs can be reviewed.
rem Services are started detached, so they keep running after this window closes.

set "ROOT=%~dp0"
set "LOGDIR=%ROOT%logs"
set "FAIL=0"

if not exist "%LOGDIR%" mkdir "%LOGDIR%"

echo Starting services from "%ROOT%"
echo.

rem --- Build frontend (Vue3 + Vite) ---
set "FRONTEND_DIR=%ROOT%eyes-check-web"
set "NGINX_HTML=%ROOT%nginx\html\eyes"
if exist "%FRONTEND_DIR%\package.json" (
    echo Building frontend...
    pushd "%FRONTEND_DIR%"
    call npm run build >nul 2>&1
    if errorlevel 1 (
        echo WARNING: Frontend build failed, using existing static files.
    ) else (
        echo Frontend build completed.
        if exist "dist" (
            if not exist "%NGINX_HTML%" mkdir "%NGINX_HTML%"
            xcopy /E /Y dist\* "%NGINX_HTML%\" >nul 2>&1
            echo Frontend deployed to nginx\html\eyes.
        )
    )
    popd
) else (
    echo WARNING: Frontend not found at "%FRONTEND_DIR%", skip build.
)

echo.
rem --- Start nginx ---
if exist "%ROOT%nginx\nginx.exe" (
    echo Launching nginx...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process -FilePath '%ROOT%nginx\nginx.exe' -WorkingDirectory '%ROOT%nginx' -WindowStyle Hidden" >nul 2>&1
    timeout /t 1 >nul
    tasklist /FI "IMAGENAME eq nginx.exe" | find /I "nginx.exe" >nul
    if errorlevel 1 (
        echo ERROR: nginx start failed.
        set "FAIL=1"
    ) else (
        echo nginx started.
    )
) else (
    echo ERROR: nginx.exe not found at "%ROOT%nginx\nginx.exe"
    set "FAIL=1"
)

echo.
rem --- Start Redis ---
netstat -ano | findstr /R /C:":6379 .*LISTENING" >nul
if not errorlevel 1 (
    echo Redis is already listening on 6379.
    goto :redis_ready
)
if exist "%ROOT%Redis\redis-server.exe" (
    echo Launching Redis...
    if exist "%ROOT%Redis\redis.windows.conf" (
        powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process -FilePath '%ROOT%Redis\redis-server.exe' -WorkingDirectory '%ROOT%Redis' -ArgumentList '%ROOT%Redis\redis.windows.conf' -WindowStyle Hidden -RedirectStandardOutput '%LOGDIR%\redis.out.log' -RedirectStandardError '%LOGDIR%\redis.err.log'" >nul 2>&1
    ) else (
        powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process -FilePath '%ROOT%Redis\redis-server.exe' -WorkingDirectory '%ROOT%Redis' -WindowStyle Hidden -RedirectStandardOutput '%LOGDIR%\redis.out.log' -RedirectStandardError '%LOGDIR%\redis.err.log'" >nul 2>&1
    )
    timeout /t 1 >nul
    tasklist /FI "IMAGENAME eq redis-server.exe" | find /I "redis-server.exe" >nul
    if errorlevel 1 (
        echo ERROR: Redis start failed.
        set "FAIL=1"
    ) else (
        echo Redis started.
    )
) else (
    echo ERROR: redis-server.exe not found at "%ROOT%Redis\redis-server.exe"
    set "FAIL=1"
)
:redis_ready
echo.
rem --- Start train_operate against the restored local MySQL database ---
echo.
echo Preparing Java backend for MySQL database train_control_restored...
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference = 'Stop';" ^
    "$database = 'train_control_restored'; $jar = Join-Path $env:ROOT 'backend-local\train_operate-0.0.1-SNAPSHOT.jar'; $oldJar = Join-Path $env:ROOT 'train_operate-0.0.1-SNAPSHOT.jar';" ^
    "$java = 'C:\jdk17\bin\java.exe'; $mysql = 'F:\MySQL\MySQL Server 8.0\bin\mysql.exe';" ^
    "if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) { throw ('Local backend JAR is missing: ' + $jar) };" ^
    "if (-not (Test-Path -LiteralPath $java -PathType Leaf)) { $java = (Get-Command java.exe -CommandType Application | Select-Object -First 1).Source };" ^
    "if (-not (Test-Path -LiteralPath $mysql -PathType Leaf)) { $mysql = (Get-Command mysql.exe -CommandType Application | Select-Object -First 1).Source };" ^
    "if (-not $env:SPRING_DATASOURCE_USERNAME -or -not $env:SPRING_DATASOURCE_PASSWORD) {" ^
    "    Write-Host ('Enter the MySQL credentials for ' + $database + ' in this window.');" ^
    "    $dbUser = Read-Host 'MySQL username (Enter for train_app)';" ^
    "    if ([string]::IsNullOrWhiteSpace($dbUser)) { $dbUser = 'train_app' };" ^
    "    $dbPassword = Read-Host 'MySQL password (input is masked)' -AsSecureString;" ^
    "    if (-not $dbPassword -or $dbPassword.Length -eq 0) { throw 'No database password entered. Backend startup cancelled.' };" ^
    "    $cred = [System.Management.Automation.PSCredential]::new($dbUser.Trim(), $dbPassword);" ^
    "    $env:SPRING_DATASOURCE_USERNAME = $cred.UserName; $env:SPRING_DATASOURCE_PASSWORD = $cred.GetNetworkCredential().Password;" ^
    "};" ^
    "Write-Host ('Checking access to ' + $database + '.tb_user ...');" ^
    "$previousMysqlPwd = $env:MYSQL_PWD;" ^
    "try {" ^
    "    $env:MYSQL_PWD = $env:SPRING_DATASOURCE_PASSWORD;" ^
    "    $dbArgs = @('--no-defaults','--protocol=TCP','--host=127.0.0.1','--port=3306','--connect-timeout=4',('--user=' + $env:SPRING_DATASOURCE_USERNAME),('--database=' + $database),'--batch','--skip-column-names','--execute=SELECT COUNT(*) FROM tb_user WHERE 1=0');" ^
    "    & $mysql @dbArgs | Out-Null; if ($LASTEXITCODE -ne 0) { throw ('Cannot access ' + $database + '.tb_user. Backend was not restarted.') };" ^
    "} finally { $env:MYSQL_PWD = $previousMysqlPwd };" ^
    "$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/' + $database + '?serverTimezone=Asia/Shanghai&characterEncoding=utf-8&zeroDateTimeBehavior=convertToNull';" ^
    "$owners = @(netstat -ano | Select-String '^\s*TCP\s+\S+:8706\s+\S+\s+LISTENING\s+(\d+)\s*$' | ForEach-Object { [int]$_.Matches[0].Groups[1].Value } | Sort-Object -Unique);" ^
    "$quote = [string][char]34; $jarArg = $quote + $jar + $quote;" ^
    "if ($owners.Count -gt 1) { throw 'Multiple processes are listening on 8706.' };" ^
    "if ($owners.Count -eq 1) {" ^
    "    $ownerId = $owners[0]; $existing = Get-CimInstance Win32_Process -Filter ('ProcessId=' + $ownerId);" ^
    "    $jarPaths = (@($jar, $oldJar) | ForEach-Object { [regex]::Escape($_) }) -join '|'; $jarPattern = '-jar\s+(?:' + $quote + '(?:' + $jarPaths + ')' + $quote + '|(?:' + $jarPaths + '))(?:\s|$)';" ^
    "    if ($existing.Name -ne 'java.exe' -or $existing.CommandLine -notmatch $jarPattern) { throw 'Port 8706 is occupied by another process.' };" ^
    "    $old = Get-Process -Id $ownerId; Stop-Process -InputObject $old; if (-not $old.WaitForExit(5000)) { throw 'The old backend did not exit.' };" ^
    "};" ^
    "$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'; $stdout = Join-Path $env:LOGDIR ('train_operate.local.' + $stamp + '.out.log'); $stderr = Join-Path $env:LOGDIR ('train_operate.local.' + $stamp + '.err.log');" ^
    "$launch = @{ FilePath = $java; ArgumentList = @('-jar',$jarArg,'--spring.profiles.active=dev'); WorkingDirectory = $env:ROOT; WindowStyle = 'Hidden'; RedirectStandardOutput = $stdout; RedirectStandardError = $stderr; PassThru = $true };" ^
    "Write-Host 'Database check passed. Starting Java backend on port 8706 ...';" ^
    "Write-Host ('Backend package: ' + $jar);" ^
    "$backend = Start-Process @launch;" ^
    "for ($attempt = 0; $attempt -lt 30; $attempt++) {" ^
    "    $backend.Refresh(); if ($backend.HasExited) { break };" ^
    "    if (Select-String -LiteralPath $stdout -Pattern 'Started TrainOperateApplication' -Quiet) { Write-Host ('Local backend ready on 8706. MySQL database: ' + $database); Write-Host ('Backend log: ' + $stdout); exit 0 };" ^
    "    Start-Sleep -Seconds 1;" ^
    "}; throw ('Backend startup failed. See ' + $stdout + ' and ' + $stderr)"
if errorlevel 1 set "FAIL=1"

echo.
rem --- Start YOLO test script (disabled — YOLO detection turned off in Android) ---
rem To re-enable, uncomment the block below and restore imageAnalysis in CheckActivityBase.java
goto :skip_yolo
if exist "%ROOT%yolo11\ultralytics-main\ultralytics\test.py" (
    echo Launching yolo11 test.py...
    where python >nul 2>&1
    if errorlevel 1 (
        echo ERROR: python not found in PATH.
        set "FAIL=1"
    ) else (
        powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process -FilePath 'python' -WorkingDirectory '%ROOT%yolo11\ultralytics-main\ultralytics' -ArgumentList '%ROOT%yolo11\ultralytics-main\ultralytics\test.py' -WindowStyle Hidden -RedirectStandardOutput '%LOGDIR%\yolo11_test.out.log' -RedirectStandardError '%LOGDIR%\yolo11_test.err.log'" >nul 2>&1
        timeout /t 1 >nul
        tasklist /FI "IMAGENAME eq python.exe" | find /I "python.exe" >nul
        if errorlevel 1 (
            echo ERROR: yolo11 test.py start failed.
            set "FAIL=1"
        ) else (
            echo yolo11 test.py started.
        )
    )
) else (
    echo ERROR: yolo11 test.py not found at "%ROOT%yolo11\ultralytics-main\ultralytics\test.py"
    set "FAIL=1"
)
:skip_yolo
echo yolo11 test.py: skipped (YOLO detection disabled)

echo.
echo ==================================================
echo Startup logs (full output)
echo ==================================================
echo.

call :print_full "redis-out" "%LOGDIR%\redis.out.log"
call :print_full "redis-err" "%LOGDIR%\redis.err.log"

echo.
if "%FAIL%"=="0" (
    echo Launch checks passed.
) else (
    echo Some services failed to start. Review the logs above.
)
echo Logs: "%LOGDIR%"
pause
endlocal & exit /b %FAIL%

:print_full
set "TITLE=%~1"
set "FILE=%~2"
echo ---------- [%TITLE%] ----------
if exist "%FILE%" (
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Get-Content -Path '%FILE%'" 2>nul
) else (
    echo (log file not found: %FILE%)
)
echo.
goto :eof
