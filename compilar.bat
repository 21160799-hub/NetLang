@echo off
rem Compila NetLang en Windows. Requiere JDK 17 o superior (java y javac en el PATH).
rem Funciona aunque la ruta de la carpeta tenga espacios.
chcp 65001 >nul
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo ERROR: no se encontro javac. Instale el JDK 21 de adoptium.net y marque Add to PATH.
  exit /b 1
)
if not exist out mkdir out
if exist fuentes.txt del fuentes.txt
for %%f in (src\netlang\*.java) do echo src/netlang/%%~nxf>> fuentes.txt
javac -encoding UTF-8 -d out @fuentes.txt
if errorlevel 1 (
  del fuentes.txt
  echo ERROR al compilar.
  exit /b 1
)
del fuentes.txt
echo Compilacion correcta. Use: netlang examples\referencia.nl
