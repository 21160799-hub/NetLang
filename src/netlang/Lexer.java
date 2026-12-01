package netlang;

import java.util.*;
import java.util.regex.*;

/** Analizador lexico: convierte el texto fuente en una lista de tokens (seccion 2.1). */
public class Lexer {
    public enum T { INT, STRING, IPLIT, ID, KW, OP, EOF }

    public static class Token {
        public final T t; public final String s; public final int line, col; public boolean abierta = false;
        Token(T t, String s, int line, int col) { this.t = t; this.s = s; this.line = line; this.col = col; }
        /** Longitud del lexema tal como aparece en el codigo fuente. */
        public int len() { return t == T.STRING ? s.length() + (abierta ? 1 : 2) : (t == T.EOF ? 1 : s.length()); }
        public boolean es(String x) { return (t == T.KW || t == T.OP) && s.equals(x); }
        @Override public String toString() { return t + "(" + s + ")"; }
    }

    public static final Set<String> RESERVADAS = new LinkedHashSet<>(Arrays.asList(
        "vlan", "id", "name", "switch", "port", "access", "trunk", "allow", "address",
        "if", "else", "while", "warn", "show", "int", "string", "bool", "ip", "list",
        "true", "false", "func", "return"));

    private static final Pattern IP = Pattern.compile("[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+");
    private static final Pattern NUM = Pattern.compile("[0-9]+");
    private static final Pattern IDENT = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final String[] OPS2 = {"<=", ">=", "==", "!=", "&&", "||"};
    private static final String OPS1 = "+-*/<>!=;,{}()[].";

    private final String src; private final Errores err;
    public Lexer(String src, Errores err) { this.src = src; this.err = err; }

    public List<Token> tokens() {
        List<Token> out = new ArrayList<>();
        int i = 0, line = 1, col = 1, n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (c == '\n') { line++; col = 1; i++; continue; }
            if (c == ' ' || c == '\t' || c == '\r') { i++; col++; continue; }
            if (src.startsWith("//", i)) {                       // comentario de linea
                while (i < n && src.charAt(i) != '\n') { i++; }
                continue;
            }
            if (src.startsWith("/*", i)) {                       // comentario de bloque
                int fin = src.indexOf("*/", i + 2);
                int hasta = fin < 0 ? n : fin + 2;
                for (int k = i; k < hasta; k++) { if (src.charAt(k) == '\n') { line++; col = 1; } else col++; }
                if (fin < 0) err.add(Errores.LEX, "lexico", line, col, "comentario /* sin cerrar");
                i = hasta; continue;
            }
            if (c == '"') {                                      // cadena
                int j = i + 1;
                while (j < n && src.charAt(j) != '"' && src.charAt(j) != '\n') j++;
                if (j >= n || src.charAt(j) != '"') {
                    err.add(Errores.LEX, "lexico", line, col, "cadena sin cerrar (falta la comilla de cierre)");
                    Token ab = new Token(T.STRING, src.substring(i + 1, j), line, col); ab.abierta = true; out.add(ab);   // se conserva para no provocar errores en cascada
                    col += j - i; i = j; continue;
                }
                out.add(new Token(T.STRING, src.substring(i + 1, j), line, col));
                col += j + 1 - i; i = j + 1; continue;
            }
            if (Character.isDigit(c)) {                          // IP (lexema mas largo) o entero
                Matcher m = IP.matcher(src); m.region(i, n);
                if (m.lookingAt()) { out.add(new Token(T.IPLIT, m.group(), line, col)); col += m.end() - i; i = m.end(); continue; }
                m = NUM.matcher(src); m.region(i, n); m.lookingAt();
                out.add(new Token(T.INT, m.group(), line, col)); col += m.end() - i; i = m.end(); continue;
            }
            if (Character.isLetter(c) || c == '_') {
                Matcher m = IDENT.matcher(src); m.region(i, n); m.lookingAt();
                String w = m.group();
                out.add(new Token(RESERVADAS.contains(w) ? T.KW : T.ID, w, line, col));
                col += w.length(); i = m.end(); continue;
            }
            String op = null;
            for (String o : OPS2) if (src.startsWith(o, i)) { op = o; break; }
            if (op == null && OPS1.indexOf(c) >= 0) op = String.valueOf(c);
            if (op != null) { out.add(new Token(T.OP, op, line, col)); i += op.length(); col += op.length(); continue; }
            err.add(Errores.LEX, "lexico", line, col, "caracter no reconocido '" + c + "'");
            i++; col++;
        }
        out.add(new Token(T.EOF, "<EOF>", line, col));
        return out;
    }
}
