package netlang;

import java.util.*;
import netlang.Simbolo.Cat;

/**
 * Analisis semantico dirigido por la sintaxis: recorre el AST evaluando atributos
 * (tipo, valor constante, simbolo), llena la tabla de simbolos/direcciones y registra errores.
 */
public class Semantico {
    public static final int MAX_PUERTOS = 24;

    public final TablaSimbolos ts = new TablaSimbolos();
    private final Errores err;
    private Simbolo funcActual = null;
    private boolean enSwitch = false;
    private int nLocales = 0;
    private final Map<Integer, Simbolo> idsVlan = new HashMap<>();

    public Semantico(Errores err) { this.err = err; }

    private void e(String cod, Nodo n, String msg) { err.add(cod, "semantico", n.line, n.col, msg); }
    private void e(String cod, int line, int col, String msg) { err.add(cod, "semantico", line, col, msg); }

    public void analizar(Nodo prog) {
        // Pasada 1: registrar las firmas de las funciones (pueden usarse antes de su definicion)
        for (Nodo n : prog.h) if (n.k.equals("FUNC")) registrarFuncion(n);
        // Pasada 2: recorrido en orden de aparicion
        for (Nodo n : prog.h) {
            switch (n.k) {
                case "VAR": declVar(n); break;
                case "VLAN": declVlan(n); break;
                case "SWITCH": declSwitch(n); break;
                case "FUNC": declFunc(n); break;
            }
        }
    }

    private boolean tipoAdmitido(Tipo t) { return t == Tipo.INT || t == Tipo.STRING || t == Tipo.BOOL; }

    private void registrarFuncion(Nodo n) {
        Simbolo s = new Simbolo(n.v, Cat.FUNC, n.decl, "global", n.line);
        if (!tipoAdmitido(n.decl)) e(Errores.TIPO_OP, n, "tipo de retorno no admitido en funciones: " + n.decl);
        for (Nodo p : n.get(0).h) {
            if (!tipoAdmitido(p.decl)) e(Errores.TIPO_OP, p, "tipo de parametro no admitido: " + p.decl);
            s.params.add(p.decl); s.paramNombres.add(p.v);
        }
        s.dir = "codigo";
        if (!ts.declarar(s)) e(Errores.REDECL, n, "la funcion '" + n.v + "' ya fue declarada");
        n.sym = s;
    }

    // ---------------- declaraciones ----------------
    private void declVar(Nodo n) {
        Tipo t = n.decl;
        if (!n.h.isEmpty()) {
            Tipo ti = expr(n.get(0));
            if (ti != Tipo.ERROR && ti != t)
                e(Errores.TIPO_ASIG, n, "no se puede asignar " + ti + " a la variable '" + n.v + "' de tipo " + t);
        }
        Simbolo s = new Simbolo(n.v, Cat.VAR, t, ts.ambitoActual(), n.line);
        if (!ts.declarar(s)) { e(Errores.REDECL, n, "la variable '" + n.v + "' ya fue declarada en el ambito " + ts.ambitoActual()); }
        else if (funcActual == null) ts.asignarDato(s, 4);
        else s.dir = "ebp-" + (16 + 4 * nLocales++);
        n.sym = s;
    }

    private void declVlan(Nodo n) {
        Tipo ti = expr(n.get(0));
        Tipo tn = expr(n.get(1));
        Integer id = null;
        if (ti != Tipo.ERROR && ti != Tipo.INT) e(Errores.TIPO_ASIG, n, "el ID de la VLAN debe ser int, no " + ti);
        else if (ti == Tipo.INT) {
            if (!(n.get(0).cval instanceof Integer)) e(Errores.VLAN_RANGO, n, "el ID de la VLAN '" + n.v + "' debe ser una expresion constante");
            else {
                id = (Integer) n.get(0).cval;
                if (id < 1 || id > 4094) e(Errores.VLAN_RANGO, n, "ID de VLAN fuera del rango 1-4094: " + id);
                else if (idsVlan.containsKey(id))
                    e(Errores.VLAN_DUP, n, "ID de VLAN duplicado: " + id + " (ya lo usa '" + idsVlan.get(id).nombre + "', linea " + idsVlan.get(id).linea + ")");
            }
        }
        if (tn != Tipo.ERROR && tn != Tipo.STRING) e(Errores.TIPO_ASIG, n, "el nombre de la VLAN debe ser string, no " + tn);
        Simbolo s = new Simbolo(n.v, Cat.VLAN, Tipo.VLAN, "global", n.line);
        if (!ts.declarar(s)) e(Errores.REDECL, n, "el nombre '" + n.v + "' ya fue declarado");
        else {
            ts.asignarDato(s, 8);
            s.idVlan = id;
            if (n.get(1).cval instanceof String) s.nombreVlan = (String) n.get(1).cval;
            if (id != null && !idsVlan.containsKey(id) && id >= 1 && id <= 4094) idsVlan.put(id, s);
        }
        n.sym = s;
    }

