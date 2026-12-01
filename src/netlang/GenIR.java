package netlang;

import java.util.*;

/**
 * Generador de codigo intermedio (cuadruplos). Las expresiones se recorren en postorden
 * usando una PILA SEMANTICA explicita: los operandos se apilan, cada operador desapila
 * sus argumentos, emite un cuadruplo con un temporal nuevo y apila ese temporal.
 */
public class GenIR {
    private static class Op { final String place; final Tipo tipo; Op(String p, Tipo t) { place = p; tipo = t; } public String toString() { return place; } }

    public static class PasoPila {
        public final int linea; public final String accion; public final String pila;
        PasoPila(int l, String a, String p) { linea = l; accion = a; pila = p; }
    }

    private final Programa prog;
    private Unidad u;
    private int nTemp, nEtq, linea;
    private final Deque<Op> pila = new ArrayDeque<>();
    public final List<PasoPila> traza = new ArrayList<>();

    public GenIR(TablaSimbolos ts) { prog = new Programa(ts); }

    public Programa generar(Nodo raiz) {
        Unidad main = new Unidad("principal", true);
        prog.unidades.add(main);
        for (Nodo n : raiz.h) {
            if (n.k.equals("FUNC")) continue;
            u = main; if (u.q.isEmpty()) { nTemp = 0; nEtq = 0; }
            // (las temporales y etiquetas de principal siguen numerandose entre elementos)
            sent(n);
        }
        u = main; emit("fin", "", "", "");
        for (Nodo n : raiz.h) if (n.k.equals("FUNC")) funcion(n);
        return prog;
    }

    private void funcion(Nodo n) {
        Unidad f = new Unidad(n.sym.irName, false);
        for (Nodo p : n.get(0).h) f.params.add(p.sym.irName);
        for (Nodo c : n.get(1).h) if (c.k.equals("VAR")) f.locales.add(c.sym.irName);
        prog.unidades.add(f);
        u = f; nTemp = 0; nEtq = 0;
        for (Nodo c : n.get(1).h) sent(c);
        linea = n.line; emit("ret", "", "", "");
    }

    // ------------------- utilidades -------------------
    private Cuad emit(String op, String a1, String a2, String r) {
        Cuad c = new Cuad(op, a1, a2, r); c.line = linea; u.q.add(c); return c;
    }
    private String temp() { return "t" + (++nTemp); }
    private String etq() { return "L" + (++nEtq); }
    private void label(String l) { emit("label", "", "", l); }

    private void push(Op o, String accion) { pila.push(o); registrar(accion); }
    private Op pop() { return pila.pop(); }
    private void registrar(String accion) {
        StringBuilder sb = new StringBuilder("[");
        List<Op> l = new ArrayList<>(pila); Collections.reverse(l);   // base -> tope
        for (int i = 0; i < l.size(); i++) { if (i > 0) sb.append(", "); sb.append(l.get(i).place); }
        traza.add(new PasoPila(linea, accion, sb.append("]").toString()));
    }

    // ------------------- sentencias -------------------
    private void sent(Nodo n) {
        linea = n.line;
        switch (n.k) {
            case "VAR": case "ASIG": {
                if (n.h.isEmpty()) break;
                gen(n.get(0)); Op x = pop();
                emit("=", x.place, "", n.sym.irName);
                break;
            }
            case "VLAN": {
                gen(n.get(0)); gen(n.get(1)); Op nm = pop(); Op id = pop();
                emit("vlan", id.place, nm.place, n.sym.irName);
                break;
            }
            case "SWITCH":
                emit("switch", n.v, "", "");
                for (Nodo c : n.h) sent(c);
                break;
            case "PORT_A": { gen(n.get(0)); Op p = pop(); emit("portA", p.place, n.sym.irName, ""); break; }
            case "PORT_T": { gen(n.get(0)); gen(n.get(1)); Op l = pop(); Op p = pop(); emit("portT", p.place, l.place, ""); break; }
            case "ADDR": {
                Nodo d = n.get(0);
                String dir = d.k.equals("IP") ? d.v : d.sym.irName;
                emit("addr", n.sym.irName, dir, String.valueOf(Integer.parseInt(n.get(1).v)));
                break;
            }
            case "IF": {
                gen(n.get(0)); Op c = pop();
                String lelse = n.h.size() == 3 ? etq() : null;
                String lfin = etq();
                if (n.h.size() == 3) {
                    emit("jpF", c.place, "", lelse);
                    for (Nodo s : n.get(1).h) sent(s);
                    emit("jmp", "", "", lfin);
                    label(lelse);
                    for (Nodo s : n.get(2).h) sent(s);
                } else {
                    emit("jpF", c.place, "", lfin);
                    for (Nodo s : n.get(1).h) sent(s);
                }
                label(lfin);
                break;
            }
            case "WHILE": {
                String lc = etq(), lfin = etq();
                label(lc);
                gen(n.get(0)); Op c = pop();
                emit("jpF", c.place, "", lfin);
                for (Nodo s : n.get(1).h) sent(s);
                emit("jmp", "", "", lc);
                label(lfin);
                break;
            }
            case "WARN": case "SHOW": {
                String k = n.k.toLowerCase();
                emit("wbeg", k, "", "");
                piezas(n.get(0));
                emit("wend", k, "", "");
                break;
            }
            case "RETURN": { gen(n.get(0)); Op x = pop(); emit("ret", x.place, "", ""); break; }
        }
    }

