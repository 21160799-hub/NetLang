package netlang;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Interfaz de linea de comandos del compilador NetLang. */
public class Main {
    static final String AYUDA =
        "NetLang - compilador de configuracion de redes\n"
      + "Uso:  java -cp out netlang.Main <archivo.nl> [opciones]\n"
      + "      java -cp out netlang.Main --notacion <infija|prefija|postfija> \"<expresion>\"\n\n"
      + "Opciones:\n"
      + "  --target ios|x86     Destino: script Cisco IOS (por omision) o ensamblador x86 (NASM, 32 bits)\n"
      + "  -O0 | -O1            Sin optimizar / optimizar (por omision -O1)\n"
      + "  -o <archivo>         Archivo de salida (por omision <nombre>.ios o <nombre>.asm junto al fuente)\n"
      + "  --tokens             Muestra la lista de tokens\n"
      + "  --simbolos           Muestra la tabla de simbolos\n"
      + "  --direcciones        Muestra la tabla de direcciones\n"
      + "  --arbol[=N]          Dibuja los arboles de expresion (solo la linea N si se indica)\n"
      + "  --pila[=N]           Muestra la traza de la pila semantica (solo la linea N si se indica)\n"
      + "  --cuad               Muestra los cuadruplos sin optimizar\n"
      + "  --opt                Muestra los cuadruplos optimizados\n"
      + "  --tripletas          Muestra la representacion en tripletas (del codigo optimizado si hay -O1)\n"
      + "  --stats              Compara costos antes/despues de optimizar\n"
      + "  --regs               Muestra la asignacion de registros (solo con --target x86)\n"
      + "  --ejecutar           Ejecuta el codigo intermedio y muestra los mensajes warn/show\n"
      + "  --tsv                Tablas separadas por tabuladores (para generar documentacion)\n"
      + "  --diag [archivo]     Modo editor: lee el codigo de la entrada estandar (o del archivo) y escribe un diagnostico por linea\n"
      + "                       (linea, columna, longitud, codigo, fase, mensaje separados por tabulador). Lo usa la extension de VS Code.\n"
      + "  -h, --help           Esta ayuda\n"
      + "Codigos de salida: 0 = correcto, 1 = errores en el programa fuente, 2 = uso incorrecto.\n";

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        System.setOut(out); System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, "UTF-8"));
        if (args.length == 0 || args[0].equals("-h") || args[0].equals("--help")) { System.out.print(AYUDA); System.exit(args.length == 0 ? 2 : 0); }
        if (args[0].equals("--notacion")) { notacion(args); return; }
        if (args[0].equals("--diag")) { diagnosticos(args); return; }

        String archivo = null, target = "ios", salida = null; boolean opt = true;
        Set<String> ver = new LinkedHashSet<>(); int linArbol = -1, linPila = -1;
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (a.equals("--target")) target = args[++i];
            else if (a.equals("-O0")) opt = false; else if (a.equals("-O1")) opt = true;
            else if (a.equals("-o")) salida = args[++i];
            else if (a.startsWith("--arbol")) { ver.add("arbol"); if (a.contains("=")) linArbol = Integer.parseInt(a.substring(a.indexOf('=') + 1)); }
            else if (a.startsWith("--pila")) { ver.add("pila"); if (a.contains("=")) linPila = Integer.parseInt(a.substring(a.indexOf('=') + 1)); }
            else if (a.equals("--tsv")) Unidad.TSV = true;
            else if (a.startsWith("--")) ver.add(a.substring(2));
            else archivo = a;
        }
        if (archivo == null || !(target.equals("ios") || target.equals("x86"))) { System.err.print(AYUDA); System.exit(2); }

        byte[] crudo = Files.readAllBytes(Paths.get(archivo));
        String src;
        if (crudo.length >= 2 && (crudo[0] & 0xFF) == 0xFF && (crudo[1] & 0xFF) == 0xFE) src = new String(crudo, "UTF-16LE");      // Notepad/PowerShell (UTF-16)
        else if (crudo.length >= 2 && (crudo[0] & 0xFF) == 0xFE && (crudo[1] & 0xFF) == 0xFF) src = new String(crudo, "UTF-16BE");
        else src = new String(crudo, "UTF-8");
        if (src.startsWith("\uFEFF")) src = src.substring(1);                                                                      // quita la marca BOM de Windows
        String[] fuente = src.split("\n", -1);
        Errores err = new Errores();
        List<Lexer.Token> toks = new Lexer(src, err).tokens();
        if (ver.contains("tokens")) System.out.println("=== TOKENS ===\n" + Reportes.tokens(toks));
        Nodo ast;
        try { ast = new Parser(toks).programa(); }
        catch (Parser.SintaxisError e) { err.add(Errores.SINT, "sintactico", e.line, e.col, e.getMessage()); ast = null; }
        Semantico sem = new Semantico(err);
        if (ast != null) sem.analizar(ast);
        if (ver.contains("simbolos")) System.out.println("=== TABLA DE SIMBOLOS ===\n" + Reportes.simbolos(sem.ts));
        if (ver.contains("direcciones")) System.out.println("=== TABLA DE DIRECCIONES ===\n" + Reportes.direcciones(sem.ts));
        if (ast != null && ver.contains("arbol")) System.out.println("=== ARBOLES DE EXPRESION ===\n" + Reportes.arboles(ast, fuente, linArbol));
        if (err.hay()) {
            System.out.println("=== ERRORES (" + err.cuantos() + ") ===\n" + Reportes.errores(err));
            System.exit(1);
        }

        GenIR gen = new GenIR(sem.ts);
        Programa p = gen.generar(ast);
        if (ver.contains("pila")) System.out.println("=== PILA SEMANTICA ===" + Reportes.pila(gen.traza, fuente, linPila));
        if (ver.contains("cuad")) for (Unidad u : p.unidades) System.out.println("=== CUADRUPLOS: " + u.nombre + " (sin optimizar) ===\n" + u.tabla());
        Optimizador op = new Optimizador();
        Programa f = opt ? op.optimizar(p) : p;
        if (ver.contains("opt") && opt) for (Unidad u : f.unidades) System.out.println("=== CUADRUPLOS: " + u.nombre + " (optimizados) ===\n" + u.tabla());
        if (ver.contains("tripletas")) for (Unidad u : f.unidades) System.out.println("=== TRIPLETAS: " + u.nombre + " ===\n" + Reportes.tripletas(u));
        if (ver.contains("stats")) System.out.println("=== COSTOS: antes vs despues de optimizar ===\n" + Reportes.costos(p, opt ? f : op.optimizar(p), op.aplicadas));

        String base = archivo.replaceAll("\\.[^./\\\\]*$", "");
        if (ver.contains("ejecutar")) {
            Errores e2 = new Errores(); VM vm = new VM(f, e2); vm.ejecutar();
            System.out.println("=== EJECUCION SIMULADA ===");
            for (String s : vm.salida) System.out.println(s);
            System.out.println("(" + vm.ejecutadas + " cuadruplos ejecutados, " + vm.llamadas + " llamadas, profundidad maxima " + vm.profMax + ")");
            if (e2.hay()) { System.out.print(Reportes.errores(e2)); System.exit(1); }
        }
        if (target.equals("ios")) {
            Errores e2 = new Errores(); VM vm = new VM(f, e2); vm.ejecutar();
            if (e2.hay()) { System.out.println("=== ERRORES (" + e2.cuantos() + ") ===\n" + Reportes.errores(e2)); System.exit(1); }
            String ios = GenIOS.generar(vm);
            Files.write(Paths.get(salida != null ? salida : base + ".ios"), ios.getBytes("UTF-8"));
            System.out.println("OK: script IOS escrito en " + (salida != null ? salida : base + ".ios") + " (" + ios.split("\n").length + " lineas)");
        } else {
            try {
                GenX86 g = new GenX86(f);
                String asm = g.generar();
                Files.write(Paths.get(salida != null ? salida : base + ".asm"), asm.getBytes("UTF-8"));
                if (ver.contains("regs")) { System.out.println("=== ASIGNACION DE REGISTROS (barrido lineal; pool: ECX, ESI, EDI) ===");
                    for (Map.Entry<String, List<String>> e : g.asignacion.entrySet()) { System.out.println("Rutina " + e.getKey() + "  (marco de pila: " + g.marco.get(e.getKey()) + " bytes)");
                        for (String s : e.getValue()) System.out.println("   " + s); } }
                System.out.println("OK: ensamblador escrito en " + (salida != null ? salida : base + ".asm"));
                System.out.println("    nasm -f elf32 " + (salida != null ? salida : base + ".asm") + " -o prog.o && ld -m elf_i386 prog.o -o prog && ./prog");
            } catch (GenX86.Unsoportado ex) { System.out.println("Error de generacion: " + ex.getMessage()); System.exit(1); }
        }
    }

    /** Modo editor (--diag): analiza el codigo y escribe todos los errores encontrados, uno por linea. */
    private static void diagnosticos(String[] a) throws Exception {
        byte[] crudo = a.length > 1 ? Files.readAllBytes(Paths.get(a[1])) : System.in.readAllBytes();
        String src;
        if (crudo.length >= 2 && (crudo[0] & 0xFF) == 0xFF && (crudo[1] & 0xFF) == 0xFE) src = new String(crudo, "UTF-16LE");
        else if (crudo.length >= 2 && (crudo[0] & 0xFF) == 0xFE && (crudo[1] & 0xFF) == 0xFF) src = new String(crudo, "UTF-16BE");
        else src = new String(crudo, "UTF-8");
        if (src.startsWith("\uFEFF")) src = src.substring(1);
        Errores err = new Errores();
        List<Lexer.Token> toks = new Lexer(src, err).tokens();
        List<Parser.SintaxisError> sint = new ArrayList<>();
        Nodo ast = null;
        try { ast = new Parser(toks, sint).programa(); }
        catch (Parser.SintaxisError e) { sint.add(e); }
        for (Parser.SintaxisError e : sint) err.add(Errores.SINT, "sintactico", e.line, e.col, e.getMessage());
        if (sint.isEmpty() && ast != null) {                       // sin errores de sintaxis: se revisa la semantica
            Semantico sem = new Semantico(err);
            sem.analizar(ast);
            if (!err.hay()) {                                      // y por ultimo la ejecucion simulada (puertos, ciclos infinitos)
                try {
                    GenIR gen = new GenIR(sem.ts);
                    Programa p = gen.generar(ast);
                    new VM(p, err).ejecutar();
                } catch (RuntimeException ex) { /* no se reporta: el editor solo muestra errores del programa */ }
            }
        }
        // un ';' que falta justo despues de una cadena sin cerrar es consecuencia de ese error: no se repite
        Set<Integer> lineasCadena = new HashSet<>();
        for (Errores.Error e : err.todos()) if (e.codigo.equals(Errores.LEX) && e.mensaje.startsWith("cadena sin cerrar")) lineasCadena.add(e.linea);
        err.todos().removeIf(e -> e.codigo.equals(Errores.SINT) && lineasCadena.contains(e.linea) && e.mensaje.startsWith("se esperaba ';'"));
        Map<String, Integer> largo = new HashMap<>();
        for (Lexer.Token t : toks) largo.put(t.line + ":" + t.col, t.len());
        List<Errores.Error> lista = new ArrayList<>(err.todos());
        lista.sort(Comparator.comparingInt((Errores.Error e) -> e.linea).thenComparingInt(e -> e.col));
        Set<String> vistos = new HashSet<>();
        StringBuilder sb = new StringBuilder();
        for (Errores.Error e : lista) {
            Integer len = largo.get(e.linea + ":" + e.col);
            String fila = e.linea + "\t" + e.col + "\t" + (len != null ? len : 0) + "\t" + e.codigo + "\t" + e.fase + "\t" + e.mensaje.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
            if (vistos.add(fila)) sb.append(fila).append('\n');
        }
        System.out.print(sb);
        System.out.flush();
    }

    private static void notacion(String[] a) {
        if (a.length < 3) { System.err.print(AYUDA); System.exit(2); }
        Nodo n;
        try {
            switch (a[1]) {
                case "infija": n = Notaciones.desdeInfija(a[2]); break;
                case "prefija": n = Notaciones.desdePrefija(a[2]); break;
                case "postfija": n = Notaciones.desdePostfija(a[2]); break;
                default: System.err.print(AYUDA); System.exit(2); return;
            }
        } catch (RuntimeException e) { System.out.println("Error: " + e.getMessage()); System.exit(1); return; }
        System.out.println("Infija   : " + Notaciones.infija(n));
        System.out.println("Prefija  : " + Notaciones.prefija(n));
        System.out.println("Postfija : " + Notaciones.postfija(n));
        if (a[1].equals("infija")) System.out.println("Patio de maniobras (verificacion): " + Notaciones.patioDeManiobras(a[2]));
        System.out.println("Arbol:\n" + Dibujo.arbol(n));
    }
}