    private void declSwitch(Nodo n) {
        Simbolo s = new Simbolo(n.v, Cat.SWITCH, Tipo.VOID, "global", n.line);
        s.dir = "-";
        if (!ts.declarar(s)) e(Errores.REDECL, n, "el switch '" + n.v + "' ya fue declarado");
        n.sym = s;
        ts.entrar("switch " + n.v); enSwitch = true;
        for (Nodo c : n.h) { if (c.k.equals("VAR")) declVar(c); else sent(c); }
        enSwitch = false; ts.salir();
    }

    private void declFunc(Nodo n) {
        Simbolo fs = n.sym;
        funcActual = fs; nLocales = 0;
        ts.entrar("func " + n.v);
        int i = 0;
        for (Nodo p : n.get(0).h) {
            Simbolo ps = new Simbolo(p.v, Cat.PARAM, p.decl, "func " + n.v, p.line);
            if (!ts.declarar(ps)) e(Errores.REDECL, p, "el parametro '" + p.v + "' esta repetido");
            ps.dir = "ebp+" + (8 + 4 * i++);
            p.sym = ps;
        }
        Nodo cuerpo = n.get(1);
        for (Nodo c : cuerpo.h) { if (c.k.equals("VAR")) declVar(c); else sent(c); }
        if (!terminaConReturn(cuerpo.h))
            e(Errores.RETURN, n, "la funcion '" + n.v + "' puede terminar sin ejecutar return");
        ts.salir(); funcActual = null;
    }

    private boolean terminaConReturn(List<Nodo> sents) {
        if (sents.isEmpty()) return false;
        Nodo u = sents.get(sents.size() - 1);
        if (u.k.equals("RETURN")) return true;
        if (u.k.equals("IF") && u.h.size() == 3) return terminaConReturn(u.get(1).h) && terminaConReturn(u.get(2).h);
        return false;
    }

    // ---------------- sentencias ----------------
    private void sent(Nodo n) {
        switch (n.k) {
            case "VAR": declVar(n); break;
            case "ASIG": {
                Simbolo s = ts.buscar(n.v);
                Tipo te = expr(n.get(0));
                if (s == null) { e(Errores.NO_DECL, n, "variable no declarada: '" + n.v + "'"); break; }
                n.sym = s;
                if (s.cat != Cat.VAR && s.cat != Cat.PARAM) { e(Errores.TIPO_ASIG, n, "'" + n.v + "' no es una variable y no admite asignacion"); break; }
                if (te != Tipo.ERROR && te != s.tipo)
                    e(Errores.TIPO_ASIG, n, "no se puede asignar " + te + " a '" + n.v + "' de tipo " + s.tipo);
                break;
            }
            case "PORT_A": {
                dentroDeSwitch(n, "port");
                puerto(n.get(0), n);
                n.sym = vlanDeclarada(n.v, n.v2, n, "el puerto se asigna a la VLAN '" + n.v + "', que no esta declarada");
                break;
            }
            case "PORT_T": {
                dentroDeSwitch(n, "port");
                puerto(n.get(0), n);
                Tipo tl = expr(n.get(1));
                if (tl != Tipo.ERROR && tl != Tipo.LIST) e(Errores.TIPO_ASIG, n, "'trunk allow' requiere una lista de VLANs, no " + tl);
                break;
            }
            case "ADDR": {
                dentroDeSwitch(n, "address");
                n.sym = vlanDeclarada(n.v, n.v2, n, "la direccion se asigna a la VLAN '" + n.v + "', que no esta declarada");
                Nodo d = n.get(0);
                if (d.k.equals("IP")) expr(d);
                else { Tipo t = expr(d); if (t != Tipo.ERROR && t != Tipo.IP) e(Errores.TIPO_ASIG, d, "se esperaba una variable de tipo ip, no " + t); }
                try {
                    int pre = Integer.parseInt(n.get(1).v);
                    if (pre < 0 || pre > 32) e(Errores.PREFIJO, n.get(1), "longitud de prefijo fuera del rango 0-32: " + pre);
                } catch (NumberFormatException ex) { e(Errores.PREFIJO, n.get(1), "longitud de prefijo invalida: " + n.get(1).v); }
                break;
            }
            case "IF": {
                Tipo t = expr(n.get(0));
                if (t != Tipo.ERROR && t != Tipo.BOOL) e(Errores.COND, n, "la condicion del if debe ser bool, no " + t);
                for (int i = 1; i < n.h.size(); i++) for (Nodo c : n.get(i).h) sent(c);
                break;
            }
            case "WHILE": {
                Tipo t = expr(n.get(0));
                if (t != Tipo.ERROR && t != Tipo.BOOL) e(Errores.COND, n, "la condicion del while debe ser bool, no " + t);
                for (Nodo c : n.get(1).h) sent(c);
                break;
            }
            case "WARN": case "SHOW": {
                Tipo t = expr(n.get(0));
                if (t != Tipo.ERROR && t != Tipo.STRING)
                    e(Errores.TIPO_ASIG, n, n.k.toLowerCase() + " requiere una expresion string (por ejemplo \"texto\" + valor), no " + t);
                break;
            }
            case "RETURN": {
                Tipo t = expr(n.get(0));
                if (funcActual == null) { e(Errores.RETURN, n, "return solo se permite dentro de una funcion"); break; }
                if (t != Tipo.ERROR && t != funcActual.tipo)
                    e(Errores.RETURN, n, "la funcion '" + funcActual.nombre + "' devuelve " + funcActual.tipo + " pero return entrega " + t);
                break;
            }
        }
    }

