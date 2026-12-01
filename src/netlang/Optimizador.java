package netlang;

import java.util.*;

/**
 * Modulo de optimizacion sobre los cuadruplos: local (plegado, algebra, subexpresiones comunes,
 * propagacion de copias), de ciclos (movimiento de codigo invariante, reduccion de fuerza),
 * global (propagacion de constantes con flujo de datos, ramas y codigo muerto) y de mirilla.
 */
public class Optimizador {
    public final Map<String, Integer> aplicadas = new LinkedHashMap<>();
    private Set<String> estaticos = new HashSet<>();
    private Unidad u;

    private void cuenta(String tecnica, int n) { if (n > 0) aplicadas.merge(tecnica, n, Integer::sum); }

    // ---------------------------------------------------------------- plegado
    public static Object plegar(String op, Object x, Object y) {
        try {
            switch (op) {
                case "+": if (x instanceof String || y instanceof String) return String.valueOf(x) + y; return (Integer) x + (Integer) y;
                case "-": return (Integer) x - (Integer) y;
                case "*": return (Integer) x * (Integer) y;
                case "/": return (Integer) y == 0 ? null : (Integer) x / (Integer) y;
                case "<<": return (Integer) x << (Integer) y;
                case "<": return (Integer) x < (Integer) y;
                case "<=": return (Integer) x <= (Integer) y;
                case ">": return (Integer) x > (Integer) y;
                case ">=": return (Integer) x >= (Integer) y;
                case "==": return Objects.equals(x, y);
                case "!=": return !Objects.equals(x, y);
                case "&&": case "and": return (Boolean) x && (Boolean) y;
                case "||": case "or": return (Boolean) x || (Boolean) y;
            }
        } catch (ClassCastException ex) { return null; }
        return null;
    }

    // ---------------------------------------------------------------- API
    public Programa optimizar(Programa orig) {
        Programa p = orig.copia();
        for (Simbolo s : p.ts.todos) if (s.estatico && s.cat == Simbolo.Cat.VAR) estaticos.add(s.irName);
        for (Unidad un : p.unidades) {
            u = un;
            for (int it = 0; it < 40; it++) {
                int c = 0;
                c += plegadoYAlgebra();
                c += propagacionConstantes();
                c += ramasConstantes();
                c += inalcanzable();
                c += copiasYSubexpresiones();
                c += codigoInvariante();
                c += codigoMuerto();
                c += mirilla();
                if (c == 0) break;
            }
        }
        return p;
    }

    // ---------------------------------------------------------------- 1. plegado y simplificacion algebraica (local)
    private static boolean potenciaDe2(String s) {
        if (!Cuad.esEntero(s)) return false; int v = Integer.parseInt(s); return v >= 2 && (v & (v - 1)) == 0;
    }
    private void aCopia(Cuad c, String v) { c.op = "="; c.a1 = v; c.a2 = ""; c.t = null; }

