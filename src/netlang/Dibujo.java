package netlang;

import java.util.*;

/** Dibuja el arbol de una expresion en texto (raiz arriba, hijos abajo). */
public class Dibujo {
    private static class Bloque { List<String> l = new ArrayList<>(); int ancho, raiz; }

    public static String etiqueta(Nodo n) {
        switch (n.k) {
            case "STR": return "\"" + n.v + "\"";
            case "LLAMADA": return n.v + "()";
            case "CAMPO": return n.v + "." + n.v2;
            case "CAST": return "string()";
            case "LISTA": return "[ ]";
            default: return n.v;
        }
    }

    public static boolean esExpr(Nodo n) {
        switch (n.k) { case "BIN": case "UN": case "INT": case "STR": case "BOOL": case "IP": case "ID": case "CAMPO": case "CAST": case "LLAMADA": case "LISTA": return true; }
        return false;
    }

    public static String arbol(Nodo n) {
        Bloque b = dib(n);
        StringBuilder sb = new StringBuilder();
        for (String s : b.l) sb.append(s.replaceAll("\\s+$", "")).append("\n");
        return sb.toString();
    }

    private static String espacios(int n) { return n <= 0 ? "" : " ".repeat(n); }

    private static Bloque dib(Nodo n) {
        String et = etiqueta(n);
        List<Nodo> hijos = n.h;
        Bloque r = new Bloque();
        if (hijos.isEmpty()) { r.l.add(et); r.ancho = et.length(); r.raiz = et.length() / 2; return r; }
        List<Bloque> bs = new ArrayList<>(); for (Nodo h : hijos) bs.add(dib(h));
        int gap = 3, x = 0; int[] raices = new int[bs.size()];
        for (int i = 0; i < bs.size(); i++) { raices[i] = x + bs.get(i).raiz; x += bs.get(i).ancho + gap; }
        int ancho = x - gap;
        int rc = (raices[0] + raices[raices.length - 1]) / 2;
        int inicio = rc - et.length() / 2, desp = 0;
        if (inicio < 0) desp = -inicio;
        // fila de la etiqueta
        char[] f1 = new char[Math.max(ancho + desp, desp + inicio + et.length() + 0) + et.length() + 2]; Arrays.fill(f1, ' ');
        for (int i = 0; i < et.length(); i++) f1[desp + inicio + i] = et.charAt(i);
        // fila de conectores
        char[] f2 = new char[f1.length]; Arrays.fill(f2, ' ');
        if (bs.size() == 1) f2[desp + rc] = '│';
        else {
            for (int c = raices[0]; c <= raices[raices.length - 1]; c++) f2[desp + c] = '─';
            f2[desp + raices[0]] = '┌'; f2[desp + raices[raices.length - 1]] = '┐';
            for (int i = 1; i < raices.length - 1; i++) f2[desp + raices[i]] = '┬';
            boolean coincide = false; for (int i = 1; i < raices.length - 1; i++) if (raices[i] == rc) coincide = true;
            f2[desp + rc] = coincide ? '┼' : '┴';
        }
        r.l.add(new String(f1).replaceAll("\\s+$", "")); r.l.add(new String(f2).replaceAll("\\s+$", ""));
        int alto = 0; for (Bloque b : bs) alto = Math.max(alto, b.l.size());
        for (int fila = 0; fila < alto; fila++) {
            StringBuilder sb = new StringBuilder(espacios(desp));
            for (int i = 0; i < bs.size(); i++) {
                String s = fila < bs.get(i).l.size() ? bs.get(i).l.get(fila) : "";
                sb.append(s).append(espacios(bs.get(i).ancho - s.length() + (i < bs.size() - 1 ? gap : 0)));
            }
            r.l.add(sb.toString());
        }
        int anchoTotal = Math.max(ancho + desp, desp + inicio + et.length());
        r.ancho = anchoTotal; r.raiz = desp + rc;
        return r;
    }
}
