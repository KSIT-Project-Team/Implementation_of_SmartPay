@echo off
setlocal

REM 设置日志文件路径
set LOG_FILE=%~dp0service_manager.log
set JAVA_LOG=%~dp0java_app.log

REM 记录开始时间
echo [%date% %time%] 开始启动服务 >> "%LOG_FILE%"

REM 检查 MySQL80_COMP 服务是否存在
sc query MySQL80_COMP >nul 2>&1
if %ERRORLEVEL% equ 0 (
    echo [%date% %time%] MySQL80_COMP 服务已存在，正在启动服务... >> "%LOG_FILE%"
    echo MySQL80_COMP 服务已存在，正在启动服务...
    net start MySQL80_COMP 
    if %ERRORLEVEL% equ 0 (
        echo [%date% %time%] MySQL80_COMP 服务启动成功 >> "%LOG_FILE%"
        echo MySQL80_COMP 服务启动成功
    ) else (
        echo [%date% %time%] MySQL80_COMP 服务启动失败，错误代码: %ERRORLEVEL% >> "%LOG_FILE%"
        echo MySQL80_COMP 服务启动失败，请手动检查
    )
) else (
    echo [%date% %time%] MySQL80_COMP 服务不存在，开始安装... >> "%LOG_FILE%"
    echo MySQL80_COMP 服务不存在，开始安装...
    call "%~dp0beginmysql.bat"
    if %ERRORLEVEL% equ 0 (
        echo [%date% %time%] MySQL80_COMP 服务安装成功 >> "%LOG_FILE%"
    ) else (
        echo [%date% %time%] MySQL80_COMP 服务安装失败，错误代码: %ERRORLEVEL% >> "%LOG_FILE%"
    )
)

REM 检查 Redis_MIPS 服务是否存在
sc query Redis_MIPS >nul 2>&1
if %ERRORLEVEL% equ 0 (
    echo [%date% %time%] Redis_MIPS 服务已存在，正在启动服务... >> "%LOG_FILE%"
    echo Redis_MIPS 服务已存在，正在启动服务...
    sc start Redis_MIPS
    if %ERRORLEVEL% equ 0 (
        echo [%date% %time%] Redis_MIPS 服务启动成功 >> "%LOG_FILE%"
        echo Redis_MIPS 服务启动成功
    ) else (
        echo [%date% %time%] Redis_MIPS 服务启动失败，错误代码: %ERRORLEVEL% >> "%LOG_FILE%"
        echo Redis_MIPS 服务启动失败，请手动检查
    )
) else (
    echo [%date% %time%] Redis_MIPS 服务不存在，开始安装... >> "%LOG_FILE%"
    echo Redis_MIPS 服务不存在，开始安装...
    call "%~dp0createredis.bat"
    if %ERRORLEVEL% equ 0 (
        echo [%date% %time%] Redis_MIPS 服务安装成功 >> "%LOG_FILE%"
    ) else (
        echo [%date% %time%] Redis_MIPS 服务安装失败，错误代码: %ERRORLEVEL% >> "%LOG_FILE%"
    )
)

REM 设置 JAVA_HOME
set JAVA_HOME="%cd%\jdk17"

REM 检查Java是否可用
if not exist "%JAVA_HOME:~1,-1%\bin\java.exe" (
    echo [%date% %time%] 错误: Java路径不存在 "%JAVA_HOME:~1,-1%\bin\java.exe" >> "%LOG_FILE%"
    echo 错误: Java路径不存在，请检查jdk17目录
    pause
    exit /b 1
)

REM 检查jar文件是否存在
if not exist "javaCamerServer.jar" (
    echo [%date% %time%] 错误: javaCamerServer.jar文件不存在 >> "%LOG_FILE%"
    echo 错误: javaCamerServer.jar文件不存在
    pause
    exit /b 1
)

echo [%date% %time%] 启动Java应用程序... >> "%LOG_FILE%"
echo 启动Java应用程序，日志输出到: %JAVA_LOG%

REM 启动 Java 程序并重定向输出到日志文件
"%JAVA_HOME:~1,-1%\bin\java.exe" -Dfile.encoding=UTF-8 -Xms1024m -Xmx4096m -jar javaCamerServer.jar >> "%JAVA_LOG%" 2>&1

REM 记录Java程序退出状态
set JAVA_EXIT_CODE=%ERRORLEVEL%
echo [%date% %time%] Java应用程序退出，退出代码: %JAVA_EXIT_CODE% >> "%LOG_FILE%"

REM 如果Java程序异常退出，暂停窗口以便查看错误
if %JAVA_EXIT_CODE% neq 0 (
    echo.
    echo Java程序异常退出 (退出代码: %JAVA_EXIT_CODE%)
    echo 请查看日志文件: %JAVA_LOG%
    echo 服务日志: %LOG_FILE%
    echo.
    pause
)

endlocal