// ESPERADO: E20
vlan ADMIN id 10 name "Administracion";
switch SW1 {
    port 24 trunk allow [ADMIN, FANTASMA];
}
