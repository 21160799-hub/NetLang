package netlang;

import java.util.*;

/**
 * Generador de codigo objeto: traduce los cuadruplos (optimizados) a ensamblador x86 de 32 bits
 * (sintaxis NASM, Linux). Incluye asignacion de registros por barrido lineal (ECX, ESI, EDI),
 * segmento de datos para variables y literales de texto, y marco de pila (stack frame) por rutina.
 */
public class GenX86 {
    public static class Unsoportado extends RuntimeException { public Unsoportado(String m) { super(m); } }

    private static class Intervalo {
        final String nombre; int ini, fin; boolean cruzaLlamada; String reg; Integer slot; final boolean esTemp;
        Intervalo(String n, int ini, int fin, boolean t) { nombre = n; this.ini = ini; this.fin = fin; esTemp = t; }
    }

    private static final String[] POOL = {"ecx", "esi", "edi"};

    private final Programa prog;
    private final StringBuilder txt = new StringBuilder();
    private final LinkedHashMap<String, String> cadenas = new LinkedHashMap<>();   // contenido -> etiqueta
    private final LinkedHashMap<String, String> listas = new LinkedHashMap<>();    // literal de lista -> etiqueta
    private final Set<String> ipLits = new HashSet<>();
    // informacion para reportes
    public final LinkedHashMap<String, List<String>> asignacion = new LinkedHashMap<>();
    public final Map<String, Integer> marco = new LinkedHashMap<>();
    public int derrames = 0;

    // estado por unidad
    private Unidad u; private Map<String, String> loc;
    private int idxLocal;

    public GenX86(Programa p) { prog = p; }

    private void e(String s) { txt.append("    ").append(s).append("\n"); }
    private void lab(String s) { txt.append(s).append(":\n"); }
    private void com(String s) { txt.append("    ; ").append(s).append("\n"); }

    private static boolean esReg(String s) { for (String r : POOL) if (r.equals(s)) return true; return s.equals("eax") || s.equals("ebx") || s.equals("edx"); }

    private String cad(String contenido) {
        return cadenas.computeIfAbsent(contenido, k -> "str_" + (cadenas.size() + 1));
    }
    private String lista(String lit) { return listas.computeIfAbsent(lit, k -> "lst_" + (listas.size() + 1)); }
    private static String mascara(int p) {
        long m = p == 0 ? 0 : (0xFFFFFFFFL << (32 - p)) & 0xFFFFFFFFL;
        return ((m >> 24) & 255) + "." + ((m >> 16) & 255) + "." + ((m >> 8) & 255) + "." + (m & 255);
    }

    // ------------------------------------------------------------------ asignacion de registros
    private List<Intervalo> intervalos() {
        List<Cuad> q = u.plano; Map<String, Intervalo> mapa = new LinkedHashMap<>();
        Set<String> candidatas = new HashSet<>(); candidatas.addAll(u.params); candidatas.addAll(u.locales);
        for (int i = 0; i < q.size(); i++) {
            Cuad c = q.get(i); List<String> nombres = new ArrayList<>(c.usos()); if (c.def() != null) nombres.add(c.def());
            for (String n : nombres) {
                boolean temp = Cuad.esTemp(n);
                if (!temp && !candidatas.contains(n)) continue;
                Intervalo iv = mapa.get(n);
                if (iv == null) { iv = new Intervalo(n, temp ? i : 0, i, temp); mapa.put(n, iv); } else iv.fin = Math.max(iv.fin, i);
            }
        }
        for (String n : candidatas) if (!mapa.containsKey(n)) { /* no se usa: no necesita registro */ }
        // extension por ciclos (aristas hacia atras)
        for (int pasada = 0; pasada < 3; pasada++)
            for (int j = 0; j < q.size(); j++) {
                Cuad c = q.get(j);
                if (!c.op.equals("jmp") || c.dest > j) continue;
                int h = c.dest;
                for (Intervalo iv : mapa.values()) if (iv.ini <= j && iv.fin >= h && (iv.ini < h || !iv.esTemp)) { iv.fin = Math.max(iv.fin, j); iv.ini = Math.min(iv.ini, h); }
            }
        for (int i = 0; i < q.size(); i++) if (q.get(i).op.equals("call"))
            for (Intervalo iv : mapa.values()) if (iv.ini < i && iv.fin > i) iv.cruzaLlamada = true;
        List<Intervalo> l = new ArrayList<>(mapa.values());
        l.sort(Comparator.comparingInt((Intervalo x) -> x.ini).thenComparingInt(x -> x.fin));
        return l;
    }