    private int plegadoYAlgebra() {
        int fold = 0, alg = 0, red = 0;
        for (Cuad c : u.q) {
            if (c.esLabel()) continue;
            boolean bin = Cuad.ARIT.contains(c.op) || Cuad.CMP.contains(c.op) || c.op.equals("and") || c.op.equals("or");
            if (bin && Cuad.esConst(c.a1) && Cuad.esConst(c.a2)) {
                Object v = plegar(c.op, Cuad.valor(c.a1), Cuad.valor(c.a2));
                if (v != null) { aCopia(c, Cuad.literal(v)); fold++; continue; }
            }
            if (c.op.equals("neg") && Cuad.esEntero(c.a1)) { aCopia(c, String.valueOf(-Integer.parseInt(c.a1))); fold++; continue; }
            if (c.op.equals("not") && Cuad.esBool(c.a1)) { aCopia(c, String.valueOf(!Boolean.parseBoolean(c.a1))); fold++; continue; }
            if (c.op.equals("str") && Cuad.esEntero(c.a1)) { aCopia(c, "\"" + c.a1 + "\""); fold++; continue; }
            if (c.op.equals("cat") && Cuad.esCadena(c.a1) && Cuad.esCadena(c.a2)) {
                aCopia(c, "\"" + Cuad.valor(c.a1) + Cuad.valor(c.a2) + "\""); fold++; continue;
            }
            String a = c.a1, b = c.a2;
            switch (c.op) {
                case "+": if (b.equals("0")) { aCopia(c, a); alg++; } else if (a.equals("0")) { aCopia(c, b); alg++; } break;
                case "-": if (b.equals("0")) { aCopia(c, a); alg++; } else if (a.equals(b) && Cuad.esVar(a)) { aCopia(c, "0"); alg++; } break;
                case "*":
                    if (b.equals("1")) { aCopia(c, a); alg++; }
                    else if (a.equals("1")) { aCopia(c, b); alg++; }
                    else if (a.equals("0") || b.equals("0")) { aCopia(c, "0"); alg++; }
                    else if (potenciaDe2(b)) { c.op = "<<"; c.a2 = String.valueOf(Integer.numberOfTrailingZeros(Integer.parseInt(b))); red++; }
                    else if (potenciaDe2(a)) { c.op = "<<"; c.a1 = b; c.a2 = String.valueOf(Integer.numberOfTrailingZeros(Integer.parseInt(a))); red++; }
                    break;
                case "/": if (b.equals("1")) { aCopia(c, a); alg++; } break;
                case "and": if (b.equals("true")) { aCopia(c, a); alg++; } else if (a.equals("true")) { aCopia(c, b); alg++; }
                            else if (a.equals("false") || b.equals("false")) { aCopia(c, "false"); alg++; } break;
                case "or": if (b.equals("false")) { aCopia(c, a); alg++; } else if (a.equals("false")) { aCopia(c, b); alg++; }
                           else if (a.equals("true") || b.equals("true")) { aCopia(c, "true"); alg++; } break;
            }
        }
        cuenta("Plegado de constantes (local)", fold);
        cuenta("Simplificación algebraica (local)", alg);
        cuenta("Reducción de fuerza (* potencia de 2 → <<)", red);
        return fold + alg + red;
    }

    // ---------------------------------------------------------------- bloques basicos
    private static class Bloque { int ini, fin; List<Integer> suc = new ArrayList<>(); }

    private List<Bloque> bloques(List<Cuad> q) {
        List<Bloque> bs = new ArrayList<>();
        if (q.isEmpty()) return bs;
        Bloque b = new Bloque(); b.ini = 0; bs.add(b);
        for (int i = 0; i < q.size(); i++) {
            Cuad c = q.get(i);
            if (c.esLabel() && i > b.ini) { b.fin = i; b = new Bloque(); b.ini = i; bs.add(b); }
            else if (i > 0 && q.get(i - 1).esLabel() == false && (q.get(i - 1).esSalto() || q.get(i - 1).op.equals("ret") || q.get(i - 1).op.equals("fin")) && i > b.ini) {
                b.fin = i; b = new Bloque(); b.ini = i; bs.add(b);
            }
        }
        b.fin = q.size();
        Map<String, Integer> lab = new HashMap<>();
        for (int k = 0; k < bs.size(); k++) for (int i = bs.get(k).ini; i < bs.get(k).fin; i++) if (q.get(i).esLabel()) lab.put(q.get(i).r, k);
        for (int k = 0; k < bs.size(); k++) {
            Bloque x = bs.get(k); Cuad last = q.get(x.fin - 1);
            if (last.op.equals("jmp")) x.suc.add(lab.get(last.r));
            else if (last.op.equals("jpF")) { x.suc.add(lab.get(last.r)); if (k + 1 < bs.size()) x.suc.add(k + 1); }
            else if (last.op.equals("ret") || last.op.equals("fin")) { }
            else if (k + 1 < bs.size()) x.suc.add(k + 1);
        }
        return bs;
    }

