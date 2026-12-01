package netlang;

import java.util.*;
import java.util.regex.Pattern;

/** Cuadruplo (op, arg1, arg2, resultado). La pseudo-instruccion "label" marca una etiqueta. */
public class Cuad {
    public String op, a1, a2, r;
    public Tipo t;            // tipo de los operandos (solo para == y !=)
    public int line;          // linea fuente
    public int dest = -1;     // para jmp/jpF: indice del cuadruplo destino (se calcula al finalizar)

    public Cuad(String op, String a1, String a2, String r) {
        this.op = op; this.a1 = a1 == null ? "" : a1; this.a2 = a2 == null ? "" : a2; this.r = r == null ? "" : r;
    }
    public Cuad copia() { Cuad c = new Cuad(op, a1, a2, r); c.t = t; c.line = line; c.dest = dest; return c; }

    public boolean esLabel() { return op.equals("label"); }
    public boolean esSalto() { return op.equals("jmp") || op.equals("jpF"); }

    // ---- clasificacion de operandos ----
    private static final Pattern ENT = Pattern.compile("-?[0-9]+");
    private static final Pattern IPL = Pattern.compile("[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+");
    private static final Pattern TMP = Pattern.compile("t[0-9]+");
    public static boolean esEntero(String s) { return ENT.matcher(s).matches(); }
    public static boolean esBool(String s) { return s.equals("true") || s.equals("false"); }
    public static boolean esCadena(String s) { return s.length() >= 2 && s.startsWith("\"") && s.endsWith("\""); }
    public static boolean esIp(String s) { return IPL.matcher(s).matches(); }
    public static boolean esLista(String s) { return s.startsWith("["); }
    public static boolean esTemp(String s) { return TMP.matcher(s).matches(); }
    /** Constante propagable: entero, bool, cadena o IP (las listas no se propagan). */
    public static boolean esConst(String s) { return esEntero(s) || esBool(s) || esCadena(s) || esIp(s); }
    public static boolean esVar(String s) { return !s.isEmpty() && !esConst(s) && !esLista(s); }

    public static Object valor(String s) {
        if (esEntero(s)) return Integer.parseInt(s);
        if (esBool(s)) return Boolean.parseBoolean(s);
        if (esCadena(s)) return s.substring(1, s.length() - 1);
        return s;
    }
    public static String literal(Object v) {
        if (v instanceof String) return "\"" + v + "\"";
        return String.valueOf(v);
    }

    // ---- que operandos se usan / se define ----
    public static final Set<String> ARIT = new HashSet<>(Arrays.asList("+", "-", "*", "/", "<<"));
    public static final Set<String> CMP = new HashSet<>(Arrays.asList("<", "<=", ">", ">=", "==", "!="));
    public static final Set<String> PURAS = new HashSet<>(Arrays.asList("+", "-", "*", "/", "<<", "<", "<=", ">", ">=", "==", "!=",
        "and", "or", "not", "neg", "str", "cat", "=", "campo"));

    /** Posiciones (1 = a1, 2 = a2) que son usos de variables/temporales. */
    public List<String> usos() {
        List<String> u = new ArrayList<>();
        switch (op) {
            case "+": case "-": case "*": case "/": case "<<": case "<": case "<=": case ">": case ">=": case "==": case "!=":
            case "and": case "or": case "cat": case "vlan":
                add(u, a1); add(u, a2); break;
            case "=": case "not": case "neg": case "str": case "jpF": case "param": case "ret": case "wpS": case "wpI": case "portA":
                add(u, a1); break;
            case "portT": add(u, a1); add(u, a2); break;
            case "addr": add(u, a2); break;
            default: break;
        }
        return u;
    }
    private void add(List<String> u, String s) { if (esVar(s)) u.add(s); }
    /** Variable que define este cuadruplo (o null). */
    public String def() {
        switch (op) {
            case "jmp": case "jpF": case "label": case "param": case "ret": case "portA": case "portT": case "addr": case "switch":
            case "wbeg": case "wend": case "wpS": case "wpI": case "fin":
                return null;
            case "vlan": return r;                         // el registro de la VLAN
            default: return r.isEmpty() ? null : r;
        }
    }

    @Override public String toString() {
        return "(" + op + ", " + (a1.isEmpty() ? "-" : a1) + ", " + (a2.isEmpty() ? "-" : a2) + ", " + (r.isEmpty() ? "-" : r) + ")";
    }
}
