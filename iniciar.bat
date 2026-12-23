@echo off
title El Fogon de Piura - Servidor Web
cd /d "%~dp0"

echo ========================================================
echo  Iniciando El Fogon de Piura
echo ========================================================

:: 1. Verificar si el puerto 3306 (MySQL) esta activo
netstat -ano | findstr /R ":3306.*LISTENING" >nul 2>nul
if %errorlevel% neq 0 (
    echo [1/3] El servicio MySQL no esta activo. Intentando iniciar desde XAMPP...
    if exist "C:\xampp\mysql\bin\mysqld.exe" (
        start "" /b "C:\xampp\mysql\bin\mysqld.exe" --defaults-file="C:\xampp\mysql\bin\my.ini" --standalone
        timeout /t 4 /nobreak >nul
    ) else (
        echo AVISO: No se encontro XAMPP. Inicia MySQL manualmente o configura DB_HOST/DB_PORT.
    )
) else (
    echo [1/3] MySQL ya esta corriendo correctamente.
)

:: 2. Configurar Java
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        echo [2/3] Usando JAVA_HOME: %JAVA_HOME%
    ) else (
        echo AVISO: JAVA_HOME no apunta a una instalacion valida; se buscara java en el PATH.
        set "JAVA_HOME="
    )
)
if not defined JAVA_HOME (
    rem Busca un JDK de Eclipse Adoptium (Temurin) instalado en la ruta estandar
    for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-*") do (
        if exist "%%~D\bin\java.exe" (
            set "JAVA_HOME=%%~D"
            echo [2/3] JDK detectado automaticamente: %%~D
        )
    )
)
if not defined JAVA_HOME (
    set "JAVA_EXE="
    for /f "delims=" %%i in ('where java 2^>nul') do if not defined JAVA_EXE set "JAVA_EXE=%%i"
    if defined JAVA_EXE (
        echo [2/3] Usando java del PATH: %JAVA_EXE%
    ) else (
        echo ERROR: No se encontro Java. Instala JDK 17 o superior y define JAVA_HOME.
        pause
        exit /b 1
    )
)

:: 3. Elegir puerto: 8080 si esta libre; si no, 8091
set "APP_PORT=8080"
netstat -ano | findstr /R ":8080 .*LISTENING" >nul 2>nul
if %errorlevel% equ 0 (
    set "APP_PORT=8091"
    echo AVISO: El puerto 8080 esta ocupado; se usara el puerto 8091.
)

echo [3/3] Iniciando aplicacion Spring Boot...
echo ========================================================
echo  Abre en tu navegador: http://localhost:%APP_PORT%
echo  Usuarios de demostracion en README.md (cambialos en produccion)
echo ========================================================

set "PORT=%APP_PORT%"
call .\mvnw.cmd spring-boot:run %*
pause