    private void dentroDeSwitch(Nodo n, String que) {
        if (!enSwitch || funcActual != null) e(Errores.FUERA_SWITCH, n, "'" + que + "' solo se permite directamente dentro de un switch");
    }

    private void puerto(Nodo ex, Nodo n) {
        Tipo t = expr(ex);
        if (t != Tipo.ERROR && t != Tipo.INT) { e(Errores.TIPO_ASIG, ex, "el numero de puerto debe ser int, no " + t); return; }
        if (ex.cval instanceof Integer) {
            int v = (Integer) ex.cval;
            if (v < 1 || v > MAX_PUERTOS) e(Errores.PUERTO_RANGO, ex, "puerto " + v + " fuera del rango 1-" + MAX_PUERTOS + " del switch");
        }
    }

    private Simbolo vlanDeclarada(String nombre, String pos, Nodo n, String msg) {
        Simbolo s = ts.buscar(nombre);
        if (s == null || s.cat != Cat.VLAN) {
            int l = n.line, c = n.col;
            if (pos != null) { String[] q = pos.split(":"); l = Integer.parseInt(q[0]); c = Integer.parseInt(q[1]); }
            e(Errores.VLAN_NO_DECL, l, c, msg);
            return null;
        }
        s.usado = true;
        return s;
    }

    // ---------------- expresiones: atributos tipo y cval ----------------
    public Tipo expr(Nodo n) { Tipo t = expr0(n); n.tipo = t; return t; }

    private Tipo expr0(Nodo n) {
        switch (n.k) {
            case "INT":
                try { n.cval = Integer.parseInt(n.v); } catch (NumberFormatException ex) { e(Errores.TIPO_OP, n, "entero demasiado grande: " + n.v); return Tipo.ERROR; }
                return Tipo.INT;
            case "STR": n.cval = n.v; return Tipo.STRING;
            case "BOOL": n.cval = n.v.equals("true"); return Tipo.BOOL;
            case "IP":
                for (String o : n.v.split("\\.")) {
                    if (o.length() > 3 || Integer.parseInt(o) > 255) { e(Errores.IP_INV, n, "direccion IP invalida: " + n.v + " (cada octeto debe estar entre 0 y 255)"); break; }
                }
                n.cval = null; return Tipo.IP;
            case "ID": {
                Simbolo s = ts.buscar(n.v);
                if (s == null) { e(Errores.NO_DECL, n, "variable no declarada: '" + n.v + "'"); return Tipo.ERROR; }
                n.sym = s; s.usado = true;
                if (s.cat == Cat.FUNC) { e(Errores.TIPO_OP, n, "la funcion '" + n.v + "' debe invocarse con parentesis"); return Tipo.ERROR; }
                if (s.cat == Cat.SWITCH) { e(Errores.TIPO_OP, n, "'" + n.v + "' es un switch, no un valor"); return Tipo.ERROR; }
                return s.tipo;
            }
            case "LISTA": {
                for (Nodo id : n.h) {
                    Simbolo s = ts.buscar(id.v);
                    if (s == null || s.cat != Cat.VLAN) { e(Errores.LISTA, id, "el elemento '" + id.v + "' de la lista no es una VLAN declarada"); }
                    else { id.sym = s; id.tipo = Tipo.VLAN; s.usado = true; }
                }
                return Tipo.LIST;
            }
            case "CAMPO": {
                Simbolo s = ts.buscar(n.v);
                if (s == null || s.cat != Cat.VLAN) { e(Errores.VLAN_NO_DECL, n, "'" + n.v + "' no es una VLAN declarada"); return Tipo.ERROR; }
                n.sym = s; s.usado = true;
                if (n.v2.equals("id")) { n.cval = s.idVlan; return Tipo.INT; }
                n.cval = s.nombreVlan; return Tipo.STRING;
            }
            case "CAST": {
                Tipo t = expr(n.get(0));
                if (t == Tipo.ERROR) return Tipo.ERROR;
                if (t != Tipo.INT) { e(Errores.TIPO_OP, n, "conversion no permitida: " + t + " -> string (solo int -> string)"); return Tipo.ERROR; }
                if (n.get(0).cval != null) n.cval = String.valueOf(n.get(0).cval);
                return Tipo.STRING;
            }
            case "LLAMADA": return llamada(n);
            case "UN": {
                Tipo t = expr(n.get(0));
                if (t == Tipo.ERROR) return Tipo.ERROR;
                if (n.v.equals("-")) {
                    if (t != Tipo.INT) { e(Errores.TIPO_OP, n, "el operador '-' unario requiere int, no " + t); return Tipo.ERROR; }
                    if (n.get(0).cval != null) n.cval = -(Integer) n.get(0).cval;
                    return Tipo.INT;
                }
                if (t != Tipo.BOOL) { e(Errores.TIPO_OP, n, "el operador '!' requiere bool, no " + t); return Tipo.ERROR; }
                if (n.get(0).cval != null) n.cval = !(Boolean) n.get(0).cval;
                return Tipo.BOOL;
            }
            case "BIN": return binaria(n);
        }
        return Tipo.ERROR;
    }

