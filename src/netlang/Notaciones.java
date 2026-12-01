package netlang;

import java.util.*;

/** Conversion de expresiones entre notacion infija, prefija y postfija (a traves del arbol de expresion). */
public class Notaciones {
    private static final Set<String> BIN = new HashSet<>(Arrays.asList("+", "-", "*", "/", "<", "<=", ">", ">=", "==", "!=", "&&", "||"));
    private static int prec(String op) {
        switch (op) { case "||": return 1; case "&&": return 2; case "==": case "!=": return 3; case "<": case "<=": case ">": case ">=": return 4;
            case "+": case "-": return 5; case "*": case "/": return 6; default: return 7; }
    }

    /** Operador mostrado en prefija/postfija (el menos unario se escribe ~ para distinguirlo de la resta). */
    private static String sim(Nodo n) { return n.k.equals("UN") && n.v.equals("-") ? "~" : Dibujo.etiqueta(n); }

    public static String postfija(Nodo n) {
        StringBuilder sb = new StringBuilder(); post(n, sb); return sb.toString().trim();
    }
    private static void post(Nodo n, StringBuilder sb) { for (Nodo h : n.h) post(h, sb); sb.append(sim(n)).append(' '); }

    public static String prefija(Nodo n) {
        StringBuilder sb = new StringBuilder(); pre(n, sb); return sb.toString().trim();
    }
    private static void pre(Nodo n, StringBuilder sb) { sb.append(sim(n)).append(' '); for (Nodo h : n.h) pre(h, sb); }

    public static String infija(Nodo n) { return inf(n, 0); }
    private static String inf(Nodo n, int pmin) {
        if (n.k.equals("BIN")) {
            int p = prec(n.v);
            String s = inf(n.get(0), p) + " " + n.v + " " + inf(n.get(1), p + 1);
            return p < pmin ? "(" + s + ")" : s;
        }
        if (n.k.equals("UN")) return n.v + inf(n.get(0), 7);
        return Dibujo.etiqueta(n);
    }

    // ---- lectura de las tres notaciones -> arbol ----
    private static Nodo hoja(String t) {
        Nodo h = new Nodo(t.matches("[0-9]+") ? "INT" : "ID", t, 0, 0); return h;
    }
    public static Nodo desdePostfija(String s) {
        Deque<Nodo> pila = new ArrayDeque<>();
        for (String t : s.trim().split("\\s+")) {
            if (BIN.contains(t)) { Nodo r = pila.pop(), l = pila.pop(); Nodo n = new Nodo("BIN", t, 0, 0); n.add(l).add(r); pila.push(n); }
            else if (t.equals("~") || t.equals("!")) { Nodo n = new Nodo("UN", t.equals("~") ? "-" : "!", 0, 0); n.add(pila.pop()); pila.push(n); }
            else pila.push(hoja(t));
        }
        if (pila.size() != 1) throw new IllegalArgumentException("expresion postfija mal formada");
        return pila.pop();
    }
    private static int ip;
    public static Nodo desdePrefija(String s) { ip = 0; Nodo n = pre(s.trim().split("\\s+")); if (ip != s.trim().split("\\s+").length) throw new IllegalArgumentException("expresion prefija mal formada"); return n; }
    private static Nodo pre(String[] t) {
        String x = t[ip++];
        if (BIN.contains(x)) { Nodo n = new Nodo("BIN", x, 0, 0); n.add(pre(t)); n.add(pre(t)); return n; }
        if (x.equals("~") || x.equals("!")) { Nodo n = new Nodo("UN", x.equals("~") ? "-" : "!", 0, 0); n.add(pre(t)); return n; }
        return hoja(x);
    }
    public static Nodo desdeInfija(String s) {
        Errores err = new Errores();
        Parser p = new Parser(new Lexer(s, err).tokens());
        if (err.hay()) throw new IllegalArgumentException(err.todos().get(0).toString());
        return p.expr();
    }

    /** Algoritmo clasico de patio de maniobras (shunting-yard) sobre los tokens de una expresion infija. */
    public static String patioDeManiobras(String s) {
        Errores err = new Errores();
        List<Lexer.Token> toks = new Lexer(s, err).tokens();
        Deque<String> ops = new ArrayDeque<>(); StringBuilder sal = new StringBuilder();
        for (Lexer.Token t : toks) {
            if (t.t == Lexer.T.EOF) break;
            if (t.t == Lexer.T.ID || t.t == Lexer.T.INT || t.t == Lexer.T.STRING) sal.append(t.t == Lexer.T.STRING ? "\"" + t.s + "\"" : t.s).append(' ');
            else if (t.s.equals("(")) ops.push("(");
            else if (t.s.equals(")")) { while (!ops.isEmpty() && !ops.peek().equals("(")) sal.append(ops.pop()).append(' '); if (!ops.isEmpty()) ops.pop(); }
            else if (BIN.contains(t.s)) {
                while (!ops.isEmpty() && !ops.peek().equals("(") && prec(ops.peek()) >= prec(t.s)) sal.append(ops.pop()).append(' ');
                ops.push(t.s);
            }
        }
        while (!ops.isEmpty()) sal.append(ops.pop()).append(' ');
        return sal.toString().trim();
    }
}
