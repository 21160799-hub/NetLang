@echo off
rem Atajo para ejecutar el compilador:  netlang archivo.nl [opciones]
chcp 65001 >nul
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "%~dp0out" netlang.Main %*
