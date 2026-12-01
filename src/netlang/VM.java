package netlang;

import java.util.*;

/**
 * Ejecucion simulada del codigo intermedio. Como IOS no tiene condicionales ni ciclos,
 * el compilador ejecuta los cuadruplos (if/while/funciones) y obtiene la configuracion
 * plana de cada switch. Tambien cuenta instrucciones ejecutadas y profundidad de llamadas.
 */
public class VM {
    public static class Vlan { public final String ir; public final int id; public final String nombre;
        Vlan(String ir, int id, String nombre) { this.ir = ir; this.id = id; this.nombre = nombre; } }
    public static class Puerto { public String modo; public Vlan acceso; public List<Vlan> permitidas = new ArrayList<>(); public int linea; }
    public static class Direccion { public Vlan vlan; public String ip; public int prefijo; }
    public static class ConfigSwitch {
        public final String nombre; public final TreeMap<Integer, Puerto> puertos = new TreeMap<>();
        public final LinkedHashMap<String, Direccion> direcciones = new LinkedHashMap<>();
        public final List<String> mensajes = new ArrayList<>();
        ConfigSwitch(String n) { nombre = n; }
    }
    private static class Frame { final Unidad u; final Map<String, Object> v = new HashMap<>(); final Set<String> locales = new HashSet<>();
        Frame(Unidad u) { this.u = u; locales.addAll(u.params); locales.addAll(u.locales); } }
    private static class Parar extends RuntimeException { Parar() { super(null, null, false, false); } }

    public static final long LIMITE = 5_000_000L;
    private final Programa prog; private final Errores err;
    private final Map<String, Unidad> porNombre = new HashMap<>();
    private final Map<String, Object> globales = new HashMap<>();
    public final Map<String, Vlan> vlanes = new LinkedHashMap<>();
    public final List<ConfigSwitch> switches = new ArrayList<>();
    public final List<String> salida = new ArrayList<>();          // mensajes warn/show en orden de ejecucion
    private ConfigSwitch actual;
    private StringBuilder buf = new StringBuilder();
    private final List<String> argsPend = new ArrayList<>();
    public long ejecutadas = 0, llamadas = 0; public int profMax = 0; private int prof = 0;
    public boolean rastro = false;

    public VM(Programa prog, Errores err) {
        this.prog = prog; this.err = err;
        for (Unidad u : prog.unidades) porNombre.put(u.nombre, u);
    }