    /** Aplana una concatenacion de cadenas en piezas que se imprimen una a una. */
    private void piezas(Nodo e) {
        if (e.k.equals("BIN") && e.v.equals("+") && e.tipo == Tipo.STRING) { piezas(e.get(0)); piezas(e.get(1)); return; }
        if (e.k.equals("CAST")) { gen(e.get(0)); emit("wpI", pop().place, "", ""); return; }
        gen(e); Op x = pop();
        emit(e.tipo == Tipo.INT ? "wpI" : "wpS", x.place, "", "");
    }

    // ------------------- expresiones (postorden + pila semantica) -------------------
    private static String nombreOp(String op) {
        switch (op) { case "&&": return "and"; case "||": return "or"; default: return op; }
    }

    private void gen(Nodo n) {
        switch (n.k) {
            case "INT": push(new Op(String.valueOf(Integer.parseInt(n.v)), Tipo.INT), "push " + n.v); break;
            case "STR": push(new Op("\"" + n.v + "\"", Tipo.STRING), "push \"" + n.v + "\""); break;
            case "BOOL": push(new Op(n.v, Tipo.BOOL), "push " + n.v); break;
            case "IP": push(new Op(n.v, Tipo.IP), "push " + n.v); break;
            case "ID": push(new Op(n.sym.irName, n.tipo), "push " + n.sym.irName); break;
            case "LISTA": {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < n.h.size(); i++) { if (i > 0) sb.append(", "); sb.append(n.get(i).sym.irName); }
                String l = sb.append("]").toString();
                push(new Op(l, Tipo.LIST), "push " + l);
                break;
            }
            case "CAMPO": {
                String t = temp(); emit("campo", n.sym.irName, n.v2, t);
                push(new Op(t, n.tipo), "campo " + n.v + "." + n.v2 + " -> " + t);
                break;
            }
            case "CAST": {
                gen(n.get(0)); Op x = pop(); String t = temp();
                emit("str", x.place, "", t);
                push(new Op(t, Tipo.STRING), "pop " + x.place + "; emit (str); push " + t);
                break;
            }
            case "UN": {
                gen(n.get(0)); Op x = pop(); String t = temp();
                emit(n.v.equals("-") ? "neg" : "not", x.place, "", t);
                push(new Op(t, n.tipo), "pop " + x.place + "; emit (" + (n.v.equals("-") ? "neg" : "not") + "); push " + t);
                break;
            }
            case "BIN": {
                gen(n.get(0)); gen(n.get(1));
                Op y = pop(), x = pop();
                String ax = x.place, ay = y.place;
                if (n.tipo == Tipo.STRING) {                         // concatenacion: conversion implicita int -> string
                    if (x.tipo == Tipo.INT) { String c = temp(); emit("str", ax, "", c); ax = c; }
                    if (y.tipo == Tipo.INT) { String c = temp(); emit("str", ay, "", c); ay = c; }
                }
                String t = temp(); String op = n.tipo == Tipo.STRING ? "cat" : nombreOp(n.v);
                Cuad c = emit(op, ax, ay, t);
                if (n.v.equals("==") || n.v.equals("!=")) c.t = n.get(0).tipo;
                push(new Op(t, n.tipo), "pop " + y.place + ", pop " + x.place + "; emit (" + op + "); push " + t);
                break;
            }
            case "LLAMADA": {
                List<Op> args = new ArrayList<>();
                for (Nodo a : n.h) { gen(a); args.add(pop()); }
                for (Op a : args) emit("param", a.place, "", "");
                String t = temp();
                emit("call", n.sym.irName, String.valueOf(args.size()), t);
                push(new Op(t, n.tipo), "call " + n.v + "(" + args.size() + " arg); push " + t);
                break;
            }
            default: throw new IllegalStateException("expresion desconocida " + n.k);
        }
    }
}