    // ---------------------------------------------------------------- 2. propagacion global de constantes (flujo de datos)
    private boolean propagable(String v) { return !(!u.esMain && estaticos.contains(v)); }

    private void transferir(Cuad c, Map<String, String> m) {
        String d = c.def();
        if (c.op.equals("call")) { for (String s : estaticos) m.remove(s); }
        if (d == null) return;
        if (c.op.equals("=") && Cuad.esConst(c.a1) && propagable(d)) m.put(d, c.a1);
        else if (c.op.equals("=") && Cuad.esVar(c.a1) && m.containsKey(c.a1) && propagable(d)) m.put(d, m.get(c.a1));
        else m.remove(d);
    }
    private static Map<String, String> meet(Map<String, String> a, Map<String, String> b) {
        if (a == null) return b == null ? null : new HashMap<>(b);
        Map<String, String> r = new HashMap<>();
        for (Map.Entry<String, String> e : a.entrySet()) if (b != null && e.getValue().equals(b.get(e.getKey()))) r.put(e.getKey(), e.getValue());
        return r;
    }

    private int propagacionConstantes() {
        List<Cuad> q = u.q; List<Bloque> bs = bloques(q);
        if (bs.isEmpty()) return 0;
        List<Map<String, String>> in = new ArrayList<>();
        for (int i = 0; i < bs.size(); i++) in.add(null);
        in.set(0, new HashMap<>());
        boolean cambio = true; int guard = 0;
        while (cambio && guard++ < 200) {
            cambio = false;
            for (int k = 0; k < bs.size(); k++) {
                if (in.get(k) == null) continue;
                Map<String, String> out = new HashMap<>(in.get(k));
                for (int i = bs.get(k).ini; i < bs.get(k).fin; i++) transferir(q.get(i), out);
                for (int s : bs.get(k).suc) {
                    Map<String, String> nuevo = meet(in.get(s), out);
                    if (in.get(s) == null || !in.get(s).equals(nuevo)) { in.set(s, nuevo); cambio = true; }
                }
            }
        }
        int n = 0;
        for (int k = 0; k < bs.size(); k++) {
            if (in.get(k) == null) continue;
            Map<String, String> m = new HashMap<>(in.get(k));
            for (int i = bs.get(k).ini; i < bs.get(k).fin; i++) {
                Cuad c = q.get(i);
                n += sustituir(c, m);
                transferir(c, m);
            }
        }
        cuenta("Propagación de constantes (global, flujo de datos)", n);
        return n;
    }

    /** Sustituye por su constante los operandos que son usos de variables con valor conocido. */
    private int sustituir(Cuad c, Map<String, String> m) {
        int n = 0;
        boolean usa1, usa2;
        switch (c.op) {
            case "portT": usa1 = true; usa2 = false; break;
            case "vlan": usa1 = true; usa2 = true; break;
            case "addr": usa1 = false; usa2 = true; break;
            default: {
                List<String> us = c.usos();
                usa1 = !us.isEmpty() && us.contains(c.a1); usa2 = us.contains(c.a2) && !c.a2.isEmpty();
            }
        }
        if (c.op.equals("portA")) usa2 = false;
        if (usa1 && Cuad.esVar(c.a1) && m.containsKey(c.a1)) { c.a1 = m.get(c.a1); n++; }
        if (usa2 && Cuad.esVar(c.a2) && m.containsKey(c.a2)) { c.a2 = m.get(c.a2); n++; }
        return n;
    }

    // ---------------------------------------------------------------- 3. ramas con condicion constante
    private int ramasConstantes() {
        int n = 0;
        for (int i = 0; i < u.q.size(); i++) {
            Cuad c = u.q.get(i);
            if (c.op.equals("jpF") && Cuad.esBool(c.a1)) {
                if (c.a1.equals("false")) { c.op = "jmp"; c.a1 = ""; }
                else { u.q.remove(i); i--; }
                n++;
            }
        }
        cuenta("Eliminación de ramas con condición constante", n);
        return n;
    }

