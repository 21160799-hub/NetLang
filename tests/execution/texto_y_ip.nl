// Cadenas, comparaciones de texto e IP, campos de VLAN y conversion string(int)
vlan LABS id 20 name "Laboratorios";
vlan DOCS id 30 name "Docentes";

switch SW1 {
    string campus = "ITO";
    ip gw = 192.168.20.1;
    int base = LABS.id;
    if (campus == "ITO") {
        show "campus " + campus + ", VLAN " + LABS.name + " con id " + base;
    }
    if (gw != 10.0.0.1) {
        show "puerta de enlace distinta de 10.0.0.1";
    }
    show "id de DOCS: " + string(DOCS.id);
    address LABS gw / 24;
}
