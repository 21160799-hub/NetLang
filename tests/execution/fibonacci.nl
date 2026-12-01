// Serie de Fibonacci (recursiva e iterativa) con funciones y ciclos
func int fib(int n) {
    if (n <= 1) {
        return n;
    }
    return fib(n - 1) + fib(n - 2);
}

func int fibIter(int n) {
    int a = 0;
    int b = 1;
    int i = 0;
    int t = 0;
    while (i < n) {
        t = a + b;
        a = b;
        b = t;
        i = i + 1;
    }
    return a;
}

switch PRUEBA {
    int k = 0;
    while (k <= 10) {
        show "fib(" + k + ") = " + fib(k) + "  iterativa: " + fibIter(k);
        k = k + 1;
    }
}
