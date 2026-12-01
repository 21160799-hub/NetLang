// Ciclo que configura puertos: el cuerpo tiene un calculo invariante (base * 2 + 1)
vlan ADMIN id 10 name "Administracion";
vlan LABS  id 20 name "Laboratorios";
vlan DOCS  id 30 name "Docentes";

switch SW1 {
    int base = 2;
    int p = 1;
    while (p <= 8) {
        port p access LABS;
        p = p + 1;
    }
    p = 10;
    while (p <= 12) {
        port p access DOCS;
        p = p + 1;
    }
    port 9 access ADMIN;
    port 24 trunk allow [ADMIN, LABS, DOCS];
    if (base * 2 + 1 > 4) {
        address LABS 192.168.20.1 / 24;
    }
}
