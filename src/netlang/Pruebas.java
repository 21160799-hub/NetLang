package netlang;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** Corredor de pruebas que funciona igual en Windows, Linux y Mac (no necesita bash).
 *  Uso: java -cp out netlang.Pruebas        (desde la carpeta del proyecto)
 *  Comprueba: (1) errores semanticos esperados, (2) mismo resultado con -O0 y -O1,
 *  (3) que cada programa de tests/execution genere ensamblador x86 y se ejecute en la simulacion.
 *  La ejecucion real del .asm (NASM + ld) se prueba con tests/run_tests.sh en Linux/WSL. */
public class Pruebas {
    static int ok = 0, falla = 0;
    static Path tmp;

    static class Res { int rc; String out; }

    static Res correr(String... args) throws Exception { return correrConEntrada(null, args); }

    static Res correrConEntrada(String entrada, String... args) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        cmd.add("-cp"); cmd.add("out"); cmd.add("netlang.Main");
        cmd.addAll(Arrays.asList(args));
        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        pb.environment().remove("JAVA_TOOL_OPTIONS");
        Process p = pb.start();
        if (entrada != null) { try (OutputStream o = p.getOutputStream()) { o.write(entrada.getBytes("UTF-8")); } }
        else p.getOutputStream().close();
        String s = new String(p.getInputStream().readAllBytes(), "UTF-8");
        s = Arrays.stream(s.split("\\R", -1)).filter(l -> !l.startsWith("Picked up")).collect(Collectors.joining("\n"));
        Res r = new Res(); r.rc = p.waitFor(); r.out = s; return r;
    }

    static void marca(boolean b, String texto) {
        System.out.println((b ? "  [OK]    " : "  [FALLA] ") + texto);
        if (b) ok++; else falla++;
    }

    static List<Path> archivos(String dir) throws IOException {
        try (Stream<Path> s = Files.list(Paths.get(dir))) {
            return s.filter(x -> x.toString().endsWith(".nl")).sorted().collect(Collectors.toList());
        }
    }

    static String sinRuido(String s) {
        return Arrays.stream(s.split("\\R")).filter(l -> !l.contains("cuadruplos ejecutados") && !l.startsWith("OK")
                && !l.startsWith("Picked up")).collect(Collectors.joining("\n"));
    }

    public static void main(String[] a) throws Exception {
        tmp = Files.createTempDirectory("netlang");
        System.out.println("== Pruebas semanticas (tests/semantic): cada archivo debe producir los errores indicados ==");
        for (Path f : archivos("tests/semantic")) {
            String primera = Files.readAllLines(f).get(0).replace("﻿", "");
            String[] esperado = primera.replace("// ESPERADO:", "").trim().split("\\s+");
            Res r = correr(f.toString());
            boolean b = r.rc == 1;
            for (String c : esperado) if (!r.out.contains("[" + c + "]")) b = false;
            marca(b, f.getFileName() + " -> " + String.join(" ", esperado));
        }
        System.out.println("== Pruebas de codigo intermedio y optimizacion (tests/intermediate): mismo resultado con -O0 y -O1 ==");
        for (Path f : archivos("tests/intermediate")) {
            Path a0 = tmp.resolve("a.ios"), b0 = tmp.resolve("b.ios");
            Res x = correr(f.toString(), "-O0", "--ejecutar", "-o", a0.toString());
            Res y = correr(f.toString(), "-O1", "--ejecutar", "-o", b0.toString());
            boolean b = x.rc == 0 && y.rc == 0 && sinRuido(x.out.replace(a0.toString(), "X")).equals(sinRuido(y.out.replace(b0.toString(), "X")))
                    && Arrays.equals(Files.readAllBytes(a0), Files.readAllBytes(b0));
            marca(b, f.getFileName() + ": salida identica antes y despues de optimizar");
        }
        System.out.println("== Pruebas de codigo objeto (tests/execution): simulacion y generacion de ensamblador x86 ==");
        for (Path f : archivos("tests/execution")) {
            String n = f.getFileName().toString().replace(".nl", "");
            Res s0 = correr(f.toString(), "-O0", "--ejecutar", "-o", tmp.resolve("s0.ios").toString());
            Res s1 = correr(f.toString(), "-O1", "--ejecutar", "-o", tmp.resolve("s1.ios").toString());
            boolean b = s0.rc == 0 && s1.rc == 0 && sinRuido(s0.out.replace(tmp.resolve("s0.ios").toString(), "X")).equals(sinRuido(s1.out.replace(tmp.resolve("s1.ios").toString(), "X")));
            marca(b, n + ": misma ejecucion simulada con -O0 y -O1");
            for (String O : new String[]{"-O0", "-O1"}) {
                Path asm = tmp.resolve(n + ".asm");
                Res r = correr(f.toString(), "--target", "x86", O, "-o", asm.toString());
                boolean g = r.rc == 0 && Files.exists(asm) && Files.size(asm) > 0;
                marca(g, n + " " + O + ": genera ensamblador x86");
            }
        }
        System.out.println("== Pruebas del modo editor (--diag): errores que la extension de VS Code subraya en rojo ==");
        String ref = new String(Files.readAllBytes(Paths.get("examples/referencia.nl")), "UTF-8");
        marca(correrConEntrada(ref, "--diag").out.trim().isEmpty(), "programa correcto: sin errores subrayados");
        Res d = correrConEntrada("switch S {\n    whlie (true) {\n    }\n}\n", "--diag");
        marca(d.out.startsWith("2\t5\t5\tE21") && d.out.contains("¿Quiso decir 'while'?"), "palabra reservada mal escrita: sugiere 'while'");
        d = correrConEntrada("vlan A id 10 name \"a\"\nvlan B id 20 name \"b\";\n", "--diag");
        marca(d.out.startsWith("1\t") && d.out.contains("se esperaba ';'"), "falta el punto y coma: se marca en la linea correcta");
        d = correrConEntrada("swich A {\n}\nvlan B id 20 name \"b\"\nswitch C {\n    port 1 acess B;\n}\n", "--diag");
        marca(d.out.trim().split("\n").length >= 3, "varios errores de sintaxis se informan a la vez");
        d = correrConEntrada("switch S {\n    q = 5;\n}\n", "--diag");
        marca(d.out.contains("E01") && d.out.startsWith("2\t5\t1"), "error semantico (variable no declarada) con linea y columna");
        d = correrConEntrada("switch S {\n    warn \"hola;\n}\n", "--diag");
        marca(d.out.contains("E00") && d.out.contains("cadena sin cerrar"), "cadena sin cerrar");
        System.out.println();
        System.out.println("Resultado: " + ok + " correctas, " + falla + " con falla");
        System.out.println("(La ejecucion real del .asm requiere NASM y ld: use tests/run_tests.sh en Linux o WSL.)");
        System.exit(falla == 0 ? 0 : 1);
    }
}