    private int nSlots;
    private void barrido(List<Intervalo> ivs) {
        List<Intervalo> activos = new ArrayList<>();
        for (Intervalo iv : ivs) {
            activos.removeIf(a -> a.fin < iv.ini);
            Set<String> ocupados = new HashSet<>(); for (Intervalo a : activos) if (a.reg != null) ocupados.add(a.reg);
            String libre = null;
            for (String r : POOL) { if (r.equals("ecx") && iv.cruzaLlamada) continue; if (!ocupados.contains(r)) { libre = r; break; } }
            if (libre != null) { iv.reg = libre; activos.add(iv); continue; }
            // sin registro libre: se derrama el intervalo activo que termina mas tarde (si es mejor que el actual)
            Intervalo peor = null;
            for (Intervalo a : activos) if (a.reg != null && !(a.reg.equals("ecx") && iv.cruzaLlamada) && (peor == null || a.fin > peor.fin)) peor = a;
            if (peor != null && peor.fin > iv.fin) { iv.reg = peor.reg; peor.reg = null; peor.slot = nSlots++; derrames++; activos.add(iv); }
            else { iv.slot = nSlots++; derrames++; }
        }
    }

    // ------------------------------------------------------------------ operandos
    private String loc(String o) {
        if (Cuad.esEntero(o)) return o;
        if (Cuad.esBool(o)) return o.equals("true") ? "1" : "0";
        if (Cuad.esCadena(o)) return cad((String) Cuad.valor(o));
        if (Cuad.esIp(o)) return cad(o);
        if (Cuad.esLista(o)) return lista(o);
        String l = loc.get(o);
        if (l != null) return l;
        Simbolo s = prog.porIr.get(o);
        if (s != null && s.estatico) return s.cat == Simbolo.Cat.VLAN ? "v_" + o : "[v_" + o + "]";
        throw new IllegalStateException("operando sin ubicacion: " + o + " en " + u.nombre);
    }
    private static boolean mem(String s) { return s.startsWith("["); }

    private void mov(String d, String s) {
        if (d.equals(s)) return;
        if (mem(d) && mem(s)) { e("mov eax, " + s); e("mov " + d + ", eax"); }
        else if (mem(d) && !esReg(s)) e("mov dword " + d + ", " + s);
        else e("mov " + d + ", " + s);
    }
    private void ld(String reg, String o) { mov(reg, loc(o)); }
    private void st(String o, String reg) { mov(loc(o), reg); }

    // ------------------------------------------------------------------ generacion
    public String generar() {
        // las unidades deben estar finalizadas
        for (Unidad x : prog.unidades) x.finalizar();
        StringBuilder cuerpo = new StringBuilder();
        for (Unidad x : prog.unidades) { txt.setLength(0); unidad(x); cuerpo.append(txt); }
        return cabecera() + datos() + "\nsection .text\nglobal _start\n_start:\n    call netlang_main\n    mov eax, 1\n    xor ebx, ebx\n    int 0x80\n\n"
            + cuerpo + RUNTIME;
    }

    private String nombreRutina(Unidad x) { return x.esMain ? "netlang_main" : "f_" + x.nombre; }

