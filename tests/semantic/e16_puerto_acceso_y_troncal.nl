// ESPERADO: E16
vlan ADMIN id 10 name "Administracion";
vlan LABS  id 20 name "Laboratorios";
switch SW1 {
    port 5 access LABS;
    port 5 trunk allow [ADMIN, LABS];
}
