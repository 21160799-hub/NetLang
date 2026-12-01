package netlang;

import java.util.*;

/** Unidad de traduccion: la rutina principal o una funcion, con su lista de cuadruplos. */
public class Unidad {
    public static boolean TSV = false;   // salida separada por tabuladores (para generar documentacion)
    public final String nombre;
    public final boolean esMain;
    public final List<String> params = new ArrayList<>();   // nombres IR de los parametros
    public final List<String> locales = new ArrayList<>();  // nombres IR de las variables locales (funciones)
    public List<Cuad> q = new ArrayList<>();                // con pseudo-instrucciones label
    // resultado de finalizar()
    public List<Cuad> plano = new ArrayList<>();
    public Map<Integer, List<String>> etiquetas = new HashMap<>();

    public Unidad(String nombre, boolean esMain) { this.nombre = nombre; this.esMain = esMain; }

    public Unidad copia() {
        Unidad u = new Unidad(nombre, esMain);
        u.params.addAll(params); u.locales.addAll(locales);
        for (Cuad c : q) u.q.add(c.copia());
        return u;
    }

    /** Quita las etiquetas y resuelve cada salto al indice (0-based) de su cuadruplo destino. */
    public void finalizar() {
        plano = new ArrayList<>(); etiquetas = new HashMap<>();
        Map<String, Integer> pos = new HashMap<>();
        for (Cuad c : q) {
            if (c.esLabel()) { pos.put(c.r, plano.size()); etiquetas.computeIfAbsent(plano.size(), k -> new ArrayList<>()).add(c.r); }
            else plano.add(c);
        }
        for (Cuad c : plano) if (c.esSalto()) {
            Integer d = pos.get(c.r);
            if (d == null) throw new IllegalStateException("etiqueta sin definir " + c.r);
            c.dest = d;
        }
    }

    /** Tabla de cuadruplos con indices desde 1 (convencion B: jpF usa un booleano y salta a un indice). */
    public String tabla() {
        finalizar();
        StringBuilder sb = new StringBuilder();
        String fmt = TSV ? "%s\t%s\t%s\t%s\t%s\t%s%n" : "%-4s %-5s %-7s %-22s %-22s %s%n";
        sb.append(String.format(fmt, "N", "Etq", "Op", "Arg1", "Arg2", "Resultado"));
        for (int i = 0; i < plano.size(); i++) {
            Cuad c = plano.get(i);
            String etq = etiquetas.containsKey(i) ? String.join(",", etiquetas.get(i)) : "";
            String res = c.esSalto() ? String.valueOf(c.dest + 1) : (c.r.isEmpty() ? "-" : c.r);
            sb.append(String.format(TSV ? "%d\t%s\t%s\t%s\t%s\t%s%n" : "%-4d %-5s %-7s %-22s %-22s %s%n", i + 1, etq, c.op, c.a1.isEmpty() ? "-" : c.a1, c.a2.isEmpty() ? "-" : c.a2, res));
        }
        return sb.toString();
    }
}
