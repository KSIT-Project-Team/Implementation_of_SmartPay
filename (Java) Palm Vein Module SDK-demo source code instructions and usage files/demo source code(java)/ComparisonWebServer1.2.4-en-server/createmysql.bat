%1 %2
ver|find "5.">nul&&goto :st
mshta vbscript:createobject("shell.application").shellexecute("%~s0","goto :st","","runas",1)(window.close)&goto :eof
 
:st
copy "%~0" "%windir%\system32\"

if "%3" == "h" goto :BEGIN  
mshta vbscript:createobject("wscript.shell").run("""%~dp0%~nx0"" goto :st h",0)(window.close)&&exit  
  
:BEGIN

@echo off
title ��� �ǻ�ͨ�й���ƽ̨

setlocal enabledelayedexpansion

%~d0
cd %~dp0
set "BASE_DIR=%cd%"
rem set server port into environment variables
set "SET_PORT_BAT=%cd%\setport.bat"
if not exist "%SET_PORT_BAT%" echo Can Not Find Server Port Config File... & goto exit
call "%SET_PORT_BAT%"
cd mysql_v8

set "MySQL8_COMP_HOME=%cd%"
set "MY_INI=%MySQL8_COMP_HOME%\my.ini"
set "MY_INI_BAK=%MySQL8_COMP_HOME%\my_bak.ini"

if exist "%MY_INI%" (del /q/f "%MY_INI%")

if not exist "C:\Windows\System32\msvcr120.dll" (
xcopy "%MySQL8_COMP_HOME%\lib\msvcr120.dll" "C:\Windows\System32\" /s /y
)

set "STR1=$MySQL8_COMP_HOME"
set "STR2=%MySQL8_COMP_HOME:\=/%"

(for /f "tokens=* delims= usebackq" %%i in ("%MY_INI_BAK%") do (
	set s=%%i
	set s=!s:%STR1%=%STR2%!
	echo !s!
))>>"%MY_INI%"

cd bin
for /f "skip=3 tokens=4" %%i in ('sc query MySQL8_COMP') do set "zt=%%i" &goto exist
:exist
if /i "%zt%"=="RUNNING" (  
    net stop MySQL80_COMP
    mysqld-nt remove MySQL80_COMP
) else if /i "%zt%"=="STOPPED" (
    mysqld-nt remove MySQL80_COMP
)

mysqld-nt --install MySQL80_COMP --defaults-file="%MY_INI%"

echo �����������... 

setlocal enabledelayedexpansion
for /f "eol=* tokens=*" %%i in ('netstat -an -o ^| findstr "%TOMCAT_PORT%"') do (
set a=%%i
set a=!a:~69,10!
if !a!  NEQ 0 (taskkill /f /pid !a!)
)

setlocal enabledelayedexpansion
for /f "eol=* tokens=*" %%i in ('netstat -an -o ^| findstr "%RPC_PORT%"') do (
set a=%%i
set a=!a:~69,10!
if !a!  NEQ 0 (taskkill /f /pid !a!)
)

setlocal enabledelayedexpansion
for /f "eol=* tokens=*" %%i in ('netstat -an -o ^| findstr "%MYSQL_PORT%"') do (
set a=%%i
set a=!a:~69,10!
if !a!  NEQ 0 (taskkill /f /pid !a!)
)


echo ���ڼ��%TOMCAT_PORT%�˿�...
FOR /F "tokens=5 delims= " %%P IN ('netstat -a -n -o ^| findstr :%TOMCAT_PORT%.*LISTENING') DO @echo %TOMCAT_PORT%�˿��ѱ�ռ�ã��޷�������� &goto :exit

echo ���ڼ��%RPC_PORT%�˿�...
FOR /F "tokens=5 delims= " %%P IN ('netstat -a -n -o ^| findstr :%RPC_PORT%.*LISTENING') DO @echo %RPC_PORT%�˿��ѱ�ռ�ã��޷�������� &goto :exit

echo ���ڼ��%MYSQL_PORT%�˿�...
FOR /F "tokens=5 delims= " %%P IN ('netstat -a -n -o ^| findstr :%MYSQL_PORT%.*LISTENING') DO @echo %MYSQL_PORT%�˿��ѱ�ռ�ã��޷�������� &goto :exit

for /f "skip=3 tokens=4" %%i in ('sc query mysql') do set "zt=%%i" &goto :next   
:next  
if /i "%zt%"=="RUNNING" (  
    echo ��⵽�Ѱ�װ����MySQL����׼���ر�Ĭ��MySQL����...    
    net stop mysql
)

net start MySQL80_MIPS

%~d0
cd %~dp0
set "b=%cd%"
cd mysql_v8\bin
setlocal disabledelayedexpansion
rem mysql -uroot -pmips123! -h127.0.0.1 -P3309 mips_v4<"%b%\uploadsql\tb_auth_detail_personId.sql" 
rem mysql -uroot -pmips123! -h127.0.0.1 -P3309 mips_v4<"%b%\uploadsql\tb_employy_personId.sql" 
rem mysql -uroot -pmips123! -h127.0.0.1 -P3309 mips_v4<"%b%\uploadsql\tb_gate_details_antiepidemic_info_add.sql" 
rem mysql -uroot -pmips123! -h127.0.0.1 -P3309 mips_v4<"%b%\uploadsql\tb_device_basic_info_cpuId.sql" 
rem mysql -uroot -pmips123! -h127.0.0.1 -P3309 mips_v4<"%b%\uploadsql\tb_device_gate_export_record_create.sql" 


:exit
echo Update complete press any key to exit...
