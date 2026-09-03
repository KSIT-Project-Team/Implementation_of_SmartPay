@echo off
setlocal


REM 设置安装路径和数据路径
set INSTALL_DIR=%~dp0mysql_v8
set DATA_DIR=%INSTALL_DIR%\data
set MYSQL_ROOT_PASSWORD=TDX_face@2012


REM 设置安装路径和数据路径
set INSTALL_DIR=%~dp0mysql_v8
set DATA_DIR=%INSTALL_DIR%\data


REM 创建 MySQL 配置文件 my.ini
echo 正在创建 MySQL 配置文件...
echo [mysqld] > "%INSTALL_DIR%\my.ini"
echo basedir=%INSTALL_DIR% >> "%INSTALL_DIR%\my.ini"
echo datadir=%DATA_DIR% >> "%INSTALL_DIR%\my.ini"
echo sql_mode='STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' >> "%INSTALL_DIR%\my.ini"
echo port=3310 >> "%INSTALL_DIR%\my.ini"
echo character-set-server=utf8mb4 >> "%INSTALL_DIR%\my.ini"
echo collation-server=utf8mb4_unicode_ci >> "%INSTALL_DIR%\my.ini"

REM 初始化数据目录（如果需要）
if not exist "%DATA_DIR%" (
    REM 初始化 MySQL
    echo 正在初始化 MySQL...
    cd "%INSTALL_DIR%\bin"
    mysqld --initialize-insecure --user=mysql --basedir=%INSTALL_DIR% --datadir=%DATA_DIR%
) else (
    echo MySQL 数据目录已存在。
)

sc query MySQL80_COMP >nul 2>&1
    if %ERRORLEVEL% equ 0 (
        echo MySQL安装成功，正在启动服务...
        net start MySQL80_COMP 
        if %ERRORLEVEL% equ 0 (
            echo MySQL服务启动成功
            echo 建议运行 mysql_secure_installation 进行安全配置
        ) else (
            echo 服务启动失败，请手动检查
        )
    ) else (
       REM 安装 MySQL 服务
echo 正在安装 MySQL 服务...
mysqld --install MySQL80_COMP --defaults-file="%INSTALL_DIR%\my.ini"

REM 启动 MySQL 服务
echo 正在启动 MySQL 服务...
net start MySQL80_COMP

REM 设置 MySQL 环境变量
echo 正在设置 MySQL 环境变量...
setx PATH "%INSTALL_DIR%\bin;%PATH%"

REM 完成提示
echo MySQL 8.0 安装完成！
echo 安装目录: %INSTALL_DIR%
echo 数据目录: %DATA_DIR%
 
REM 设置 root 用户密码
echo 正在配置 root 用户密码...
timeout /t 10
"%INSTALL_DIR%\bin\mysql" -u root -P 3310 -e "ALTER USER 'root'@'localhost' IDENTIFIED WITH mysql_native_password BY '%MYSQL_ROOT_PASSWORD%';" || (
    echo 密码配置失败，请检查 MySQL 服务是否启动。
    pause
    exit /b 1
)
    )
echo -------------------------------
echo MySQL安装成功！
echo 用户名：root
echo 密码：%MYSQL_ROOT_PASSWORD%
echo 端口：3310
echo 安装目录: %INSTALL_DIR%
echo 连接命令：
echo   "%INSTALL_DIR%\bin\mysql" -u root -P 3310 -p

