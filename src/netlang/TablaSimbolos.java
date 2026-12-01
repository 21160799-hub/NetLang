package netlang;

import java.util.*;

/** Tabla de simbolos con ambitos anidados (global > switch/funcion) y asignacion de direcciones. */
public class TablaSimbolos {
    private final Deque<Map<String, Simbolo>> pila = new ArrayDeque<>();
    private final Deque<String> nombres = new ArrayDeque<>();
    public final List<Simbolo> todos = new ArrayList<>();
    private final Set<String> irUsados = new HashSet<>();
    private int dataOff = 0;                         // siguiente desplazamiento libre del segmento de datos

    public TablaSimbolos() { entrar("global"); }

    public void entrar(String nombre) { pila.push(new LinkedHashMap<>()); nombres.push(nombre); }
    public void salir() { pila.pop(); nombres.pop(); }
    public String ambitoActual() { return nombres.peek(); }
    public boolean enGlobal() { return pila.size() == 1; }

    /** Declara un simbolo en el ambito actual. Devuelve false si ya existe en ese ambito. */
    public boolean declarar(Simbolo s) {
        Map<String, Simbolo> actual = pila.peek();
        if (actual.containsKey(s.nombre)) return false;
        actual.put(s.nombre, s);
        todos.add(s);
        String base = s.nombre;
        if (base.matches("t[0-9]+|L[0-9]+")) base = base + "_v";
        String ir = base;
        if (irUsados.contains(ir)) ir = base + "_" + s.ambito.substring(s.ambito.lastIndexOf(' ') + 1);
        int k = 2; while (irUsados.contains(ir)) ir = base + "_" + (k++);
        irUsados.add(ir); s.irName = ir;
        return true;
    }

    /** Busca un nombre desde el ambito actual hacia afuera. */
    public Simbolo buscar(String nombre) {
        for (Map<String, Simbolo> m : pila) { Simbolo s = m.get(nombre); if (s != null) return s; }
        return null;
    }

    /** Reserva espacio en el segmento de datos (globales, locales de switch y registros de VLAN). */
    public void asignarDato(Simbolo s, int bytes) {
        s.estatico = true; s.tam = bytes; s.dir = ".data+" + dataOff; dataOff += bytes;
    }
    public int tamDatos() { return dataOff; }
}
