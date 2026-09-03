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
@echo off
chcp 65001 >nul
title 应用程序启动器 - 调试模式
echo ========================================
echo           应用程序启动调试模式
echo ========================================

:: 记录日志
echo 启动时间: %date% %time% > startup_log.txt
echo 当前目录: %cd% >> startup_log.txt

:: 检查基本文件
echo [步骤1] 检查必要文件...
if not exist "beginmysql.bat" (
    echo 错误: 缺少 beginmysql.bat >> startup_log.txt
    echo 错误: 缺少 beginmysql.bat
    pause
    exit /b 1
)

if not exist "jdk17\bin\java.exe" (
    echo 错误: 缺少 Java环境 >> startup_log.txt
    echo 错误: 缺少 Java环境
    pause
    exit /b 1
)

if not exist "javaCamerServer.jar" (
    echo 错误: 缺少 jar文件 >> startup_log.txt
    echo 错误: 缺少 jar文件
    pause
    exit /b 1
)

echo [步骤2] 加载MySQL配置...
call beginmysql.bat
echo MySQL端口: %MYSQL_PORT% >> startup_log.txt

echo [步骤3] 尝试启动Java应用...
jdk17\bin\java.exe -version >> startup_log.txt 2>&1
if errorlevel 1 (
    echo Java环境有问题 >> startup_log.txt
    echo Java环境有问题
    pause
    exit /b 1
)

echo [步骤4] 启动主程序...
echo 开始启动主程序... >> startup_log.txt
jdk17\bin\java.exe -Dfile.encoding=UTF-8 -Xms1024m -Xmx4096m -jar javaCamerServer.jar

echo 程序退出代码: %errorlevel% >> startup_log.txt
echo ========================================
echo 程序已退出，请查看 startup_log.txt 获取详细信息
pause