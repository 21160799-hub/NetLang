package netlang;

import java.util.*;

/** Reportes de depuracion y evidencia: tokens, tablas, arboles, pila semantica, tripletas y costos. */
public class Reportes {
    private static String f(String fmtTexto, String fmtTsv, Object... a) { return String.format(Unidad.TSV ? fmtTsv : fmtTexto, a); }
    public static String tokens(List<Lexer.Token> toks) {
        StringBuilder sb = new StringBuilder(String.format("%-6s %-5s %-8s %s%n", "Linea", "Col", "Tipo", "Lexema"));
        for (Lexer.Token t : toks) sb.append(String.format("%-6d %-5d %-8s %s%n", t.line, t.col, t.t, t.s));
        return sb.toString();
    }

    public static String simbolos(TablaSimbolos ts) {
        StringBuilder sb = new StringBuilder(f("%-14s %-9s %-7s %-16s %-6s %-11s %s%n", "%s\t%s\t%s\t%s\t%s\t%s\t%s%n", "Nombre", "Categoria", "Tipo", "Ambito", "Linea", "Direccion", "Detalle"));
        for (Simbolo s : ts.todos) {
            String det = "";
            if (s.cat == Simbolo.Cat.VLAN) det = "id=" + s.idVlan + ", nombre=" + (s.nombreVlan == null ? "?" : "\"" + s.nombreVlan + "\"");
            if (s.cat == Simbolo.Cat.FUNC) det = s.tipo + "(" + String.join(", ", s.params.stream().map(Tipo::toString).toArray(String[]::new)) + ")";
            String tipo = s.cat == Simbolo.Cat.FUNC ? "func" : s.cat == Simbolo.Cat.SWITCH ? "-" : s.tipo.toString();
            sb.append(f("%-14s %-9s %-7s %-16s %-6d %-11s %s%n", "%s\t%s\t%s\t%s\t%d\t%s\t%s%n", s.irName.equals(s.nombre) ? s.nombre : s.nombre + " (" + s.irName + ")",
                s.cat.toString().toLowerCase(), tipo, s.ambito, s.linea, s.dir, det));
        }
        return sb.toString();
    }

    public static String direcciones(TablaSimbolos ts) {
        StringBuilder sb = new StringBuilder(f("%-16s %-11s %-5s %-14s %s%n", "%s\t%s\t%s\t%s\t%s%n", "Segmento", "Direccion", "Bytes", "Simbolo", "Ambito"));
        for (Simbolo s : ts.todos) {
            if (s.cat == Simbolo.Cat.SWITCH) continue;
            String seg = s.estatico ? ".data" : s.cat == Simbolo.Cat.FUNC ? ".text" : "pila (marco)";
            String dir = s.estatico ? "+" + s.dir.substring(".data+".length()) : s.dir;
            sb.append(f("%-16s %-11s %-5s %-14s %s%n", "%s\t%s\t%s\t%s\t%s%n", seg, dir, s.cat == Simbolo.Cat.FUNC ? "-" : String.valueOf(s.tam), s.irName, s.ambito));
        }
        sb.append("Segmento .data: ").append(ts.tamDatos()).append(" bytes (variables globales, locales de switch y registros de VLAN)\n");
        return sb.toString();
    }

    public static String errores(Errores err) {
        StringBuilder sb = new StringBuilder();
        for (Errores.Error e : err.todos()) sb.append(e).append("\n");
        return sb.toString();
    }

