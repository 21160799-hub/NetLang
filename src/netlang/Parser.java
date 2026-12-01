package netlang;

import java.util.*;
import netlang.Lexer.*;

/**
 * Analizador sintactico descendente recursivo. Cada metodo corresponde a una produccion
 * de la gramatica (G1-G31) y construye el AST. Se detiene en el primer error sintactico.
 */
public class Parser {
    public static class SintaxisError extends RuntimeException {
        final int line, col, len;
        SintaxisError(String m, int line, int col) { this(m, line, col, 1); }
        SintaxisError(String m, int line, int col, int len) { super(m); this.line = line; this.col = col; this.len = len; }
    }

    private final List<Token> toks; private int p = 0;
    /** Si no es null, el parser se recupera de los errores (modo editor): los guarda aqui y sigue analizando. */
    private final List<SintaxisError> rec;
    public Parser(List<Token> toks) { this(toks, null); }
    public Parser(List<Token> toks, List<SintaxisError> recolectar) { this.toks = toks; this.rec = recolectar; }

    private Token cur() { return toks.get(p); }
    private Token next() { return toks.get(p++); }
    private boolean es(String s) { return cur().es(s); }
    private boolean acepta(String s) { if (es(s)) { p++; return true; } return false; }
    private SintaxisError error(String esperado) {
        Token t = cur();
        String msg = "se esperaba " + esperado + " pero se encontro '" + t.s + "'";
        // palabra reservada mal escrita: "nmae" en lugar de 'name'
        if (t.t == T.ID && esperado.length() > 2 && esperado.startsWith("'") && esperado.endsWith("'")) {
            String kw = esperado.substring(1, esperado.length() - 1);
            if (Lexer.RESERVADAS.contains(kw) && cercana(t.s, kw))
                return new SintaxisError(msg + ". ¿Quiso decir '" + kw + "'?", t.line, t.col, t.len());
        }
        // como en Java: si falta un simbolo y el token actual esta en otra linea, se marca al final del token anterior
        if (p > 0 && (t.t == T.EOF || toks.get(p - 1).line < t.line)) {
            Token a = toks.get(p - 1);
            return new SintaxisError(msg, a.line, a.col + a.len(), 1);
        }
        return new SintaxisError(msg, t.line, t.col, t.len());
    }

