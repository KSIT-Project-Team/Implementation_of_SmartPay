::[Bat To Exe Converter]
::
::YAwzoRdxOk+EWAjk
::fBw5plQjdCqDJEmF+E8ULRZbcCqHK1y/BIYT+uvw6v67skwRWaw2e4C7
::YAwzuBVtJxjWCl3EqQJgSA==
::ZR4luwNxJguZRRnk
::Yhs/ulQjdF+5
::cxAkpRVqdFKZSDk=
::cBs/ulQjdF+5
::ZR41oxFsdFKZSDk=
::eBoioBt6dFKZSDk=
::cRo6pxp7LAbNWATEpCI=
::egkzugNsPRvcWATEpCI=
::dAsiuh18IRvcCxnZtBJQ
::cRYluBh/LU+EWAnk
::YxY4rhs+aU+JeA==
::cxY6rQJ7JhzQF1fEqQJQ
::ZQ05rAF9IBncCkqN+0xwdVs0
::ZQ05rAF9IAHYFVzEqQJQ
::eg0/rx1wNQPfEVWB+kM9LVsJDGQ=
::fBEirQZwNQPfEVWB+kM9LVsJDGQ=
::cRolqwZ3JBvQF1fEqQJQ
::dhA7uBVwLU+EWDk=
::YQ03rBFzNR3SWATElA==
::dhAmsQZ3MwfNWATElA==
::ZQ0/vhVqMQ3MEVWAtB9wSA==
::Zg8zqx1/OA3MEVWAtB9wSA==
::dhA7pRFwIByZRRnk
::Zh4grVQjdCqDJEmF+E8ULRZbcCeNMXu7FLwP5+bM6ui0p18LUfBuNt2Vi/mLLq0A71fycIQRxW5b1s4UCXs=
::YB416Ek+ZG8=
::
::
::978f952a14a936cc963da21a135fa983
%1 %2
ver|find "5.">nul&&goto :st
mshta vbscript:createobject("shell.application").shellexecute("%~s0","goto :st","","runas",1)(window.close)&goto :eof
 
:st
copy "%~0" "%windir%\system32\"
  
:BEGIN


@echo off
setlocal

setlocal enabledelayedexpansion

%~d0
cd %~dp0
set "BASE_DIR=%cd%"
rem set server port into environment variables

set "SET_CREATE_MYSQL=%cd%\beginmysql.bat"
if not exist "%SET_CREATE_MYSQL%" echo Can Not Find MySQL Server Config File... & goto exit
call "%SET_CREATE_MYSQL%"

echo 正在启动服务... 


setlocal enabledelayedexpansion
for /f "eol=* tokens=*" %%i in ('netstat -an -o ^| findstr "%MYSQL_PORT%"') do (
set a=%%i
set a=!a:~69,10!
if !a!  NEQ 0 (taskkill /f /pid !a!)
)

for /f "skip=3 tokens=4" %%i in ('sc query mysql') do set "zt=%%i" &goto :next   
:next  
if /i "%zt%"=="RUNNING" (  
    echo 检测到MySQL服务正在运行，先停止MySQL服务...    
    net stop MySQL80_COMP
)

net start MySQL80_COMP


@echo off
setlocal
REM 设置 JAVA_HOME
set JAVA_HOME="%cd%\jdk17"

REM 设置日志文件路径
set LOG_FILE=server.log

echo 启动时间: %date% %time% >> "%LOG_FILE%"
echo 正在启动 Java 程序... >> "%LOG_FILE%"

REM 启动 Java 程序并重定向输出到日志文件
"%JAVA_HOME:~1,-1%\bin\java.exe" -Dfile.encoding=UTF-8 -Xms1024m -Xmx4096m -jar javaCamerServer.jar >> "%LOG_FILE%" 2>&1

REM 记录退出状态
if %errorlevel% neq 0 (
    echo 程序异常退出，错误代码: %errorlevel% >> "%LOG_FILE%"
) else (
    echo 程序正常退出 >> "%LOG_FILE%"
)

endlocal