# NetLang — compilador de configuración de redes

Proyecto Integrador, Lenguajes y Autómatas II (ITO). Traduce programas `.nl` (VLANs, switches, puertos, funciones)
a un script Cisco IOS o a ensamblador x86 (NASM, 32 bits).

## Compilar y probar
    javac -d out src/netlang/*.java
    java -cp out netlang.Main examples/referencia.nl           # genera examples/referencia.ios
    java -cp out netlang.Main --help                           # todas las opciones
    bash tests/run_tests.sh                                    # suite completa (requiere nasm y ld)

## Carpetas
- `src/netlang/` código fuente (Lexer, Parser, Semantico, GenIR, Optimizador, VM, GenIOS, GenX86, Main)
- `tests/semantic/`, `tests/intermediate/`, `tests/execution/` suite de pruebas (`.nl`)
- `examples/referencia.nl` programa de referencia de la documentación
- `NetLang.g4` gramática formal (referencia ANTLR4)

## Uso en Windows

1. Instalar el JDK 21 (https://adoptium.net, marcar "Add to PATH") y abrir `cmd` o PowerShell en la carpeta del proyecto.
2. `compilar.bat` compila el compilador.
3. `netlang examples\referencia.nl` genera `examples\referencia.ios` (script Cisco IOS). Opciones: `--cuad --opt --stats --simbolos --arbol --pila=11 --target x86 --regs`.
4. `demo.bat` ejecuta la demostración paso a paso y `pruebas.bat` la suite de pruebas (no necesita bash ni NASM).
5. El ejecutable x86 es de 32 bits para Linux. Para ensamblarlo y correrlo en Windows se usa WSL:
   `wsl --install -d Ubuntu`, luego dentro de Ubuntu `sudo apt install -y default-jdk nasm binutils` y
   `bash demo_wsl.sh tests/execution/fibonacci.nl` (desde `/mnt/c/.../netlang`).
6. La carpeta `evidencia/` contiene salidas ya generadas (IOS, .asm y resultados de los ejecutables x86) por si no se puede usar WSL en la presentación.

## Uso en Visual Studio Code

1. Instalar el JDK 21 y VS Code con la extensión "Extension Pack for Java" (Microsoft).
2. Abrir la carpeta `netlang` (Archivo > Abrir carpeta). La carpeta `.vscode` ya trae la configuración.
3. `Ctrl+Shift+B` compila. `Ctrl+Shift+P` > "Tasks: Run Task" ofrece: ejecutar el archivo `.nl` abierto, generar su script IOS, la demostración completa y las pruebas.
4. `F5` ejecuta el compilador con el programa de referencia (menú Run and Debug); también se pueden poner puntos de interrupción en `src/netlang/*.java`.
5. Para el ensamblador x86 en Windows: extensión "WSL" y "Reopen in WSL"; luego, en la terminal de VS Code, `bash demo_wsl.sh`.

## Errores en tiempo real en VS Code (subrayado rojo)

La carpeta `vscode-netlang/` contiene una extension para archivos `.nl` y el instalador `netlang-vscode-1.0.0.vsix`.

1. En VS Code: Extensiones (`Ctrl+Shift+X`) > menu `...` > **Install from VSIX...** > elegir `netlang-vscode-1.0.0.vsix`.
   (Si trabaja en una ventana de WSL, hagalo desde esa misma ventana.)
2. Abrir cualquier `.nl`: los errores se subrayan en rojo mientras se escribe, con sugerencias («¿Quiso decir 'while'?»)
   y correccion rapida con `Ctrl+.`. Solo requiere Java en el PATH (el compilador ya viene incluido).
3. Por dentro usa `java -cp out netlang.Main --diag` (lee el codigo de la entrada estandar y escribe un error por linea).
