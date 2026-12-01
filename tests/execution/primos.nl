// Numeros primos hasta 40 con una funcion booleana
func bool esPrimo(int n) {
    int d = 2;
    if (n < 2) {
        return false;
    }
    while (d * d <= n) {
        if (n - (n / d) * d == 0) {
            return false;
        }
        d = d + 1;
    }
    return true;
}

switch PRUEBA {
    int n = 1;
    int cuenta = 0;
    while (n <= 40) {
        if (esPrimo(n)) {
            show n + " es primo";
            cuenta = cuenta + 1;
        }
        n = n + 1;
    }
    show "total de primos: " + cuenta;
}
