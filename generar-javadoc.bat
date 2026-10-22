@echo off
rem Genera la documentacion del codigo (Javadoc) en docs\javadoc.
rem Para verla, abrir docs\javadoc\index.html en el navegador.
cd /d "%~dp0"
if exist docs\javadoc rmdir /s /q docs\javadoc
javadoc -quiet -encoding UTF-8 -docencoding UTF-8 -charset UTF-8 ^
    -windowtitle "Simulador de Aerolinea" ^
    -doctitle "Simulador de Aerol&iacute;nea: documentaci&oacute;n del c&oacute;digo" ^
    -d docs\javadoc -sourcepath src -subpackages estructuras
if errorlevel 1 (
    echo.
    echo Error generando la documentacion.
    exit /b 1
)
echo Listo: abre docs\javadoc\index.html
