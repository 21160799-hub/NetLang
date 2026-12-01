@echo off
rem Demostracion en vivo (destino Cisco IOS). Presione una tecla para pasar al siguiente paso.
chcp 65001 >nul
cd /d "%~dp0"
set NL=java -Dfile.encoding=UTF-8 -cp out netlang.Main
echo ===== 1. PROGRAMA FUENTE =====
type examples\referencia.nl
pause
echo ===== 2. TABLA DE SIMBOLOS Y DE DIRECCIONES =====
%NL% examples\referencia.nl --simbolos --direcciones
pause
echo ===== 3. ARBOLES DE EXPRESION Y PILA SEMANTICA (linea 11) =====
%NL% examples\referencia.nl --arbol --pila=11
pause
echo ===== 4. TABLA DE CUADRUPLOS =====
%NL% examples\referencia.nl --cuad
pause
echo ===== 5. CODIGO OPTIMIZADO Y COSTOS =====
%NL% examples\referencia.nl --opt --stats
pause
echo ===== 6. SCRIPT CISCO IOS =====
%NL% examples\referencia.nl -o referencia.ios
type referencia.ios
pause
echo ===== 7. CODIGO ENSAMBLADOR X86 Y ASIGNACION DE REGISTROS =====
%NL% examples\referencia.nl --target x86 --regs -o referencia.asm
pause
echo ===== 8. GESTOR DE ERRORES =====
%NL% tests\semantic\e24_varios_errores.nl
echo.
echo Fin de la demostracion.
