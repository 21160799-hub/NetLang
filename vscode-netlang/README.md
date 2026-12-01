# NetLang para VS Code

Extension para archivos `.nl` (lenguaje NetLang del Proyecto Integrador de Lenguajes y Automatas II).

- **Errores en tiempo real:** mientras se escribe, el codigo se revisa con el compilador de NetLang y los errores se subrayan en rojo
  (lexicos, sintacticos, semanticos y de la ejecucion simulada). Al pasar el cursor se ve el mensaje y el codigo (E00 a E21).
- **Sugerencias:** si una palabra reservada esta mal escrita (por ejemplo `whlie`), el mensaje dice «¿Quiso decir 'while'?»
  y la bombilla (`Ctrl+.`) ofrece corregirla.
- **Colores** para palabras reservadas, tipos, cadenas, direcciones IP, numeros y comentarios.
- Barra de estado con el numero de errores del archivo.

## Requisitos
Solo Java (JDK 11 o superior) en el PATH. El compilador ya viene incluido en la extension.

## Ajustes (Archivo > Preferencias > Configuracion > NetLang)
- `netlang.javaPath`: comando o ruta de Java (por omision `java`).
- `netlang.classPath`: opcional, carpeta `out` del proyecto si se quiere usar su propia version del compilador.
- `netlang.retardoMs`: espera despues de dejar de escribir (por omision 400 ms).