    private void unidad(Unidad x) {
        u = x; loc = new HashMap<>(); nSlots = 0; idxLocal = 0;
        List<Cuad> q = u.plano;
        List<Intervalo> ivs = intervalos();
        barrido(ivs);
        int nLoc = u.locales.size();
        List<String> info = new ArrayList<>();
        for (Intervalo iv : ivs) {
            String l;
            if (iv.reg != null) l = iv.reg;
            else if (iv.esTemp) l = "[ebp-" + (16 + 4 * nLoc + 4 * iv.slot) + "]";
            else if (u.params.contains(iv.nombre)) l = "[ebp+" + (8 + 4 * u.params.indexOf(iv.nombre)) + "]";
            else l = "[ebp-" + (16 + 4 * u.locales.indexOf(iv.nombre)) + "]";
            if (!iv.esTemp || true) loc.put(iv.nombre, l);
            info.add(String.format("%-8s [%d,%d]%s -> %s", iv.nombre, iv.ini + 1, iv.fin + 1, iv.cruzaLlamada ? " (cruza llamada)" : "", l.startsWith("[") ? "memoria " + l : l.toUpperCase()));
        }
        for (int i = 0; i < u.params.size(); i++) loc.putIfAbsent(u.params.get(i), "[ebp+" + (8 + 4 * i) + "]");
        for (int i = 0; i < nLoc; i++) loc.putIfAbsent(u.locales.get(i), "[ebp-" + (16 + 4 * i) + "]");
        asignacion.put(u.nombre, info);
        int tam = 12 + 4 * nLoc + 4 * nSlots;
        marco.put(u.nombre, tam);

        txt.append("\n; ---------------- ").append(u.esMain ? "rutina principal" : "funcion " + u.nombre).append(" ----------------\n");
        lab(nombreRutina(u));
        e("push ebp"); e("mov ebp, esp"); e("sub esp, " + tam);
        e("mov [ebp-4], ebx"); e("mov [ebp-8], esi"); e("mov [ebp-12], edi");
        for (int i = 0; i < nLoc; i++) {                                      // locales inician en 0
            String l = loc.get(u.locales.get(i));
            if (esReg(l)) e("xor " + l + ", " + l); else e("mov dword " + l + ", 0");
        }
        for (int i = 0; i < u.params.size(); i++) {                          // parametros asignados a registro
            String l = loc.get(u.params.get(i));
            if (esReg(l)) e("mov " + l + ", [ebp+" + (8 + 4 * i) + "]");
        }
        List<String> pend = new ArrayList<>();
        for (int i = 0; i < q.size(); i++) {
            if (u.etiquetas.containsKey(i)) lab(".L" + (i + 1));
            Cuad c = q.get(i);
            com((i + 1) + " " + c);
            cuad(c, pend);
        }
        if (u.etiquetas.containsKey(q.size())) lab(".L" + (q.size() + 1));
        lab(".epilogo");
        e("mov ebx, [ebp-4]"); e("mov esi, [ebp-8]"); e("mov edi, [ebp-12]");
        e("mov esp, ebp"); e("pop ebp"); e("ret");
    }

    private static String setcc(String op) {
        switch (op) { case "<": return "setl"; case "<=": return "setle"; case ">": return "setg"; case ">=": return "setge"; case "==": return "sete"; default: return "setne"; }
    }

