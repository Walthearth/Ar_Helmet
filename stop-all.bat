@echo off

setlocal EnableExtensions



rem One-click stopper for nginx, Redis, and train_operate jar

rem Stop order: train_operate -> yolo11 -> Redis -> nginx

rem Print logs in console and auto-close when done.



set "ROOT=%~dp0"

set "NGINX_DIR=%ROOT%nginx"

set "JAR_NAME=train_operate-0.0.1-SNAPSHOT.jar"

set "STOP_FAIL=0"



echo ==============================================

echo Stopping services from "%ROOT%"

echo ==============================================

echo.



rem ==================================================

rem 1) Stop train_operate first

rem ==================================================

echo [1/4] Stopping train_operate...

powershell -NoProfile -ExecutionPolicy Bypass -Command ^

  "$ErrorActionPreference='SilentlyContinue';" ^

  "$jar='%JAR_NAME%';" ^

  "$targets=Get-CimInstance Win32_Process | Where-Object { ($_.Name -eq 'java.exe' -or $_.Name -eq 'javaw.exe') -and $_.CommandLine -and $_.CommandLine -match [regex]::Escape($jar) };" ^

  "if(-not $targets){exit 2};" ^

  "$targets | ForEach-Object { Write-Output ('Killing PID ' + $_.ProcessId + ' (' + $_.Name + ')'); Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue };" ^

  "Start-Sleep -Milliseconds 600;" ^

  "$left=Get-CimInstance Win32_Process | Where-Object { ($_.Name -eq 'java.exe' -or $_.Name -eq 'javaw.exe') -and $_.CommandLine -and $_.CommandLine -match [regex]::Escape($jar) };" ^

  "if($left){exit 1}else{exit 0}"



if errorlevel 2 (

    echo [train_operate] Not running.

) else if errorlevel 1 (

    echo [train_operate] ERROR: failed to stop completely.

    set "STOP_FAIL=1"

) else (

    echo [train_operate] Stopped.

)



echo.

rem ==================================================

rem 2) Stop yolo11 test.py

rem ==================================================

rem YOLO detection disabled; skip stop step
goto :skip_yolo_stop
echo [2/4] Stopping yolo11 test.py...

powershell -NoProfile -ExecutionPolicy Bypass -Command ^

  "$ErrorActionPreference='SilentlyContinue';" ^

  "$root=(Resolve-Path '%ROOT%').Path.ToLower();" ^

  "$targets=Get-CimInstance Win32_Process | Where-Object { ($_.Name -eq 'python.exe' -or $_.Name -eq 'pythonw.exe') -and $_.CommandLine -and $_.CommandLine.ToLower().Contains($root) -and $_.CommandLine.ToLower().Contains('test.py') -and $_.CommandLine.ToLower().Contains('yolo11') };" ^

  "if(-not $targets){exit 2};" ^

  "$targets | ForEach-Object { Write-Output ('Killing PID ' + $_.ProcessId + ' (' + $_.Name + ')'); Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue };" ^

  "Start-Sleep -Milliseconds 500;" ^

  "$left=Get-CimInstance Win32_Process | Where-Object { ($_.Name -eq 'python.exe' -or $_.Name -eq 'pythonw.exe') -and $_.CommandLine -and $_.CommandLine.ToLower().Contains($root) -and $_.CommandLine.ToLower().Contains('test.py') -and $_.CommandLine.ToLower().Contains('yolo11') };" ^

  "if($left){exit 1}else{exit 0}"



if errorlevel 2 (

    echo [yolo11] Not running.

) else if errorlevel 1 (

    echo [yolo11] ERROR: failed to stop.

    set "STOP_FAIL=1"

) else (

    echo [yolo11] Stopped.

)



echo.

rem ==================================================

:skip_yolo_stop
echo [yolo11] Skipped (YOLO detection disabled)

echo.

rem ==================================================

rem 3) Stop Redis (was 3/4, now effectively 2/3)

rem ==================================================

echo [3/4] Stopping Redis...

tasklist /FI "IMAGENAME eq redis-server.exe" | find /I "redis-server.exe" >nul

if errorlevel 1 (

    echo [redis] Not running.

) else (

    taskkill /F /IM redis-server.exe /T >nul 2>&1

    timeout /t 1 >nul

    tasklist /FI "IMAGENAME eq redis-server.exe" | find /I "redis-server.exe" >nul

    if errorlevel 1 (

        echo [redis] Stopped.

    ) else (

        echo [redis] ERROR: failed to stop.

        set "STOP_FAIL=1"

    )

)



echo.

rem ==================================================

rem 4) Stop nginx (service + graceful + path-targeted force)

rem ==================================================

echo [4/4] Stopping nginx...



if exist "%NGINX_DIR%\nginx.exe" (

    echo [nginx] Try graceful quit with prefix...

    "%NGINX_DIR%\nginx.exe" -p "%NGINX_DIR%\" -s quit >nul 2>&1

    timeout /t 2 >nul

) else (

    echo [nginx] WARNING: nginx.exe not found at "%NGINX_DIR%\nginx.exe"

)



echo [nginx] Try stopping nginx Windows services (if any)...

powershell -NoProfile -ExecutionPolicy Bypass -Command ^

  "$ErrorActionPreference='SilentlyContinue';" ^

  "$dir=(Resolve-Path '%NGINX_DIR%').Path.ToLower();" ^

  "$svcs=Get-CimInstance Win32_Service | Where-Object { $_.State -eq 'Running' -and $_.PathName -and $_.PathName.ToLower().Contains($dir) -and $_.PathName.ToLower().Contains('nginx') };" ^

  "foreach($s in $svcs){ Write-Output ('Stopping service: ' + $s.Name); Stop-Service -Name $s.Name -Force -ErrorAction SilentlyContinue };"



timeout /t 1 >nul



echo [nginx] Verify remaining nginx processes under this project...

powershell -NoProfile -ExecutionPolicy Bypass -Command ^

  "$ErrorActionPreference='SilentlyContinue';" ^

  "$dir=(Resolve-Path '%NGINX_DIR%').Path.ToLower();" ^

  "$targets=Get-CimInstance Win32_Process | Where-Object { $_.Name -eq 'nginx.exe' -and $_.ExecutablePath -and $_.ExecutablePath.ToLower().StartsWith($dir) };" ^

  "if(-not $targets){exit 0};" ^

  "$targets | ForEach-Object { Write-Output ('Force kill PID ' + $_.ProcessId + ' : ' + $_.ExecutablePath); Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue };" ^

  "Start-Sleep -Milliseconds 700;" ^

  "$left=Get-CimInstance Win32_Process | Where-Object { $_.Name -eq 'nginx.exe' -and $_.ExecutablePath -and $_.ExecutablePath.ToLower().StartsWith($dir) };" ^

  "if($left){exit 1}else{exit 0}"



if errorlevel 1 (

    echo [nginx] ERROR: failed to stop nginx under "%NGINX_DIR%".

    set "STOP_FAIL=1"

) else (

    echo [nginx] Stopped.

)



echo.

echo ==============================================

if "%STOP_FAIL%"=="0" (

    echo All services stopped successfully.

    echo Window will close in 2 seconds...

    timeout /t 2 >nul

    endlocal & exit /b 0

) else (

    echo Some services may still be running.

    echo Please run as Administrator and retry if needed.

    echo Window will close in 10 seconds...

    timeout /t 10 >nul

    endlocal & exit /b 1

)

