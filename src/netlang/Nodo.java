package netlang;

import java.util.*;

/** Nodo del arbol sintactico abstracto (AST). Un solo tipo de nodo, distinguido por 'k'. */
public class Nodo {
    public final String k;          // clase: PROGRAMA, VAR, VLAN, SWITCH, FUNC, BIN, UN, INT, ID, ...
    public String v;                // valor: nombre, operador o literal
    public String v2;               // campo extra (p. ej. campo de una vlan: id | name)
    public final List<Nodo> h = new ArrayList<>();
    public final int line, col;
    // atributos semanticos (se llenan en el analisis semantico)
    public Tipo tipo;               // tipo sintetizado de la expresion
    public Tipo decl;               // tipo declarado (VAR, PARAM, FUNC)
    public Object cval;             // valor constante conocido en compilacion (Integer, Boolean, String)
    public Simbolo sym;             // simbolo al que se refiere un ID

    public Nodo(String k, String v, int line, int col) { this.k = k; this.v = v; this.line = line; this.col = col; }
    public Nodo add(Nodo n) { h.add(n); return this; }
    public Nodo get(int i) { return h.get(i); }
    @Override public String toString() { return k + (v != null ? "(" + v + ")" : ""); }
}