    public void ejecutar() {
        Unidad main = prog.principal();
        main.finalizar();
        for (Unidad u : prog.unidades) u.finalizar();
        Thread t = new Thread(null, () -> {
            try { correr(main, new Frame(main), new ArrayList<>()); }
            catch (Parar p) { /* error ya registrado */ }
            catch (StackOverflowError so) { err.add(Errores.EJEC, "ejecucion", 0, 0, "desbordamiento de pila en la ejecucion simulada (recursion infinita)"); }
        }, "vm", 512L * 1024 * 1024);
        t.start();
        try { t.join(); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
    }

    private void fallo(Cuad c, String msg) { err.add(Errores.EJEC, "ejecucion", c.line, 0, msg); throw new Parar(); }

    private Object defecto(String nombre) {
        Simbolo s = prog.porIr.get(nombre);
        Tipo t = s == null ? Tipo.INT : s.tipo;
        switch (t) { case STRING: case IP: return ""; case BOOL: return false; case LIST: return new ArrayList<String>(); default: return 0; }
    }

    private Object get(String n, Frame f) {
        if (f.v.containsKey(n)) return f.v.get(n);
        if (!f.u.esMain && f.locales.contains(n)) { Object d = defecto(n); f.v.put(n, d); return d; }
        if (globales.containsKey(n)) return globales.get(n);
        Object d = defecto(n); globales.put(n, d); return d;
    }
    private void set(String n, Object val, Frame f) {
        if (Cuad.esTemp(n) || (!f.u.esMain && f.locales.contains(n))) f.v.put(n, val); else globales.put(n, val);
    }
    @SuppressWarnings("unchecked")
    private Object val(String s, Frame f) {
        if (Cuad.esEntero(s)) return Integer.parseInt(s);
        if (Cuad.esBool(s)) return Boolean.parseBoolean(s);
        if (Cuad.esCadena(s)) return s.substring(1, s.length() - 1);
        if (Cuad.esIp(s)) return s;
        if (Cuad.esLista(s)) {
            List<String> l = new ArrayList<>();
            for (String x : s.substring(1, s.length() - 1).split(",")) l.add(x.trim());
            return l;
        }
        return get(s, f);
    }

    private ConfigSwitch cfg() { if (actual == null) { actual = new ConfigSwitch("(sin switch)"); switches.add(actual); } return actual; }

    @SuppressWarnings("unchecked")
    private Object correr(Unidad u, Frame f, List<String> args) {
        if (++prof > profMax) profMax = prof;
        if (prof > 5000) { err.add(Errores.EJEC, "ejecucion", 0, 0, "recursion demasiado profunda (mas de 5000 llamadas anidadas)"); throw new Parar(); }
        List<Cuad> q = u.plano; int pc = 0;
        while (pc < q.size()) {
            Cuad c = q.get(pc); pc++;
            if (++ejecutadas > LIMITE) fallo(c, "la ejecucion simulada excedio " + LIMITE + " instrucciones (posible ciclo infinito)");
            switch (c.op) {
                case "=": set(c.r, val(c.a1, f), f); break;
                case "+": case "-": case "*": case "/": case "<<": {
                    int a = (Integer) val(c.a1, f), b = (Integer) val(c.a2, f);
                    int r;
                    if (c.op.equals("+")) r = a + b; else if (c.op.equals("-")) r = a - b; else if (c.op.equals("*")) r = a * b;
                    else if (c.op.equals("<<")) r = a << b;
                    else { if (b == 0) fallo(c, "division entre cero en tiempo de ejecucion simulada"); r = a / b; }
                    set(c.r, r, f); break;
                }
                case "<": set(c.r, (Integer) val(c.a1, f) < (Integer) val(c.a2, f), f); break;
                case "<=": set(c.r, (Integer) val(c.a1, f) <= (Integer) val(c.a2, f), f); break;
                case ">": set(c.r, (Integer) val(c.a1, f) > (Integer) val(c.a2, f), f); break;
                case ">=": set(c.r, (Integer) val(c.a1, f) >= (Integer) val(c.a2, f), f); break;
                case "==": set(c.r, Objects.equals(val(c.a1, f), val(c.a2, f)), f); break;
                case "!=": set(c.r, !Objects.equals(val(c.a1, f), val(c.a2, f)), f); break;
                case "and": set(c.r, (Boolean) val(c.a1, f) && (Boolean) val(c.a2, f), f); break;
                case "or": set(c.r, (Boolean) val(c.a1, f) || (Boolean) val(c.a2, f), f); break;
                case "not": set(c.r, !(Boolean) val(c.a1, f), f); break;
                case "neg": set(c.r, -(Integer) val(c.a1, f), f); break;
                case "str": set(c.r, String.valueOf(val(c.a1, f)), f); break;
                case "cat": set(c.r, String.valueOf(val(c.a1, f)) + String.valueOf(val(c.a2, f)), f); break;
                case "campo": {
                    Vlan v = vlanes.get(c.a1);
                    if (v == null) fallo(c, "la VLAN '" + c.a1 + "' aun no se ha creado");
                    set(c.r, c.a2.equals("id") ? (Object) v.id : v.nombre, f); break;
                }
                case "jmp": pc = c.dest; break;
                case "jpF": if (!(Boolean) val(c.a1, f)) pc = c.dest; break;
                case "param": argsPend.add(c.a1); break;
                case "call": {
                    Unidad g = porNombre.get(c.a1);
                    int n = Integer.parseInt(c.a2);
                    List<Object> vals = new ArrayList<>();
                    List<String> src = new ArrayList<>(argsPend.subList(argsPend.size() - n, argsPend.size()));
                    for (int i = 0; i < n; i++) argsPend.remove(argsPend.size() - 1);
                    for (String s : src) vals.add(val(s, f));
                    Frame nf = new Frame(g);
                    for (int i = 0; i < n; i++) nf.v.put(g.params.get(i), vals.get(i));
                    llamadas++;
                    Object r = correr(g, nf, null);
                    set(c.r, r, f); break;
                }
                case "ret": { prof--; return c.a1.isEmpty() ? null : val(c.a1, f); }
                case "fin": prof--; return null;
                case "vlan": {
                    int id = (Integer) val(c.a1, f); String nombre = (String) val(c.a2, f);
                    Vlan v = new Vlan(c.r, id, nombre); vlanes.put(c.r, v); break;
                }
                case "switch": actual = new ConfigSwitch(c.a1); switches.add(actual); break;
                case "portA": case "portT": {
                    int p = (Integer) val(c.a1, f);
                    if (p < 1 || p > Semantico.MAX_PUERTOS) { err.add(Errores.PUERTO_RANGO, "ejecucion", c.line, 0, "puerto " + p + " fuera del rango 1-" + Semantico.MAX_PUERTOS + " del switch " + cfg().nombre); break; }
                    Puerto nuevo = new Puerto(); nuevo.linea = c.line;
                    if (c.op.equals("portA")) {
                        nuevo.modo = "access"; nuevo.acceso = vlanes.get(c.a2);
                        if (nuevo.acceso == null) fallo(c, "la VLAN '" + c.a2 + "' aun no se ha creado");
                    } else {
                        nuevo.modo = "trunk";
                        for (String nm : (List<String>) val(c.a2, f)) {
                            Vlan v = vlanes.get(nm); if (v == null) fallo(c, "la VLAN '" + nm + "' aun no se ha creado");
                            nuevo.permitidas.add(v);
                        }
                    }
                    Puerto previo = cfg().puertos.get(p);
                    if (previo != null) {
                        String m = previo.modo.equals(nuevo.modo)
                            ? "el puerto " + p + " ya fue configurado como " + previo.modo + " (linea " + previo.linea + ")"
                            : "el puerto " + p + " esta configurado como " + (previo.modo.equals("access") ? "acceso" : "troncal") + " (linea " + previo.linea + ") y tambien como " + (nuevo.modo.equals("access") ? "acceso" : "troncal");
                        err.add(Errores.PUERTO_DOBLE, "ejecucion", c.line, 0, m);
                    } else cfg().puertos.put(p, nuevo);
                    break;
                }
                case "addr": {
                    Direccion d = new Direccion(); d.vlan = vlanes.get(c.a1);
                    if (d.vlan == null) fallo(c, "la VLAN '" + c.a1 + "' aun no se ha creado");
                    d.ip = String.valueOf(val(c.a2, f)); d.prefijo = Integer.parseInt(c.r);
                    boolean ok = true;
                    String[] oc = d.ip.split("\\.");
                    if (oc.length != 4) ok = false; else for (String o : oc) { try { if (Integer.parseInt(o) > 255) ok = false; } catch (Exception ex) { ok = false; } }
                    if (!ok) { err.add(Errores.IP_INV, "ejecucion", c.line, 0, "direccion IP invalida: '" + d.ip + "'"); break; }
                    cfg().direcciones.put(d.vlan.ir, d); break;
                }
                case "wbeg": buf = new StringBuilder(); break;
                case "wpS": case "wpI": buf.append(String.valueOf(val(c.a1, f))); break;
                case "wend": {
                    String m = c.a1.equals("warn") ? "ADVERTENCIA: " + buf : buf.toString();
                    salida.add(m); cfg().mensajes.add(c.a1.equals("warn") ? "! ADVERTENCIA: " + buf : "! " + buf); break;
                }
                default: fallo(c, "instruccion desconocida: " + c.op);
            }
        }
        prof--;
        return null;
    }
}
