@echo off
rem Compila y ejecuta el proyecto en Windows
setlocal EnableDelayedExpansion
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out

rem Lista de archivos para javac: cada ruta entre comillas y con "/" en vez de "\",
rem porque la carpeta del proyecto puede tener espacios (javac corta en los espacios)
(for /r src %%f in (*.java) do (
    set "archivo=%%f"
    echo "!archivo:\=/!"
)) > out\fuentes.txt

javac --release 17 -encoding UTF-8 -d out @out\fuentes.txt
if errorlevel 1 (
    echo.
    echo Error de compilacion: revisa los mensajes de arriba.
    pause
    exit /b 1
)
java -cp out estructuras.Main
if errorlevel 1 (
    echo.
    echo La aplicacion termino con un error: revisa los mensajes de arriba.
    pause
)
