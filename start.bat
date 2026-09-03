@echo off
chcp 65001 >nul
title SmartPay Terminal
setlocal EnableDelayedExpansion

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"

set "MYSQL_DIR=%ROOT%\(Java) Palm Vein Module SDK-demo source code instructions and usage files\demo source code(java)\ComparisonWebServer1.2.4-en-server\mysql_v8"
set "MYSQLD=%MYSQL_DIR%\bin\mysqld.exe"
set "MYSQL_CLI=%MYSQL_DIR%\bin\mysql.exe"
set "MYSQL_CONF=%MYSQL_DIR%\my.ini"
set "LOG=%ROOT%\startup.log"

if exist "C:\Program Files\Java\jdk-17\bin\java.exe" (
    set "JAVA_EXE=C:\Program Files\Java\jdk-17\bin\java.exe"
) else (
    where java >nul 2>&1
    if errorlevel 1 goto :no_java
    set "JAVA_EXE=java"
)

echo ==========================================
echo  SmartPay - Biometric Payment Terminal
echo ==========================================
echo.

if not exist "%MYSQLD%" goto :no_mysql

netstat -ano | findstr ":3310 " >nul 2>&1
if errorlevel 1 goto :start_mysql
echo [1/4] MySQL already running on port 3310.
goto :db_setup

:start_mysql
echo [1/4] Starting MySQL on port 3310...
set "MYSQL_BASEDIR=%MYSQL_DIR:\=/%"
set "MYSQL_DATADIR=%MYSQL_BASEDIR%/data"
(
echo [mysqld]
echo basedir=!MYSQL_BASEDIR!
echo datadir=!MYSQL_DATADIR!
echo port=3310
echo character-set-server=utf8mb4
echo collation-server=utf8mb4_unicode_ci
echo sql_mode=STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION
echo [client]
echo port=3310
) > "%MYSQL_CONF%"
start "SmartPay-MySQL" /MIN "%MYSQLD%" --defaults-file="%MYSQL_CONF%"
echo      Waiting for MySQL...
ping 127.0.0.1 -n 6 >nul

:db_setup
echo [2/4] Preparing database...
"%MYSQL_CLI%" -u root -pTDX_face@2012 -P 3310 -h 127.0.0.1 -e "CREATE DATABASE IF NOT EXISTS smartpay;" >nul 2>&1
if errorlevel 1 goto :db_error
"%MYSQL_CLI%" -u root -pTDX_face@2012 -P 3310 -h 127.0.0.1 smartpay < "%ROOT%\src\main\resources\schema.sql" >nul 2>&1
echo      Database ready.

echo [3/4] Building application...
pushd "%ROOT%"
call mvn -q compile dependency:copy-dependencies -DoutputDirectory=target\dependency
if errorlevel 1 goto :build_error
popd
echo      Build ready.

echo [4/4] Launching SmartPay...
cd /d "%ROOT%"
echo. > "%LOG%"
"%JAVA_EXE%" -Djava.library.path="%ROOT%" -cp "target/classes;target/dependency/*" org.example.smartpay.ui.LoginFrame >> "%LOG%" 2>&1
if errorlevel 1 goto :launch_error

echo.
echo SmartPay closed.
goto :done

:no_java
echo ERROR: Java not found. Install JDK 17 or add java to PATH.
goto :fail

:no_mysql
echo ERROR: MySQL not found at:
echo   %MYSQLD%
goto :fail

:db_error
echo ERROR: Could not connect to MySQL. Wait a few seconds and run start.bat again.
goto :fail

:build_error
popd
echo ERROR: Maven build failed.
goto :fail

:launch_error
echo ERROR: SmartPay failed to start.
if exist "%LOG%" type "%LOG%"
goto :fail

:fail
echo.
pause
exit /b 1

:done
endlocal
exit /b 0