    // ---------------------------------------------------------------- 4. codigo inalcanzable
    private int inalcanzable() {
        List<Cuad> q = u.q; List<Bloque> bs = bloques(q);
        if (bs.isEmpty()) return 0;
        boolean[] vivo = new boolean[bs.size()];
        Deque<Integer> pila = new ArrayDeque<>(); pila.push(0); vivo[0] = true;
        while (!pila.isEmpty()) for (int s : bs.get(pila.pop()).suc) if (!vivo[s]) { vivo[s] = true; pila.push(s); }
        List<Cuad> nuevo = new ArrayList<>(); int quitados = 0;
        for (int k = 0; k < bs.size(); k++)
            for (int i = bs.get(k).ini; i < bs.get(k).fin; i++) { if (vivo[k]) nuevo.add(q.get(i)); else if (!q.get(i).esLabel()) quitados++; }
        u.q = nuevo;
        cuenta("Eliminación de código inalcanzable", quitados);
        return quitados;
    }

    // ---------------------------------------------------------------- 5. copias y subexpresiones comunes (local, por bloque)
    private static class Entrada { String k, a1, a2, res; Entrada(String k, String a1, String a2, String res) { this.k = k; this.a1 = a1; this.a2 = a2; this.res = res; } }

    private int copiasYSubexpresiones() {
        int copias = 0, cse = 0;
        List<Cuad> q = u.q; List<Bloque> bs = bloques(q);
        for (Bloque b : bs) {
            Map<String, String> cp = new HashMap<>();
            Map<String, Entrada> tabla = new HashMap<>();
            for (int i = b.ini; i < b.fin; i++) {
                Cuad c = q.get(i);
                if (c.esLabel()) continue;
                // propagacion de copias en los usos
                List<String> us = c.usos();
                if (!c.op.equals("portT") && !c.op.equals("vlan")) { /* usos generales */ }
                if (us.contains(c.a1) && cp.containsKey(c.a1) && !c.op.equals("addr")) { c.a1 = cp.get(c.a1); copias++; }
                if (!c.a2.isEmpty() && us.contains(c.a2) && cp.containsKey(c.a2)) { c.a2 = cp.get(c.a2); copias++; }
                // subexpresion comun
                boolean candidata = (Cuad.ARIT.contains(c.op) || Cuad.CMP.contains(c.op) || c.op.equals("and") || c.op.equals("or")
                                    || c.op.equals("not") || c.op.equals("neg") || c.op.equals("str") || c.op.equals("cat")) && !c.r.isEmpty();
                String x = c.a1, y = c.a2;
                if (candidata && (c.op.equals("+") || c.op.equals("*") || c.op.equals("==") || c.op.equals("!=") || c.op.equals("and") || c.op.equals("or")) && x.compareTo(y) > 0) { String t = x; x = y; y = t; }
                String clave = c.op + "|" + x + "|" + y;
                if (candidata && tabla.containsKey(clave)) {
                    Entrada e = tabla.get(clave);
                    String antes = c.r;
                    aCopia(c, e.res); cse++;
                    invalida(antes, tabla, cp);
                    if (Cuad.esVar(e.res)) cp.put(antes, e.res);
                    continue;
                }
                // efectos del cuadruplo sobre las tablas
                String d = c.def();
                if (c.op.equals("call")) {
                    for (String s : estaticos) invalida(s, tabla, cp);
                }
                if (d != null) invalida(d, tabla, cp);
                if (candidata && !c.r.equals(c.a1) && !c.r.equals(c.a2)) tabla.put(clave, new Entrada(clave, c.a1, c.a2, c.r));
                if (c.op.equals("=") && Cuad.esVar(c.a1) && !c.a1.equals(c.r)) cp.put(c.r, c.a1);
            }
        }
        cuenta("Propagación de copias (local)", copias);
        cuenta("Eliminación de subexpresiones comunes (local)", cse);
        return copias + cse;
    }
    private void invalida(String d, Map<String, Entrada> tabla, Map<String, String> cp) {
        tabla.values().removeIf(e -> e.res.equals(d) || e.a1.equals(d) || e.a2.equals(d));
        cp.remove(d);
        cp.values().removeIf(v -> v.equals(d));
    }

