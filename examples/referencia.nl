vlan ADMIN id 10 name "Administracion";
vlan LABS  id 20 name "Laboratorios";
vlan DOCS  id 30 name "Docentes";

switch SW1 {
    int p = 1;
    int hostsLabs = 25;

    while (p <= 8) {
        port p access LABS;
        p = p + 1;
    }

    port 9 access ADMIN;
    port 24 trunk allow [ADMIN, LABS, DOCS];

    if (hostsLabs > 30) {
        warn "La VLAN LABS excede 30 hosts";
    } else {
        address LABS 192.168.20.1 / 24;
    }
}