    private void cuad(Cuad c, List<String> pend) {
        switch (c.op) {
            case "=": mov(loc(c.r), loc(c.a1)); break;
            case "+": ld("eax", c.a1); e("add eax, " + loc(c.a2)); st(c.r, "eax"); break;
            case "-": ld("eax", c.a1); e("sub eax, " + loc(c.a2)); st(c.r, "eax"); break;
            case "*": ld("eax", c.a1);
                if (Cuad.esEntero(c.a2)) e("imul eax, eax, " + c.a2); else e("imul eax, " + loc(c.a2));
                st(c.r, "eax"); break;
            case "/": ld("eax", c.a1); e("cdq"); ld("ebx", c.a2); e("idiv ebx"); st(c.r, "eax"); break;
            case "<<": ld("eax", c.a1); e("shl eax, " + c.a2); st(c.r, "eax"); break;
            case "<": case "<=": case ">": case ">=": case "==": case "!=":
                if ((c.op.equals("==") || c.op.equals("!=")) && (c.t == Tipo.STRING || c.t == Tipo.IP)) {
                    ld("eax", c.a1); ld("ebx", c.a2); e("call rt_streq");
                    if (c.op.equals("!=")) e("xor eax, 1");
                } else {
                    ld("eax", c.a1); e("cmp eax, " + loc(c.a2)); e(setcc(c.op) + " al"); e("movzx eax, al");
                }
                st(c.r, "eax"); break;
            case "and": ld("eax", c.a1); e("and eax, " + loc(c.a2)); st(c.r, "eax"); break;
            case "or": ld("eax", c.a1); e("or eax, " + loc(c.a2)); st(c.r, "eax"); break;
            case "not": ld("eax", c.a1); e("xor eax, 1"); st(c.r, "eax"); break;
            case "neg": ld("eax", c.a1); e("neg eax"); st(c.r, "eax"); break;
            case "cat": case "str":
                throw new Unsoportado("linea " + c.line + ": la concatenacion dinamica de cadenas (" + c.op + ") no esta soportada en el backend x86; use warn/show con el texto y los valores");
            case "campo": e("mov eax, [" + loc(c.a1) + (c.a2.equals("id") ? "" : "+4") + "]"); st(c.r, "eax"); break;
            case "jmp": e("jmp .L" + (c.dest + 1)); break;
            case "jpF": ld("eax", c.a1); e("test eax, eax"); e("jz .L" + (c.dest + 1)); break;
            case "param": pend.add(c.a1); break;
            case "call": {
                int n = Integer.parseInt(c.a2);
                List<String> args = new ArrayList<>(pend.subList(pend.size() - n, pend.size()));
                for (int i = 0; i < n; i++) pend.remove(pend.size() - 1);
                for (int i = n - 1; i >= 0; i--) { String l = loc(args.get(i)); e(mem(l) ? "push dword " + l : "push " + l); }
                e("call f_" + c.a1);
                if (n > 0) e("add esp, " + (4 * n));
                st(c.r, "eax"); break;
            }
            case "ret": if (!c.a1.isEmpty()) ld("eax", c.a1); e("jmp .epilogo"); break;
            case "fin": break;
            case "vlan":
                mov("[v_" + c.r + "]", loc(c.a1)); mov("[v_" + c.r + "+4]", loc(c.a2));
                e("mov eax, [v_" + c.r + "]"); e("mov ebx, [v_" + c.r + "+4]"); e("call rt_vlan"); break;
            case "switch": e("mov eax, " + cad("! ===== Switch " + c.a1 + " =====\n")); e("call rt_print_str"); break;
            case "portA": ld("eax", c.a1); e("mov ebx, [" + loc(c.a2) + "]"); e("call rt_port_a"); break;
            case "portT": ld("eax", c.a1); ld("ebx", c.a2); e("call rt_port_t"); break;
            case "addr":
                e("mov eax, " + loc(c.a1)); ld("ebx", c.a2); e("mov edx, " + cad(mascara(Integer.parseInt(c.r)))); e("call rt_addr"); break;
            case "wbeg": e("mov eax, " + cad(c.a1.equals("warn") ? "! ADVERTENCIA: " : "! ")); e("call rt_print_str"); break;
            case "wpS": ld("eax", c.a1); e("call rt_print_str"); break;
            case "wpI": ld("eax", c.a1); e("call rt_print_int"); break;
            case "wend": e("call rt_print_nl"); break;
            default: throw new Unsoportado("instruccion no soportada: " + c.op);
        }
    }

