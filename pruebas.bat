@echo off
rem Ejecuta la suite de pruebas (semanticas, optimizacion y generacion de codigo objeto)
chcp 65001 >nul
cd /d "%~dp0"
java -Dfile.encoding=UTF-8 -cp out netlang.Pruebas
