@echo off
title El Fogon de Piura - Servidor Web
cd /d "%~dp0"

echo ========================================================
echo  Iniciando El Fogon de Piura
echo ========================================================

:: 1. Verificar si el puerto 3306 (MySQL) esta activo
netstat -ano | findstr /R ":3306.*LISTENING" >nul 2>nul
if %errorlevel% neq 0 (
    echo [1/2] El servicio MySQL no esta activo. Iniciando desde XAMPP...
    if exist "C:\xampp\mysql\bin\mysqld.exe" (
        start "" /b "C:\xampp\mysql\bin\mysqld.exe" --defaults-file="C:\xampp\mysql\bin\my.ini" --standalone
        timeout /t 3 /nobreak >nul
    ) else (
        echo AVISO: Inicia MySQL desde tu XAMPP Control Panel.
    )
) else (
    echo [1/2] MySQL ya esta corriendo correctamente.
)

:: 2. Configurar Java
set "JAVA_HOME=C:\Users\piero\.antigravity\extensions\redhat.java-1.54.0-win32-x64\jre\21.0.10-win32-x86_64"
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo [2/2] Iniciando aplicacion Spring Boot...
echo ========================================================
echo  Abre en tu navegador: http://localhost:8080
echo ========================================================

call .\mvnw.cmd spring-boot:run
pause