    // ------------------------------------------------------------------ secciones de datos
    private String cabecera() {
        return "; ======================================================================\n"
             + "; Codigo objeto generado por el compilador NetLang (x86 de 32 bits, NASM)\n"
             + "; Ensamblar: nasm -f elf32 salida.asm -o salida.o\n"
             + ";            ld -m elf_i386 salida.o -o salida\n"
             + "; ======================================================================\n";
    }

    private String datos() {
        // forzar la creacion de etiquetas de literales antes de volcar los datos
        StringBuilder sb = new StringBuilder();
        sb.append("\nsection .data               ; segmento de datos: variables globales y registros de VLAN\n");
        for (Simbolo s : prog.ts.todos) {
            if (!s.estatico) continue;
            if (s.cat == Simbolo.Cat.VLAN) sb.append("v_").append(s.irName).append(": dd 0, 0                  ; VLAN ").append(s.nombre).append(": [id][nombre]   (").append(s.dir).append(")\n");
            else {
                String ini = (s.tipo == Tipo.STRING || s.tipo == Tipo.IP) ? "s_vacio" : (s.tipo == Tipo.LIST ? "lst_vacia" : "0");
                sb.append("v_").append(s.irName).append(": dd ").append(ini).append("                  ; ").append(s.tipo).append(" ").append(s.nombre).append("   (").append(s.dir).append(")\n");
            }
        }
        sb.append("lst_vacia: dd 0\n");
        for (Map.Entry<String, String> l : listas.entrySet()) {
            String[] nombres = l.getKey().substring(1, l.getKey().length() - 1).split(",");
            sb.append(l.getValue()).append(": dd ").append(nombres.length);
            for (String n : nombres) sb.append(", v_").append(n.trim());
            sb.append("          ; ").append(l.getKey()).append("\n");
        }
        sb.append("\nsection .rodata             ; literales de texto (terminados en 0)\n");
        sb.append("s_vacio: db 0\ns_nl: db 10, 0\ns_coma: db \",\", 0\ns_esp: db \" \", 0\n");
        sb.append("s_vlan: db \"vlan \", 0\ns_nombre: db 10, \" name \", 0\ns_if_fa: db \"interface fa0/\", 0\n");
        sb.append("s_acc: db 10, \" switchport mode access\", 10, \" switchport access vlan \", 0\n");
        sb.append("s_trk: db 10, \" switchport mode trunk\", 10, \" switchport trunk allowed vlan \", 0\n");
        sb.append("s_if_vlan: db \"interface vlan \", 0\ns_ipaddr: db 10, \" ip address \", 0\ns_noshut: db 10, \" no shutdown\", 10, 0\n");
        for (Map.Entry<String, String> c : cadenas.entrySet()) sb.append(c.getValue()).append(": db ").append(db(c.getKey())).append("\n");
        sb.append("\nsection .bss\nnumbuf: resb 16\n");
        return sb.toString();
    }