    // ---------------------------------------------------------------- 6. ciclos: movimiento de codigo invariante
    private int codigoInvariante() {
        int movidos = 0; boolean seguir = true;
        while (seguir) {
            seguir = false;
            List<Cuad> q = u.q;
            Map<String, Integer> pos = new HashMap<>();
            for (int i = 0; i < q.size(); i++) if (q.get(i).esLabel()) pos.put(q.get(i).r, i);
            for (int j = 0; j < q.size() && !seguir; j++) {
                Cuad s = q.get(j);
                if (!s.op.equals("jmp") || !pos.containsKey(s.r) || pos.get(s.r) >= j) continue;
                int h = pos.get(s.r);                                   // cabeza del ciclo (etiqueta)
                if (h + 1 < q.size() && q.get(h + 1).esLabel()) continue;
                Set<String> defs = new HashSet<>(); boolean hayCall = false;
                for (int i = h; i <= j; i++) { Cuad c = q.get(i); if (c.def() != null) defs.add(c.def()); if (c.op.equals("call")) hayCall = true; }
                if (hayCall) defs.addAll(estaticos);
                for (int i = h + 1; i < j; i++) {
                    Cuad c = q.get(i);
                    boolean pura = Cuad.ARIT.contains(c.op) || Cuad.CMP.contains(c.op) || c.op.equals("and") || c.op.equals("or")
                                   || c.op.equals("not") || c.op.equals("neg") || c.op.equals("str") || c.op.equals("cat");
                    if (!pura || !Cuad.esTemp(c.r)) continue;
                    if (c.op.equals("/") && !(Cuad.esEntero(c.a2) && !c.a2.equals("0"))) continue;
                    boolean inv = true;
                    for (String o : c.usos()) if (defs.contains(o)) inv = false;
                    if (!inv) continue;
                    int ndefs = 0; for (Cuad z : q) if (c.r.equals(z.def())) ndefs++;
                    if (ndefs != 1) continue;
                    q.remove(i); q.add(h, c);                            // se coloca justo antes de la etiqueta de la cabeza
                    movidos++; seguir = true; break;
                }
            }
        }
        cuenta("Ciclos: movimiento de código invariante", movidos);
        return movidos;
    }

