; ======================================================================
; Codigo objeto generado por el compilador NetLang (x86 de 32 bits, NASM)
; Ensamblar: nasm -f elf32 salida.asm -o salida.o
;            ld -m elf_i386 salida.o -o salida
; ======================================================================

section .data               ; segmento de datos: variables globales y registros de VLAN
v_ADMIN: dd 0, 0                  ; VLAN ADMIN: [id][nombre]   (.data+0)
v_LABS: dd 0, 0                  ; VLAN LABS: [id][nombre]   (.data+8)
v_DOCS: dd 0, 0                  ; VLAN DOCS: [id][nombre]   (.data+16)
v_p: dd 0                  ; int p   (.data+24)
v_hostsLabs: dd 0                  ; int hostsLabs   (.data+28)
lst_vacia: dd 0
lst_1: dd 3, v_ADMIN, v_LABS, v_DOCS          ; [ADMIN, LABS, DOCS]

section .rodata             ; literales de texto (terminados en 0)
s_vacio: db 0
s_nl: db 10, 0
s_coma: db ",", 0
s_esp: db " ", 0
s_vlan: db "vlan ", 0
s_nombre: db 10, " name ", 0
s_if_fa: db "interface fa0/", 0
s_acc: db 10, " switchport mode access", 10, " switchport access vlan ", 0
s_trk: db 10, " switchport mode trunk", 10, " switchport trunk allowed vlan ", 0
s_if_vlan: db "interface vlan ", 0
s_ipaddr: db 10, " ip address ", 0
s_noshut: db 10, " no shutdown", 10, 0
str_1: db "Administracion", 0
str_2: db "Laboratorios", 0
str_3: db "Docentes", 0
str_4: db "! ===== Switch SW1 =====", 10, 0
str_5: db "192.168.20.1", 0
str_6: db "255.255.255.0", 0

section .bss
numbuf: resb 16

section .text
global _start
_start:
    call netlang_main
    mov eax, 1
    xor ebx, ebx
    int 0x80


; ---------------- rutina principal ----------------
netlang_main:
    push ebp
    mov ebp, esp
    sub esp, 12
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    ; 1 (vlan, 10, "Administracion", ADMIN)
    mov dword [v_ADMIN], 10
    mov dword [v_ADMIN+4], str_1
    mov eax, [v_ADMIN]
    mov ebx, [v_ADMIN+4]
    call rt_vlan
    ; 2 (vlan, 20, "Laboratorios", LABS)
    mov dword [v_LABS], 20
    mov dword [v_LABS+4], str_2
    mov eax, [v_LABS]
    mov ebx, [v_LABS+4]
    call rt_vlan
    ; 3 (vlan, 30, "Docentes", DOCS)
    mov dword [v_DOCS], 30
    mov dword [v_DOCS+4], str_3
    mov eax, [v_DOCS]
    mov ebx, [v_DOCS+4]
    call rt_vlan
    ; 4 (switch, SW1, -, -)
    mov eax, str_4
    call rt_print_str
    ; 5 (=, 1, -, p)
    mov dword [v_p], 1
.L6:
    ; 6 (<=, p, 8, t1)
    mov eax, [v_p]
    cmp eax, 8
    setle al
    movzx eax, al
    mov ecx, eax
    ; 7 (jpF, t1, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L11
    ; 8 (portA, p, LABS, -)
    mov eax, [v_p]
    mov ebx, [v_LABS]
    call rt_port_a
    ; 9 (+, p, 1, p)
    mov eax, [v_p]
    add eax, 1
    mov [v_p], eax
    ; 10 (jmp, -, -, L1)
    jmp .L6
.L11:
    ; 11 (portA, 9, ADMIN, -)
    mov eax, 9
    mov ebx, [v_ADMIN]
    call rt_port_a
    ; 12 (portT, 24, [ADMIN, LABS, DOCS], -)
    mov eax, 24
    mov ebx, lst_1
    call rt_port_t
    ; 13 (addr, LABS, 192.168.20.1, 24)
    mov eax, v_LABS
    mov ebx, str_5
    mov edx, str_6
    call rt_addr
    ; 14 (fin, -, -, -)
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ================= rutinas de apoyo (preservan todos los registros) =================
rt_print_str:                ; eax = direccion de una cadena terminada en 0
    pushad
    mov esi, eax
    xor edx, edx
.largo:
    cmp byte [esi+edx], 0
    je .esc
    inc edx
    jmp .largo
.esc:
    mov eax, 4
    mov ebx, 1
    mov ecx, esi
    int 0x80
    popad
    ret

rt_print_int:                ; eax = entero con signo
    pushad
    mov edi, numbuf+15
    mov byte [edi], 0
    xor esi, esi
    test eax, eax
    jns .conv
    neg eax
    mov esi, 1
.conv:
    mov ebx, 10
.dig:
    xor edx, edx
    div ebx
    add dl, '0'
    dec edi
    mov [edi], dl
    test eax, eax
    jnz .dig
    test esi, esi
    jz .sal
    dec edi
    mov byte [edi], '-'
.sal:
    mov eax, edi
    call rt_print_str
    popad
    ret

rt_print_nl:
    push eax
    mov eax, s_nl
    call rt_print_str
    pop eax
    ret

rt_streq:                    ; eax, ebx = cadenas; devuelve eax = 1 si son iguales
    push esi
    push edi
    mov esi, eax
    mov edi, ebx
.cmp:
    mov al, [esi]
    cmp al, [edi]
    jne .no
    test al, al
    jz .si
    inc esi
    inc edi
    jmp .cmp
.si:
    mov eax, 1
    jmp .fin
.no:
    xor eax, eax
.fin:
    pop edi
    pop esi
    ret

rt_vlan:                     ; eax = id, ebx = nombre
    pushad
    mov esi, eax
    mov edi, ebx
    mov eax, s_vlan
    call rt_print_str
    mov eax, esi
    call rt_print_int
    mov eax, s_nombre
    call rt_print_str
    mov eax, edi
    call rt_print_str
    call rt_print_nl
    popad
    ret

rt_port_a:                   ; eax = puerto, ebx = id de la VLAN
    pushad
    mov esi, eax
    mov edi, ebx
    mov eax, s_if_fa
    call rt_print_str
    mov eax, esi
    call rt_print_int
    mov eax, s_acc
    call rt_print_str
    mov eax, edi
    call rt_print_int
    call rt_print_nl
    popad
    ret

rt_port_t:                   ; eax = puerto, ebx = tabla de la lista de VLANs
    pushad
    mov esi, eax
    mov edi, ebx
    mov eax, s_if_fa
    call rt_print_str
    mov eax, esi
    call rt_print_int
    mov eax, s_trk
    call rt_print_str
    mov ecx, [edi]
    xor esi, esi
.lp:
    cmp esi, ecx
    jge .fin
    test esi, esi
    jz .sinc
    mov eax, s_coma
    call rt_print_str
.sinc:
    mov eax, [edi+4+esi*4]
    mov eax, [eax]
    call rt_print_int
    inc esi
    jmp .lp
.fin:
    call rt_print_nl
    popad
    ret

rt_addr:                     ; eax = registro de la VLAN, ebx = IP, edx = mascara
    pushad
    mov esi, eax
    mov edi, ebx
    mov ecx, edx
    mov eax, s_if_vlan
    call rt_print_str
    mov eax, [esi]
    call rt_print_int
    mov eax, s_ipaddr
    call rt_print_str
    mov eax, edi
    call rt_print_str
    mov eax, s_esp
    call rt_print_str
    mov eax, ecx
    call rt_print_str
    mov eax, s_noshut
    call rt_print_str
    popad
    ret