    // ---------------- arboles de expresion ----------------
    public static String arboles(Nodo prog, String[] fuente, int soloLinea) {
        StringBuilder sb = new StringBuilder();
        recorrer(prog, fuente, soloLinea, sb);
        return sb.toString();
    }
    private static void recorrer(Nodo n, String[] fuente, int soloLinea, StringBuilder sb) {
        if (Dibujo.esExpr(n)) return;
        boolean exprHijo = false;
        for (Nodo h : n.h) if (Dibujo.esExpr(h) && !n.k.equals("ADDR")) { exprHijo = true; }
        if (exprHijo && !n.k.equals("PORT_T") && (soloLinea < 0 || soloLinea == n.line)) {
            boolean algo = false;
            for (Nodo h : n.h) if (Dibujo.esExpr(h) && (soloLinea >= 0 || !h.h.isEmpty())) algo = true;
            if (algo) {
                sb.append("Linea ").append(n.line).append(": ").append(n.line - 1 < fuente.length ? fuente[n.line - 1].trim() : "").append("\n");
                for (Nodo h : n.h) if (Dibujo.esExpr(h) && (soloLinea >= 0 || !h.h.isEmpty())) {
                    sb.append("  Expresion: ").append(Notaciones.infija(h)).append("   | postfija: ").append(Notaciones.postfija(h)).append("\n");
                    for (String l : Dibujo.arbol(h).split("\n")) sb.append("    ").append(l).append("\n");
                }
                sb.append("\n");
            }
        }
        for (Nodo h : n.h) recorrer(h, fuente, soloLinea, sb);
    }

    // ---------------- pila semantica ----------------
    public static String pila(List<GenIR.PasoPila> traza, String[] fuente, int soloLinea) {
        StringBuilder sb = new StringBuilder(); int ult = -1;
        for (GenIR.PasoPila p : traza) {
            if (soloLinea >= 0 && p.linea != soloLinea) continue;
            if (p.linea != ult) { sb.append("\nLinea ").append(p.linea).append(": ").append(p.linea - 1 < fuente.length ? fuente[p.linea - 1].trim() : "").append("\n");
                sb.append(f("  %-3s %-56s %s%n", "%s\t%s\t%s%n", "Paso", "Accion", "Pila semantica (base -> tope)")); ult = p.linea; }
            sb.append(f("  %-3d %-56s %s%n", "%d\t%s\t%s%n", pasoDe(traza, p, soloLinea), p.accion, p.pila));
        }
        return sb.toString();
    }
    private static int pasoDe(List<GenIR.PasoPila> t, GenIR.PasoPila p, int soloLinea) {
        int k = 0; for (GenIR.PasoPila x : t) { if (x.linea == p.linea) k++; if (x == p) return k; } return k;
    }

    // ---------------- tripletas ----------------
    public static String tripletas(Unidad u) {
        u.finalizar(); List<Cuad> q = u.plano;
        List<String[]> tri = new ArrayList<>(); int[] primero = new int[q.size() + 1]; Map<String, String> ref = new HashMap<>();
        List<int[]> parches = new ArrayList<>();   // [indice de triple, indice de cuadruplo destino]
        for (int i = 0; i < q.size(); i++) {
            Cuad c = q.get(i); primero[i] = tri.size() + 1;
            String a1 = ref.getOrDefault(c.a1, c.a1), a2 = ref.getOrDefault(c.a2, c.a2);
            switch (c.op) {
                case "jmp": tri.add(new String[]{"jmp", "", "?"}); parches.add(new int[]{tri.size() - 1, c.dest}); break;
                case "jpF": tri.add(new String[]{"jpF", a1, "?"}); parches.add(new int[]{tri.size() - 1, c.dest}); break;
                case "=":
                    if (Cuad.esTemp(c.r)) ref.put(c.r, a1); else tri.add(new String[]{"=", c.r, a1});
                    break;
                case "vlan": tri.add(new String[]{"vlan", c.r, a1}); tri.add(new String[]{"nombre", c.r, a2}); break;
                case "addr": tri.add(new String[]{"addr", c.a1, c.a2 + "/" + c.r}); break;
                case "call": tri.add(new String[]{"call", c.a1, c.a2}); ref.put(c.r, "(" + tri.size() + ")"); break;
                default:
                    if (c.r.isEmpty() || c.op.equals("portA") || c.op.equals("portT")) { tri.add(new String[]{c.op, a1, a2}); break; }
                    tri.add(new String[]{c.op, a1, a2});
                    if (Cuad.esTemp(c.r)) ref.put(c.r, "(" + tri.size() + ")");
                    else tri.add(new String[]{"=", c.r, "(" + tri.size() + ")"});
            }
        }
        primero[q.size()] = tri.size() + 1;
        for (int[] p : parches) tri.get(p[0])[2] = String.valueOf(primero[p[1]]);
        StringBuilder sb = new StringBuilder(f("%-4s %-7s %-22s %s%n", "%s\t%s\t%s\t%s%n", "N", "Op", "Arg1", "Arg2"));
        for (int i = 0; i < tri.size(); i++) sb.append(f("%-4d %-7s %-22s %s%n", "%d\t%s\t%s\t%s%n", i + 1, tri.get(i)[0], tri.get(i)[1].isEmpty() ? "-" : tri.get(i)[1], tri.get(i)[2].isEmpty() ? "-" : tri.get(i)[2]));
        return sb.toString();
    }

