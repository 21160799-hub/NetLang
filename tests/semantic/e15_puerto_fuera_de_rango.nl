// ESPERADO: E15
vlan LABS id 20 name "Laboratorios";
switch SW1 {
    port 30 access LABS;
}
