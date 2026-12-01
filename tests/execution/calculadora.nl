// Calculadora con funciones y una funcion que usa a otras
func int suma(int a, int b) { return a + b; }
func int resta(int a, int b) { return a - b; }
func int mult(int a, int b) { return a * b; }
func int div(int a, int b) { return a / b; }

func int potencia(int base, int exp) {
    int r = 1;
    while (exp > 0) {
        r = mult(r, base);
        exp = resta(exp, 1);
    }
    return r;
}

switch PRUEBA {
    show "7 + 5 = " + suma(7, 5);
    show "7 - 5 = " + resta(7, 5);
    show "7 * 5 = " + mult(7, 5);
    show "35 / 5 = " + div(35, 5);
    show "2 ^ 10 = " + potencia(2, 10);
    show "(3 + 4) * (10 - 6) = " + mult(suma(3, 4), resta(10, 6));
    show "negativo: " + resta(3, 10);
}
