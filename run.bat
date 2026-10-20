@echo off
rem Compila y ejecuta el proyecto en Windows
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > out\fuentes.txt
javac --release 17 -encoding UTF-8 -d out @out\fuentes.txt
if errorlevel 1 (
    echo.
    echo Error de compilacion.
    exit /b 1
)
java -cp out estructuras.Main
