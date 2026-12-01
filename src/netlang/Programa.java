package netlang;

import java.util.*;

/** Resultado del frente del compilador: unidades de cuadruplos, tabla de simbolos y tipos de variables. */
public class Programa {
    public final List<Unidad> unidades = new ArrayList<>();
    public final TablaSimbolos ts;
    public final Map<String, Simbolo> porIr = new HashMap<>();
    public Programa(TablaSimbolos ts) {
        this.ts = ts;
        for (Simbolo s : ts.todos) porIr.put(s.irName, s);
    }
    public Unidad principal() { for (Unidad u : unidades) if (u.esMain) return u; return null; }
    public Programa copia() {
        Programa p = new Programa(ts);
        for (Unidad u : unidades) p.unidades.add(u.copia());
        return p;
    }
}
