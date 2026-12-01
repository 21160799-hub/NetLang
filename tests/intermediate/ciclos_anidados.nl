// Ciclos anidados con calculos invariantes, multiplicaciones por potencia de 2,
// subexpresiones repetidas y constantes. Sirve para medir la optimizacion.
func int sumaCuadricula(int n) {
    int i = 0;
    int j = 0;
    int total = 0;
    int k = 4;
    while (i < n) {
        j = 0;
        while (j < n) {
            total = total + i * 8 + (n * 2 + k * 3);
            j = j + 1;
        }
        i = i + 1;
    }
    return total;
}

switch PRUEBA {
    show "sumaCuadricula(5) = " + sumaCuadricula(5);
}