    private Tipo llamada(Nodo n) {
        List<Tipo> ta = new ArrayList<>();
        for (Nodo a : n.h) ta.add(expr(a));
        Simbolo s = ts.buscar(n.v);
        if (s == null || s.cat != Cat.FUNC) { e(Errores.FUNC_NO_DEF, n, "la funcion '" + n.v + "' no esta definida"); return Tipo.ERROR; }
        n.sym = s; s.usado = true;
        if (ta.size() != s.params.size()) {
            e(Errores.ARG_NUM, n, "la funcion '" + n.v + "' espera " + s.params.size() + " argumento(s) y recibio " + ta.size());
            return s.tipo;
        }
        for (int i = 0; i < ta.size(); i++)
            if (ta.get(i) != Tipo.ERROR && ta.get(i) != s.params.get(i))
                e(Errores.ARG_TIPO, n.get(i), "argumento " + (i + 1) + " de '" + n.v + "': se esperaba " + s.params.get(i) + " y se recibio " + ta.get(i));
        return s.tipo;
    }

    private Tipo binaria(Nodo n) {
        Tipo a = expr(n.get(0)), b = expr(n.get(1));
        if (a == Tipo.ERROR || b == Tipo.ERROR) return Tipo.ERROR;
        String op = n.v; Tipo r;
        switch (op) {
            case "+":
                if (a == Tipo.INT && b == Tipo.INT) r = Tipo.INT;
                else if ((a == Tipo.STRING && (b == Tipo.STRING || b == Tipo.INT)) || (a == Tipo.INT && b == Tipo.STRING)) r = Tipo.STRING;
                else return malTipo(n, a, b);
                break;
            case "-": case "*": case "/":
                if (a == Tipo.INT && b == Tipo.INT) r = Tipo.INT; else return malTipo(n, a, b);
                break;
            case "<": case "<=": case ">": case ">=":
                if (a == Tipo.INT && b == Tipo.INT) r = Tipo.BOOL; else return malTipo(n, a, b);
                break;
            case "==": case "!=":
                if (a == b && (a == Tipo.INT || a == Tipo.STRING || a == Tipo.BOOL || a == Tipo.IP)) r = Tipo.BOOL;
                else return malTipo(n, a, b);
                break;
            default: // && ||
                if (a == Tipo.BOOL && b == Tipo.BOOL) r = Tipo.BOOL; else return malTipo(n, a, b);
        }
        Object x = n.get(0).cval, y = n.get(1).cval;
        if (x != null && y != null) {
            if (op.equals("/") && (Integer) y == 0) { e(Errores.DIV_CERO, n, "division entre cero en una expresion constante"); return Tipo.ERROR; }
            n.cval = Optimizador.plegar(op, x, y);
        } else if (op.equals("/") && y instanceof Integer && (Integer) y == 0) {
            e(Errores.DIV_CERO, n, "division entre cero");
            return Tipo.ERROR;
        }
        return r;
    }

    private Tipo malTipo(Nodo n, Tipo a, Tipo b) {
        String extra = "";
        if ((a == Tipo.BOOL && b == Tipo.INT) || (a == Tipo.INT && b == Tipo.BOOL)) extra = " (bool no se mezcla con int)";
        else if ((a == Tipo.IP) != (b == Tipo.IP) && (n.v.equals("==") || n.v.equals("!="))) extra = " (ip solo se compara con otro ip)";
        e(Errores.TIPO_OP, n, "el operador '" + n.v + "' no se puede aplicar a " + a + " y " + b + extra);
        return Tipo.ERROR;
    }
}
