// Evaluaciones complejas y codigo redundante: subexpresiones comunes,
// simplificacion algebraica, constantes, codigo muerto y rama con condicion constante.
func int redundante(int a, int b) {
    int x = a * b + 10;
    int y = a * b + 20;
    int sinUso = 99;
    int z = x + 0;
    int w = (z * 1) + (y - y);
    return w + 2 * 3 * 4;
}

switch PRUEBA {
    int hosts = 25;
    int dos = 1 + 1;
    show "redundante(3, 4) = " + redundante(3, 4);
    if (hosts > 30) {
        show "rama imposible";
    } else {
        show "hosts = " + hosts + ", dos = " + dos;
    }
}
