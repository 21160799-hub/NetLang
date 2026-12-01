// ESPERADO: E19
vlan LABS id 20 name "Laboratorios";
switch SW1 {
    address LABS 192.168.20.1 / 40;
}
