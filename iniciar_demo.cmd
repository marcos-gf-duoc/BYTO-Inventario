@echo off
REM ==========================================================================
REM  BYTO - Prepara la demostracion en un computador con Windows.
REM  1. Revisa que haya Java 21 o superior.
REM  2. Enciende los microservicios de usuarios (8081) e inventario (8082), cada
REM     uno en su ventana, y espera a que respondan. Si ya estaban encendidos,
REM     no los vuelve a encender.
REM  3. Comprueba que inventario se comunica con usuarios.
REM  4. Redirige los puertos 8081 y 8082 de cada telefono o emulador conectado
REM     por USB (adb reverse) y comprueba que quedaron activos.
REM  Uso: doble clic en este archivo, o ".\iniciar_demo.cmd" desde la raiz del proyecto.
REM ==========================================================================
setlocal EnableDelayedExpansion
set "RAIZ=%~dp0"
cd /d "%RAIZ%"
REM La salida de cada comando se guarda en un archivo temporal y se lee despues:
REM "for /f" con rutas entre comillas (por ejemplo "C:\Program Files\...") falla en cmd.
set "TMP_BYTO=%TEMP%\byto_demo.txt"

echo.
echo ===== BYTO: preparar la demostracion =====
echo.

REM ---------- 1. Java ----------
REM mvnw usa JAVA_HOME si existe; si no, el java del PATH. Se revisa el mismo que usara.
set "JAVA_CMD=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
"%JAVA_CMD%" -version >nul 2>nul
if errorlevel 1 (
    echo [ERROR] No se encontro Java. Instala el JDK 21 o superior y vuelve a ejecutar.
    goto :fin_error
)
REM La primera linea es, por ejemplo: openjdk version "21.0.2" 2024-01-16
"%JAVA_CMD%" -version 2> "%TMP_BYTO%"
set "VERSION_JAVA="
for /f "usebackq tokens=3" %%v in ("%TMP_BYTO%") do if not defined VERSION_JAVA set "VERSION_JAVA=%%~v"
for /f "delims=." %%m in ("!VERSION_JAVA!") do set "JAVA_MAYOR=%%m"
if !JAVA_MAYOR! LSS 21 (
    echo [ERROR] Java !VERSION_JAVA! encontrado: el backend necesita Java 21 o superior.
    echo         Revisa la variable JAVA_HOME o instala el JDK 21.
    goto :fin_error
)
echo [OK] Java !VERSION_JAVA!

REM ---------- 2. Microservicios ----------
call :encender usuarios 8081
if errorlevel 1 goto :fin_error
call :encender inventario 8082
if errorlevel 1 goto :fin_error

REM ---------- 3. Inventario se comunica con usuarios ----------
REM Con un token inventado, inventario le pregunta a usuarios: 401 = se comunican; 503 = no.
set "CODIGO=000"
curl -s -o nul -m 10 -w "%%{http_code}" -H "Authorization: Bearer prueba-de-conexion" http://127.0.0.1:8082/api/v1/productos > "%TMP_BYTO%"
set /p CODIGO=<"%TMP_BYTO%"
if not "!CODIGO!"=="401" (
    echo [ERROR] Inventario respondio !CODIGO! al validar un token: no logra comunicarse con usuarios.
    goto :fin_error
)
echo [OK] Inventario se comunica con usuarios.

REM ---------- 4. Telefono o emulador ----------
set "ADB=adb"
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if defined ANDROID_HOME if exist "%ANDROID_HOME%\platform-tools\adb.exe" set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
"%ADB%" version >nul 2>nul
if errorlevel 1 (
    echo [ERROR] No se encontro adb. Instala Android Studio o define la variable ANDROID_HOME.
    goto :fin_error
)
"%ADB%" start-server >nul 2>nul
set "CONECTADOS=0"
set "PROBLEMAS=0"
"%ADB%" devices > "%TMP_BYTO%"
for /f "usebackq skip=1 tokens=1,2" %%a in ("%TMP_BYTO%") do (
    if "%%b"=="device" call :conectar %%a
    if "%%b"=="unauthorized" (
        echo [ERROR] El dispositivo %%a no autorizo la depuracion USB: acepta el aviso en su pantalla.
        set /a PROBLEMAS+=1
    )
)
if !CONECTADOS!==0 (
    echo [ERROR] No hay ningun telefono o emulador listo. Conectalo por USB con la depuracion USB activa.
    goto :fin_error
)
if not !PROBLEMAS!==0 goto :fin_error

echo.
echo ===== Todo listo =====
echo Abre BYTO en el telefono, o presiona Run en Android Studio.
echo Si desconectas el cable del telefono, vuelve a ejecutar este archivo.
echo Las ventanas de los microservicios deben quedar abiertas durante la demostracion.
echo.
pause
exit /b 0

:fin_error
echo.
echo ===== La preparacion no termino: revisa el mensaje [ERROR] de arriba =====
echo.
pause
exit /b 1

REM ---------- Subrutinas ----------

REM Enciende el microservicio %1 (carpeta backend\%1) si su puerto %2 no responde.
:encender
call :responde %2
if not errorlevel 1 (
    echo [OK] El microservicio de %1 ya estaba encendido ^(puerto %2^).
    exit /b 0
)
echo Encendiendo el microservicio de %1 ^(puerto %2^) en una ventana nueva...
REM ".\" delante: algunos equipos (politica NoDefaultCurrentDirectoryInExePath) no buscan
REM programas en la carpeta actual si no se indica.
start "BYTO %1 - puerto %2" /d "%RAIZ%backend\%1" cmd /k .\mvnw.cmd spring-boot:run
REM Espera hasta 5 minutos: la primera vez Maven descarga las dependencias.
for /l %%i in (1,1,150) do (
    ping -n 3 127.0.0.1 >nul
    call :responde %2
    if not errorlevel 1 (
        echo [OK] El microservicio de %1 responde ^(puerto %2^).
        exit /b 0
    )
)
echo [ERROR] El microservicio de %1 no respondio en 5 minutos. Revisa su ventana:
echo         puede faltar internet para descargar dependencias o el puerto %2 estar ocupado.
exit /b 1

REM Devuelve 0 si algo responde por HTTP en el puerto %1 de este computador.
:responde
set "CODIGO=000"
curl -s -o nul -m 3 -w "%%{http_code}" http://127.0.0.1:%1/api/v1/sesion > "%TMP_BYTO%"
set /p CODIGO=<"%TMP_BYTO%"
if "!CODIGO!"=="000" exit /b 1
exit /b 0

REM Redirige los puertos del dispositivo %1 y comprueba que quedaron activos.
:conectar
"%ADB%" -s %1 reverse tcp:8081 tcp:8081 >nul
"%ADB%" -s %1 reverse tcp:8082 tcp:8082 >nul
"%ADB%" -s %1 reverse --list > "%TMP_BYTO%"
findstr /c:"tcp:8081 tcp:8081" "%TMP_BYTO%" >nul || goto :conectar_error
findstr /c:"tcp:8082 tcp:8082" "%TMP_BYTO%" >nul || goto :conectar_error
echo [OK] Puertos 8081 y 8082 redirigidos en el dispositivo %1.
set /a CONECTADOS+=1
exit /b 0
:conectar_error
echo [ERROR] No se pudieron redirigir los puertos en el dispositivo %1.
set /a PROBLEMAS+=1
set /a CONECTADOS+=1
exit /b 1