    // ---------------------------------------------------------------- 7. codigo muerto (analisis de vida de variables)
    private int codigoMuerto() {
        List<Cuad> q = u.q; List<Bloque> bs = bloques(q);
        if (bs.isEmpty()) return 0;
        int nb = bs.size();
        List<Set<String>> out = new ArrayList<>(), in = new ArrayList<>();
        for (int i = 0; i < nb; i++) { out.add(new HashSet<>()); in.add(new HashSet<>()); }
        Set<String> salida = new HashSet<>(); if (!u.esMain) salida.addAll(estaticos);
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (int k = nb - 1; k >= 0; k--) {
                Set<String> o = new HashSet<>();
                if (bs.get(k).suc.isEmpty()) o.addAll(salida);
                for (int s : bs.get(k).suc) o.addAll(in.get(s));
                Set<String> live = new HashSet<>(o);
                for (int i = bs.get(k).fin - 1; i >= bs.get(k).ini; i--) {
                    Cuad c = q.get(i); if (c.esLabel()) continue;
                    String d = c.def(); if (d != null) live.remove(d);
                    live.addAll(c.usos()); if (c.op.equals("call")) live.addAll(estaticos);
                }
                if (!o.equals(out.get(k)) || !live.equals(in.get(k))) { out.set(k, o); in.set(k, live); cambio = true; }
            }
        }
        int quitados = 0; Set<Cuad> borrar = new HashSet<>();
        for (int k = 0; k < nb; k++) {
            Set<String> live = new HashSet<>(out.get(k));
            for (int i = bs.get(k).fin - 1; i >= bs.get(k).ini; i--) {
                Cuad c = q.get(i); if (c.esLabel()) continue;
                String d = c.def();
                if (d != null && Cuad.PURAS.contains(c.op) && !live.contains(d)) { borrar.add(c); quitados++; continue; }
                if (d != null) live.remove(d);
                live.addAll(c.usos()); if (c.op.equals("call")) live.addAll(estaticos);
            }
        }
        if (quitados > 0) { List<Cuad> nuevo = new ArrayList<>(); for (Cuad c : q) if (!borrar.contains(c)) nuevo.add(c); u.q = nuevo; }
        cuenta("Eliminación de código muerto (asignaciones no usadas)", quitados);
        return quitados;
    }

    // ---------------------------------------------------------------- 8. mirilla (peephole)
    private int mirilla() {
        int fusion = 0, saltos = 0, ident = 0;
        List<Cuad> q = u.q;
        // usos por nombre (para saber si un temporal se usa una sola vez)
        Map<String, Integer> usos = new HashMap<>();
        for (Cuad c : q) for (String s : c.usos()) usos.merge(s, 1, Integer::sum);
        for (int i = 0; i + 1 < q.size(); i++) {
            Cuad a = q.get(i), b = q.get(i + 1);
            // (op,x,y,tN) ; (=,tN,,v)  ->  (op,x,y,v)       si tN se usa solo ahi
            if (!a.esLabel() && !b.esLabel() && b.op.equals("=") && Cuad.esTemp(b.a1) && b.a1.equals(a.r)
                && usos.getOrDefault(a.r, 0) == 1 && (Cuad.PURAS.contains(a.op) || a.op.equals("call")) && !a.r.equals(b.r)) {
                a.r = b.r; q.remove(i + 1); fusion++; i--; continue;
            }
        }
        for (int i = 0; i < q.size(); i++) {
            Cuad c = q.get(i);
            if (c.op.equals("=") && c.a1.equals(c.r)) { q.remove(i); i--; ident++; continue; }
            if (c.op.equals("jmp")) {                                   // salto a la instruccion siguiente
                int k = i + 1; boolean sig = false;
                while (k < q.size() && q.get(k).esLabel()) { if (q.get(k).r.equals(c.r)) sig = true; k++; }
                if (sig) { q.remove(i); i--; saltos++; continue; }
            }
        }
        // salto a salto: jmp/jpF a una etiqueta cuyo primer cuadruplo es un jmp
        Map<String, String> reenvio = new HashMap<>();
        for (int i = 0; i < q.size(); i++) if (q.get(i).esLabel()) {
            int k = i; while (k < q.size() && q.get(k).esLabel()) k++;
            if (k < q.size() && q.get(k).op.equals("jmp")) reenvio.put(q.get(i).r, q.get(k).r);
        }
        for (Cuad c : q) if (c.esSalto()) {
            String destino = c.r; int g = 0;
            while (reenvio.containsKey(destino) && g++ < 10 && !reenvio.get(destino).equals(destino)) destino = reenvio.get(destino);
            if (!destino.equals(c.r)) { c.r = destino; saltos++; }
        }
        // etiquetas sin referencias
        Set<String> ref = new HashSet<>(); for (Cuad c : q) if (c.esSalto()) ref.add(c.r);
        q.removeIf(c -> c.esLabel() && !ref.contains(c.r));
        cuenta("Mirilla: fusión de (op, t) + (=, t, v)", fusion);
        cuenta("Mirilla: saltos redundantes / salto a salto", saltos);
        cuenta("Mirilla: asignaciones x = x", ident);
        return fusion + saltos + ident;
    }
}