    // ---------------- analisis de costos ----------------
    public static class Medida { long estaticos, ejecutados, temporales, variables, instrAsm = -1, derrames = -1, bytesMarco = -1; int profMax, regs; }

    public static Medida medir(Programa p, boolean conAsm) {
        Medida m = new Medida();
        Set<String> temps = new HashSet<>(), vars = new HashSet<>();
        for (Unidad u : p.unidades) {
            u.finalizar(); m.estaticos += u.plano.size();
            for (Cuad c : u.plano) { List<String> ns = new ArrayList<>(c.usos()); if (c.def() != null) ns.add(c.def());
                for (String n : ns) { String k = u.nombre + ":" + n; if (Cuad.esTemp(n)) temps.add(k); else vars.add(n); } }
        }
        m.temporales = temps.size(); m.variables = vars.size();
        Errores e = new Errores(); VM vm = new VM(p, e); vm.ejecutar();
        m.ejecutados = vm.ejecutadas; m.profMax = vm.profMax;
        if (conAsm) {
            try {
                GenX86 g = new GenX86(p.copia()); String asm = g.generar();
                long n = 0; boolean enRuntime = false;
                for (String l : asm.split("\n")) { if (l.startsWith("; ================= rutinas")) enRuntime = true; if (!enRuntime && l.startsWith("    ") && !l.trim().startsWith(";")) n++; }
                m.instrAsm = n; m.derrames = g.derrames;
                long b = 0; for (int v : g.marco.values()) b += v; m.bytesMarco = b;
            } catch (GenX86.Unsoportado ex) { /* sin dato */ }
        }
        return m;
    }

    private static String mejora(long a, long b) { return a == 0 ? "-" : String.format("%.0f%%", 100.0 * (a - b) / a); }

    public static String costos(Programa antes, Programa despues, Map<String, Integer> aplicadas) {
        Medida a = medir(antes, true), d = medir(despues, true);
        StringBuilder sb = new StringBuilder();
        sb.append(f("%-46s %12s %12s %8s%n", "%s\t%s\t%s\t%s%n", "Metrica", "Sin optimizar", "Optimizado", "Mejora"));
        fila(sb, "Cuadruplos (tamano del codigo intermedio)", a.estaticos, d.estaticos);
        fila(sb, "Cuadruplos ejecutados (tiempo de ejecucion)", a.ejecutados, d.ejecutados);
        fila(sb, "Temporales distintos (memoria de trabajo)", a.temporales, d.temporales);
        fila(sb, "Variables de usuario referenciadas", a.variables, d.variables);
        if (a.instrAsm >= 0 && d.instrAsm >= 0) {
            fila(sb, "Instrucciones x86 generadas", a.instrAsm, d.instrAsm);
            fila(sb, "Temporales derramados a la pila (spill)", a.derrames, d.derrames);
            fila(sb, "Bytes de marcos de pila (suma por rutina)", a.bytesMarco, d.bytesMarco);
        }
        sb.append(f("%-46s %12d %12d%n", "%s\t%d\t%d\t-%n", "Profundidad maxima de llamadas (pila)", a.profMax, d.profMax));
        sb.append("\nTecnicas aplicadas (numero de transformaciones):\n");
        for (Map.Entry<String, Integer> e : aplicadas.entrySet()) sb.append(f("  %-58s %d%n", "T\t%s\t%d%n", e.getKey(), e.getValue()));
        return sb.toString();
    }
    private static void fila(StringBuilder sb, String n, long a, long d) {
        sb.append(f("%-46s %12d %12d %8s%n", "%s\t%d\t%d\t%s%n", n, a, d, mejora(a, d)));
    }
}
