package netlang;

import java.util.*;

/** Registro de errores semanticos (y lexicos/sintacticos) del compilador. */
public class Errores {
    public static class Error {
        public final String codigo, fase, mensaje;
        public final int linea, col;
        Error(String codigo, String fase, int linea, int col, String mensaje) {
            this.codigo = codigo; this.fase = fase; this.linea = linea; this.col = col; this.mensaje = mensaje;
        }
        @Override public String toString() {
            return String.format("[%s] Error %s, linea %d, col %d: %s", codigo, fase, linea, col, mensaje);
        }
    }

    // Codigos de error (tabla de la seccion 6.3 de la documentacion)
    public static final String LEX = "E00", NO_DECL = "E01", REDECL = "E02", TIPO_ASIG = "E03",
        TIPO_OP = "E04", COND = "E05", VLAN_NO_DECL = "E06", VLAN_DUP = "E07", VLAN_RANGO = "E08",
        IP_INV = "E09", FUNC_NO_DEF = "E10", ARG_NUM = "E11", ARG_TIPO = "E12", RETURN = "E13",
        FUERA_SWITCH = "E14", PUERTO_RANGO = "E15", PUERTO_DOBLE = "E16", DIV_CERO = "E17",
        EJEC = "E18", PREFIJO = "E19", LISTA = "E20", SINT = "E21";

    private final List<Error> lista = new ArrayList<>();

    public void add(String codigo, String fase, int linea, int col, String msg) {
        lista.add(new Error(codigo, fase, linea, col, msg));
    }
    public boolean hay() { return !lista.isEmpty(); }
    public List<Error> todos() { return lista; }
    public int cuantos() { return lista.size(); }
}
