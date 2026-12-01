// Factorial recursivo e iterativo
func int fact(int n) {
    if (n <= 1) {
        return 1;
    }
    return n * fact(n - 1);
}

func int factIter(int n) {
    int r = 1;
    int i = 2;
    while (i <= n) {
        r = r * i;
        i = i + 1;
    }
    return r;
}


func int mcd(int a, int b) {
    int r = 0;
    while (b != 0) {
        r = a - (a / b) * b;
        a = b;
        b = r;
    }
    return a;
}

switch PRUEBA {
    show "mcd(48, 18) = " + mcd(48, 18);
    int n = 0;
    while (n <= 8) {
        show n + "! = " + fact(n) + "  iterativo: " + factIter(n);
        n = n + 1;
    }
}