    /** Convierte un texto en una lista de bytes/cadenas valida para la directiva db de NASM. */
    private static String db(String s) {
        StringBuilder sb = new StringBuilder(); StringBuilder tramo = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch == '\n') { if (tramo.length() > 0) { sb.append("\"").append(tramo).append("\", "); tramo.setLength(0); } sb.append("10, "); }
            else tramo.append(ch);
        }
        if (tramo.length() > 0) sb.append("\"").append(tramo).append("\", ");
        return sb.append("0").toString();
    }

    private static final String RUNTIME =
        "\n; ================= rutinas de apoyo (preservan todos los registros) =================\n"
      + "rt_print_str:                ; eax = direccion de una cadena terminada en 0\n"
      + "    pushad\n    mov esi, eax\n    xor edx, edx\n.largo:\n    cmp byte [esi+edx], 0\n    je .esc\n    inc edx\n    jmp .largo\n"
      + ".esc:\n    mov eax, 4\n    mov ebx, 1\n    mov ecx, esi\n    int 0x80\n    popad\n    ret\n\n"
      + "rt_print_int:                ; eax = entero con signo\n"
      + "    pushad\n    mov edi, numbuf+15\n    mov byte [edi], 0\n    xor esi, esi\n    test eax, eax\n    jns .conv\n    neg eax\n    mov esi, 1\n"
      + ".conv:\n    mov ebx, 10\n.dig:\n    xor edx, edx\n    div ebx\n    add dl, '0'\n    dec edi\n    mov [edi], dl\n    test eax, eax\n    jnz .dig\n"
      + "    test esi, esi\n    jz .sal\n    dec edi\n    mov byte [edi], '-'\n.sal:\n    mov eax, edi\n    call rt_print_str\n    popad\n    ret\n\n"
      + "rt_print_nl:\n    push eax\n    mov eax, s_nl\n    call rt_print_str\n    pop eax\n    ret\n\n"
      + "rt_streq:                    ; eax, ebx = cadenas; devuelve eax = 1 si son iguales\n"
      + "    push esi\n    push edi\n    mov esi, eax\n    mov edi, ebx\n.cmp:\n    mov al, [esi]\n    cmp al, [edi]\n    jne .no\n    test al, al\n    jz .si\n"
      + "    inc esi\n    inc edi\n    jmp .cmp\n.si:\n    mov eax, 1\n    jmp .fin\n.no:\n    xor eax, eax\n.fin:\n    pop edi\n    pop esi\n    ret\n\n"
      + "rt_vlan:                     ; eax = id, ebx = nombre\n"
      + "    pushad\n    mov esi, eax\n    mov edi, ebx\n    mov eax, s_vlan\n    call rt_print_str\n    mov eax, esi\n    call rt_print_int\n"
      + "    mov eax, s_nombre\n    call rt_print_str\n    mov eax, edi\n    call rt_print_str\n    call rt_print_nl\n    popad\n    ret\n\n"
      + "rt_port_a:                   ; eax = puerto, ebx = id de la VLAN\n"
      + "    pushad\n    mov esi, eax\n    mov edi, ebx\n    mov eax, s_if_fa\n    call rt_print_str\n    mov eax, esi\n    call rt_print_int\n"
      + "    mov eax, s_acc\n    call rt_print_str\n    mov eax, edi\n    call rt_print_int\n    call rt_print_nl\n    popad\n    ret\n\n"
      + "rt_port_t:                   ; eax = puerto, ebx = tabla de la lista de VLANs\n"
      + "    pushad\n    mov esi, eax\n    mov edi, ebx\n    mov eax, s_if_fa\n    call rt_print_str\n    mov eax, esi\n    call rt_print_int\n"
      + "    mov eax, s_trk\n    call rt_print_str\n    mov ecx, [edi]\n    xor esi, esi\n.lp:\n    cmp esi, ecx\n    jge .fin\n    test esi, esi\n    jz .sinc\n"
      + "    mov eax, s_coma\n    call rt_print_str\n.sinc:\n    mov eax, [edi+4+esi*4]\n    mov eax, [eax]\n    call rt_print_int\n    inc esi\n    jmp .lp\n"
      + ".fin:\n    call rt_print_nl\n    popad\n    ret\n\n"
      + "rt_addr:                     ; eax = registro de la VLAN, ebx = IP, edx = mascara\n"
      + "    pushad\n    mov esi, eax\n    mov edi, ebx\n    mov ecx, edx\n    mov eax, s_if_vlan\n    call rt_print_str\n    mov eax, [esi]\n    call rt_print_int\n"
      + "    mov eax, s_ipaddr\n    call rt_print_str\n    mov eax, edi\n    call rt_print_str\n    mov eax, s_esp\n    call rt_print_str\n    mov eax, ecx\n"
      + "    call rt_print_str\n    mov eax, s_noshut\n    call rt_print_str\n    popad\n    ret\n";
}
