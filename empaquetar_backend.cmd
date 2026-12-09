@echo off
REM ==========================================================================
REM  BYTO - Empaqueta los dos microservicios como .jar ejecutables en release\backend.
REM  Los usa iniciar_demo.cmd cuando no hay internet (solo necesitan Java 21).
REM  Ejecutar despues de cada cambio en el codigo del backend, y hacer commit de los .jar.
REM  "mvnw package" corre antes las pruebas: si alguna falla, no se genera el .jar.
REM ==========================================================================
setlocal
set "RAIZ=%~dp0"
if not exist "%RAIZ%release\backend" mkdir "%RAIZ%release\backend"

for %%s in (usuarios inventario) do (
    echo.
    echo ===== Empaquetando %%s =====
    pushd "%RAIZ%backend\%%s"
    REM ".\" delante: algunos equipos no buscan programas en la carpeta actual.
    call .\mvnw.cmd -q package
    if errorlevel 1 (
        popd
        echo [ERROR] Fallo el empaquetado de %%s: revisa las pruebas o el codigo de arriba.
        goto :fin_error
    )
    popd
    REM Spring Boot deja el .jar ejecutable en target con la version en el nombre; se copia con un nombre fijo.
    copy /y "%RAIZ%backend\%%s\target\%%s-0.0.1-SNAPSHOT.jar" "%RAIZ%release\backend\%%s.jar" >nul
    if errorlevel 1 (
        echo [ERROR] No se pudo copiar el .jar de %%s.
        goto :fin_error
    )
    echo [OK] release\backend\%%s.jar
)
echo.
echo ===== Listo: recuerda hacer commit de release\backend =====
echo.
pause
exit /b 0

:fin_error
echo.
pause
exit /b 1
