package netlang;

import java.util.*;

/** Entrada de la tabla de simbolos (y de direcciones). */
public class Simbolo {
    public enum Cat { VAR, PARAM, VLAN, FUNC, SWITCH }

    public final String nombre;
    public String irName;            // nombre unico usado en el codigo intermedio
    public final Cat cat;
    public Tipo tipo;                // tipo (para FUNC: tipo de retorno)
    public final String ambito;      // "global", "switch SW1", "func fact"
    public final int linea;
    public String dir = "-";         // direccion: .data+N, ebp+N, ebp-N
    public int tam = 4;              // bytes
    public Integer idVlan;           // ID de la VLAN (solo cat VLAN)
    public String nombreVlan;        // nombre de la VLAN (solo cat VLAN)
    public List<Tipo> params = new ArrayList<>();   // solo FUNC
    public List<String> paramNombres = new ArrayList<>();
    public boolean estatico;         // vive en el segmento de datos
    public boolean usado;

    public Simbolo(String nombre, Cat cat, Tipo tipo, String ambito, int linea) {
        this.nombre = nombre; this.irName = nombre; this.cat = cat; this.tipo = tipo; this.ambito = ambito; this.linea = linea;
    }
}
