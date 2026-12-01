package netlang;

import java.util.*;

/** Genera el script Cisco IOS a partir de la configuracion obtenida en la ejecucion simulada. */
public class GenIOS {
    private static String mascara(int p) {
        long m = p == 0 ? 0 : (0xFFFFFFFFL << (32 - p)) & 0xFFFFFFFFL;
        return ((m >> 24) & 255) + "." + ((m >> 16) & 255) + "." + ((m >> 8) & 255) + "." + (m & 255);
    }
    private static String firma(VM.Puerto p) {
        if (p.modo.equals("access")) return "access:" + p.acceso.id;
        StringBuilder sb = new StringBuilder("trunk:");
        for (VM.Vlan v : p.permitidas) sb.append(v.id).append(",");
        return sb.toString();
    }
    private static void cuerpoPuerto(StringBuilder sb, VM.Puerto p) {
        if (p.modo.equals("access")) {
            sb.append(" switchport mode access\n switchport access vlan ").append(p.acceso.id).append("\n");
        } else {
            sb.append(" switchport mode trunk\n switchport trunk allowed vlan ");
            for (int i = 0; i < p.permitidas.size(); i++) { if (i > 0) sb.append(","); sb.append(p.permitidas.get(i).id); }
            sb.append("\n");
        }
    }

    public static String generar(VM vm) {
        StringBuilder sb = new StringBuilder();
        List<VM.ConfigSwitch> sws = vm.switches;
        if (sws.isEmpty()) { sws = new ArrayList<>(); sws.add(new VM.ConfigSwitch("(sin switch)")); }
        for (VM.ConfigSwitch c : sws) {
            sb.append("! ===== Switch ").append(c.nombre).append(" =====\n");
            for (String m : c.mensajes) sb.append(m).append("\n");
            for (VM.Vlan v : vm.vlanes.values()) sb.append("vlan ").append(v.id).append("\n name ").append(v.nombre).append("\n");
            sb.append("!\n");
            // agrupar puertos consecutivos con la misma configuracion en 'interface range'
            List<Integer> nums = new ArrayList<>(c.puertos.keySet());
            int i = 0;
            while (i < nums.size()) {
                int j = i;
                while (j + 1 < nums.size() && nums.get(j + 1) == nums.get(j) + 1
                       && firma(c.puertos.get(nums.get(j + 1))).equals(firma(c.puertos.get(nums.get(i))))) j++;
                if (j > i) sb.append("interface range fa0/").append(nums.get(i)).append(" - ").append(nums.get(j)).append("\n");
                else sb.append("interface fa0/").append(nums.get(i)).append("\n");
                cuerpoPuerto(sb, c.puertos.get(nums.get(i)));
                i = j + 1;
            }
            if (!c.direcciones.isEmpty() && !c.puertos.isEmpty()) sb.append("!\n");
            for (VM.Direccion d : c.direcciones.values()) {
                sb.append("interface vlan ").append(d.vlan.id).append("\n ip address ").append(d.ip).append(" ").append(mascara(d.prefijo)).append("\n no shutdown\n");
            }
        }
        return sb.toString();
    }
}
