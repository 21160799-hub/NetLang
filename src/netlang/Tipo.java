package netlang;

/** Tipos de datos de NetLang (seccion 3.2 de la documentacion). */
public enum Tipo {
    INT("int"), STRING("string"), BOOL("bool"), IP("ip"), LIST("list"),
    VLAN("vlan"), VOID("void"), ERROR("error");

    public final String nombre;
    Tipo(String n) { nombre = n; }
    @Override public String toString() { return nombre; }

    /** Convierte la palabra reservada de tipo en el valor del enum. */
    public static Tipo deTexto(String s) {
        switch (s) {
            case "int": return INT;
            case "string": return STRING;
            case "bool": return BOOL;
            case "ip": return IP;
            case "list": return LIST;
            default: return ERROR;
        }
    }
}