    // ---- ayuda para palabras mal escritas (distancia de edicion con transposiciones) ----
    private static int distancia(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++)
            for (int j = 1; j <= b.length(); j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + c);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1))
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
            }
        return d[a.length()][b.length()];
    }
    private static boolean cercana(String w, String kw) {
        if (w.equals(kw) || kw.length() < 2) return false;
        int max = kw.length() <= 4 ? 1 : 2;
        return distancia(w.toLowerCase(), kw) <= max;
    }
    /** Devuelve la palabra reservada (de las candidatas) que se parece a w, o null. */
    private static String parecida(String w, String... candidatas) {
        String mejor = null; int md = 99;
        for (String k : candidatas) if (cercana(w, k)) { int d = distancia(w.toLowerCase(), k); if (d < md) { md = d; mejor = k; } }
        return mejor;
    }
    private SintaxisError tipografia(Token t, String kw) {
        return new SintaxisError("'" + t.s + "' no es una palabra reservada de NetLang. ¿Quiso decir '" + kw + "'?", t.line, t.col, t.len());
    }

    // ---- recuperacion de errores (solo en modo editor) ----
    private static final Set<String> INICIOS = new HashSet<>(Arrays.asList(
        "int", "string", "bool", "ip", "list", "vlan", "switch", "func", "port", "address", "if", "while", "warn", "show", "return"));
    private void elemento(Nodo padre, java.util.function.Supplier<Nodo> f) {
        int ini = p;
        try { padre.add(f.get()); }
        catch (SintaxisError e) { if (rec == null) throw e; rec.add(e); sincroniza(ini); }
    }
    private void sincroniza(int ini) {
        if (p == ini && cur().t != T.EOF) p++;                 // garantiza que siempre se avanza
        while (cur().t != T.EOF) {
            Token t = cur();
            if (t.es(";")) { p++; return; }
            if (t.es("}")) return;
            if (t.es("{")) {                                   // salta un bloque completo
                int prof = 0;
                while (cur().t != T.EOF) { if (es("{")) prof++; else if (es("}")) prof--; p++; if (prof == 0) break; }
                continue;
            }
            if (t.t == T.KW && INICIOS.contains(t.s)) return;
            p++;
        }
    }
    private Token espera(String s) {
        if (!es(s)) {
            // modo editor: un ';' que falta no debe hacer perder la sentencia siguiente; se anota el error y se sigue como si estuviera
            if (rec != null && s.equals(";") && p > 0 && (cur().t == T.EOF || es("}") || cur().line > toks.get(p - 1).line)) {
                rec.add(error("';'"));
                return toks.get(p - 1);
            }
            throw error("'" + s + "'");
        }
        return next();
    }
    private Token esperaId() { if (cur().t != T.ID) throw error("un identificador"); return next(); }
    private boolean esTipo() { String s = cur().s; return cur().t == T.KW && (s.equals("int") || s.equals("string") || s.equals("bool") || s.equals("ip") || s.equals("list")); }

    // G1: programa -> elementoGlobal*
    public Nodo programa() {
        Nodo prog = new Nodo("PROGRAMA", null, 1, 1);
        while (cur().t != T.EOF) elemento(prog, this::elementoGlobal);
        return prog;
    }

    // G2: elementoGlobal -> declVar | declVlan | declSwitch | declFunc
    private Nodo elementoGlobal() {
        if (esTipo()) return declVar();
        if (es("vlan")) return declVlan();
        if (es("switch")) return declSwitch();
        if (es("func")) return declFunc();
        if (cur().t == T.ID) {
            String k = parecida(cur().s, "int", "string", "bool", "ip", "list", "vlan", "switch", "func");
            if (k != null) throw tipografia(cur(), k);
        }
        throw error("una declaracion (tipo, 'vlan', 'switch' o 'func')");
    }

    // G3: declVar -> tipo ID ('=' expr)? ';'
    private Nodo declVar() {
        Token t = next(); Token id = esperaId();
        Nodo n = new Nodo("VAR", id.s, id.line, id.col); n.decl = Tipo.deTexto(t.s);
        if (acepta("=")) n.add(expr());
        espera(";");
        return n;
    }

    // G5: declVlan -> 'vlan' ID 'id' expr 'name' expr ';'
    private Nodo declVlan() {
        espera("vlan"); Token id = esperaId();
        Nodo n = new Nodo("VLAN", id.s, id.line, id.col);
        espera("id"); n.add(expr()); espera("name"); n.add(expr()); espera(";");
        return n;
    }

    // G6: declSwitch -> 'switch' ID '{' (declVar | sentencia)* '}'
    private Nodo declSwitch() {
        espera("switch"); Token id = esperaId();
        Nodo n = new Nodo("SWITCH", id.s, id.line, id.col);
        espera("{");
        while (!es("}")) { if (cur().t == T.EOF) throw error("'}'"); elemento(n, () -> esTipo() ? declVar() : sentencia()); }
        espera("}");
        return n;
    }

    // G26: declFunc -> 'func' tipo ID '(' params? ')' '{' (declVar | sentencia)* '}'
    private Nodo declFunc() {
        espera("func");
        if (!esTipo()) throw error("un tipo de retorno");
        Token t = next(); Token id = esperaId();
        Nodo n = new Nodo("FUNC", id.s, id.line, id.col); n.decl = Tipo.deTexto(t.s);
        Nodo params = new Nodo("PARAMS", null, id.line, id.col);
        espera("(");
        if (!es(")")) {
            do {                                               // G27, G28: params -> param (',' param)*
                if (!esTipo()) throw error("un tipo de parametro");
                Token pt = next(); Token pid = esperaId();
                Nodo pn = new Nodo("PARAM", pid.s, pid.line, pid.col); pn.decl = Tipo.deTexto(pt.s);
                params.add(pn);
            } while (acepta(","));
        }
        espera(")");
        n.add(params);
        Nodo cuerpo = new Nodo("CUERPO", null, cur().line, cur().col);
        espera("{");
        while (!es("}")) { if (cur().t == T.EOF) throw error("'}'"); elemento(cuerpo, () -> esTipo() ? declVar() : sentencia()); }
        espera("}");
        n.add(cuerpo);
        return n;
    }

    // G7: sentencia -> asignacion | sentPort | sentAddress | sentIf | sentWhile | sentWarn | sentShow | sentReturn
    private Nodo sentencia() {
        Token t = cur();
        if (t.t == T.ID) {                                     // G8: asignacion -> ID '=' expr ';'
            if (!toks.get(p + 1).es("=")) {                    // no es una asignacion: quizas una palabra reservada mal escrita
                String k = parecida(t.s, "port", "address", "if", "while", "warn", "show", "return", "int", "string", "bool", "ip", "list");
                if (k != null) throw tipografia(t, k);
            }
            next(); Nodo n = new Nodo("ASIG", t.s, t.line, t.col);
            espera("="); n.add(expr()); espera(";"); return n;
        }
        if (es("port")) return sentPort();
        if (es("address")) return sentAddress();
        if (es("if")) return sentIf();
        if (es("while")) return sentWhile();
        if (es("warn") || es("show")) {                        // G14 / G30
            next(); Nodo n = new Nodo(t.s.equals("warn") ? "WARN" : "SHOW", null, t.line, t.col);
            n.add(expr()); espera(";"); return n;
        }
        if (es("return")) {                                    // G29
            next(); Nodo n = new Nodo("RETURN", null, t.line, t.col);
            n.add(expr()); espera(";"); return n;
        }
        throw error("una sentencia");
    }

    // G9: sentPort -> 'port' expr 'access' ID ';' | 'port' expr 'trunk' 'allow' expr ';'
    private Nodo sentPort() {
        Token t = next(); Nodo puerto = expr();
        if (acepta("access")) {
            Token v = esperaId(); espera(";");
            Nodo n = new Nodo("PORT_A", v.s, t.line, t.col); n.add(puerto); n.sym = null;
            n.v2 = v.line + ":" + v.col;                       // posicion del nombre de la VLAN (para errores)
            return n;
        }
        if (acepta("trunk")) {
            espera("allow"); Nodo lista = expr(); espera(";");
            Nodo n = new Nodo("PORT_T", null, t.line, t.col); n.add(puerto); n.add(lista); return n;
        }
        if (cur().t == T.ID) { String k = parecida(cur().s, "access", "trunk"); if (k != null) throw tipografia(cur(), k); }
        throw error("'access' o 'trunk'");
    }

    // G10: sentAddress -> 'address' ID direccion '/' INT ';'     G11: direccion -> IPLIT | ID
    private Nodo sentAddress() {
        Token t = next(); Token v = esperaId();
        Nodo n = new Nodo("ADDR", v.s, t.line, t.col);
        n.v2 = v.line + ":" + v.col;
        Token d = cur();
        if (d.t == T.IPLIT) { next(); Nodo ip = new Nodo("IP", d.s, d.line, d.col); ip.tipo = Tipo.IP; n.add(ip); }
        else if (d.t == T.ID) { next(); n.add(new Nodo("ID", d.s, d.line, d.col)); }
        else throw error("una direccion IP o un identificador");
        espera("/");
        if (cur().t != T.INT) throw error("la longitud de prefijo (entero)");
        Token pre = next(); n.add(new Nodo("INT", pre.s, pre.line, pre.col));
        espera(";");
        return n;
    }

    // G12: sentIf -> 'if' '(' expr ')' bloque ('else' bloque)?
    private Nodo sentIf() {
        Token t = next(); espera("(");
        Nodo n = new Nodo("IF", null, t.line, t.col);
        n.add(expr()); espera(")"); n.add(bloque());
        if (acepta("else")) n.add(bloque());
        return n;
    }

    // G13: sentWhile -> 'while' '(' expr ')' bloque
    private Nodo sentWhile() {
        Token t = next(); espera("(");
        Nodo n = new Nodo("WHILE", null, t.line, t.col);
        n.add(expr()); espera(")"); n.add(bloque());
        return n;
    }

    // G15: bloque -> '{' sentencia* '}'
    private Nodo bloque() {
        Token t = espera("{"); Nodo b = new Nodo("BLOQUE", null, t.line, t.col);
        while (!es("}")) { if (cur().t == T.EOF) throw error("'}'"); elemento(b, this::sentencia); }
        espera("}");
        return b;
    }

    // ---------------- Expresiones (G16-G25) ----------------
    public Nodo expr() { return exprOr(); }                                   // G16

    private Nodo bin(String op, Token t, Nodo l, Nodo r) {
        Nodo n = new Nodo("BIN", op, t.line, t.col); n.add(l); n.add(r); return n;
    }

    private Nodo exprOr() {                                                   // G17
        Nodo l = exprAnd();
        while (es("||")) { Token t = next(); l = bin("||", t, l, exprAnd()); }
        return l;
    }
    private Nodo exprAnd() {                                                  // G18
        Nodo l = exprEq();
        while (es("&&")) { Token t = next(); l = bin("&&", t, l, exprEq()); }
        return l;
    }
    private Nodo exprEq() {                                                   // G19
        Nodo l = exprRel();
        while (es("==") || es("!=")) { Token t = next(); l = bin(t.s, t, l, exprRel()); }
        return l;
    }
    private Nodo exprRel() {                                                  // G20 (no asociativo)
        Nodo l = exprAdd();
        if (es("<") || es("<=") || es(">") || es(">=")) {
            Token t = next(); l = bin(t.s, t, l, exprAdd());
            if (es("<") || es("<=") || es(">") || es(">="))
                throw new SintaxisError("los operadores relacionales no son asociativos (use parentesis o &&)", cur().line, cur().col);
        }
        return l;
    }
    private Nodo exprAdd() {                                                  // G21
        Nodo l = exprMul();
        while (es("+") || es("-")) { Token t = next(); l = bin(t.s, t, l, exprMul()); }
        return l;
    }
    private Nodo exprMul() {                                                  // G22
        Nodo l = exprUn();
        while (es("*") || es("/")) { Token t = next(); l = bin(t.s, t, l, exprUn()); }
        return l;
    }
    private Nodo exprUn() {                                                   // G23
        if (es("!") || es("-")) { Token t = next(); Nodo n = new Nodo("UN", t.s, t.line, t.col); n.add(exprUn()); return n; }
        return primario();
    }
    private Nodo primario() {                                                 // G24
        Token t = cur();
        switch (t.t) {
            case INT: next(); return new Nodo("INT", t.s, t.line, t.col);
            case STRING: next(); return new Nodo("STR", t.s, t.line, t.col);
            case IPLIT: next(); return new Nodo("IP", t.s, t.line, t.col);
            case ID: {
                next();
                if (acepta("(")) {                                            // G31: llamada -> ID '(' args? ')'
                    Nodo n = new Nodo("LLAMADA", t.s, t.line, t.col);
                    if (!es(")")) { do n.add(expr()); while (acepta(",")); }
                    espera(")"); return n;
                }
                if (acepta(".")) {                                            // G32: campo -> ID '.' ('id'|'name')
                    Nodo n = new Nodo("CAMPO", t.s, t.line, t.col);
                    if (es("id") || es("name")) n.v2 = next().s; else throw error("'id' o 'name'");
                    return n;
                }
                return new Nodo("ID", t.s, t.line, t.col);
            }
            default: break;
        }
        if (es("true") || es("false")) { next(); return new Nodo("BOOL", t.s, t.line, t.col); }
        if (es("(")) { next(); Nodo e = expr(); espera(")"); return e; }
        if (es("[")) {                                                        // G25: listaLit
            next(); Nodo l = new Nodo("LISTA", null, t.line, t.col);
            do { Token id = esperaId(); l.add(new Nodo("ID", id.s, id.line, id.col)); } while (acepta(","));
            espera("]"); return l;
        }
        if (es("string")) {                                                   // G33: conversion -> string(expr)
            next(); espera("("); Nodo n = new Nodo("CAST", "string", t.line, t.col); n.add(expr()); espera(")"); return n;
        }
        throw error("una expresion");
    }
}
