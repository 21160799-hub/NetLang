; ======================================================================
; Codigo objeto generado por el compilador NetLang (x86 de 32 bits, NASM)
; Ensamblar: nasm -f elf32 salida.asm -o salida.o
;            ld -m elf_i386 salida.o -o salida
; ======================================================================

section .data               ; segmento de datos: variables globales y registros de VLAN
v_n_PRUEBA: dd 0                  ; int n   (.data+0)
v_cuenta: dd 0                  ; int cuenta   (.data+4)
lst_vacia: dd 0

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
str_1: db "! ===== Switch PRUEBA =====", 10, 0
str_2: db "! ", 0
str_3: db " es primo", 0
str_4: db "total de primos: ", 0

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
    ; 1 (switch, PRUEBA, -, -)
    mov eax, str_1
    call rt_print_str
    ; 2 (=, 1, -, n_PRUEBA)
    mov dword [v_n_PRUEBA], 1
    ; 3 (=, 0, -, cuenta)
    mov dword [v_cuenta], 0
.L4:
    ; 4 (<=, n_PRUEBA, 40, t1)
    mov eax, [v_n_PRUEBA]
    cmp eax, 40
    setle al
    movzx eax, al
    mov ecx, eax
    ; 5 (jpF, t1, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L16
    ; 6 (param, n_PRUEBA, -, -)
    ; 7 (call, esPrimo, 1, t2)
    push dword [v_n_PRUEBA]
    call f_esPrimo
    add esp, 4
    mov ecx, eax
    ; 8 (jpF, t2, -, L3)
    mov eax, ecx
    test eax, eax
    jz .L14
    ; 9 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 10 (wpI, n_PRUEBA, -, -)
    mov eax, [v_n_PRUEBA]
    call rt_print_int
    ; 11 (wpS, " es primo", -, -)
    mov eax, str_3
    call rt_print_str
    ; 12 (wend, show, -, -)
    call rt_print_nl
    ; 13 (+, cuenta, 1, cuenta)
    mov eax, [v_cuenta]
    add eax, 1
    mov [v_cuenta], eax
.L14:
    ; 14 (+, n_PRUEBA, 1, n_PRUEBA)
    mov eax, [v_n_PRUEBA]
    add eax, 1
    mov [v_n_PRUEBA], eax
    ; 15 (jmp, -, -, L1)
    jmp .L4
.L16:
    ; 16 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 17 (wpS, "total de primos: ", -, -)
    mov eax, str_4
    call rt_print_str
    ; 18 (wpI, cuenta, -, -)
    mov eax, [v_cuenta]
    call rt_print_int
    ; 19 (wend, show, -, -)
    call rt_print_nl
    ; 20 (fin, -, -, -)
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion esPrimo ----------------
f_esPrimo:
    push ebp
    mov ebp, esp
    sub esp, 20
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov dword [ebp-16], 0
    mov esi, [ebp+8]
    ; 1 (=, 2, -, d)
    mov dword [ebp-16], 2
    ; 2 (<, n, 2, t1)
    mov eax, esi
    cmp eax, 2
    setl al
    movzx eax, al
    mov edi, eax
    ; 3 (jpF, t1, -, L1)
    mov eax, edi
    test eax, eax
    jz .L5
    ; 4 (ret, false, -, -)
    mov eax, 0
    jmp .epilogo
.L5:
    ; 5 (*, d, d, t2)
    mov eax, [ebp-16]
    imul eax, [ebp-16]
    mov edi, eax
    ; 6 (<=, t2, n, t3)
    mov eax, edi
    cmp eax, esi
    setle al
    movzx eax, al
    mov ecx, eax
    ; 7 (jpF, t3, -, L3)
    mov eax, ecx
    test eax, eax
    jz .L16
    ; 8 (/, n, d, t4)
    mov eax, esi
    cdq
    mov ebx, [ebp-16]
    idiv ebx
    mov ecx, eax
    ; 9 (*, t4, d, t5)
    mov eax, ecx
    imul eax, [ebp-16]
    mov edi, eax
    ; 10 (-, n, t5, t6)
    mov eax, esi
    sub eax, edi
    mov ecx, eax
    ; 11 (==, t6, 0, t7)
    mov eax, ecx
    cmp eax, 0
    sete al
    movzx eax, al
    mov edi, eax
    ; 12 (jpF, t7, -, L4)
    mov eax, edi
    test eax, eax
    jz .L14
    ; 13 (ret, false, -, -)
    mov eax, 0
    jmp .epilogo
.L14:
    ; 14 (+, d, 1, d)
    mov eax, [ebp-16]
    add eax, 1
    mov [ebp-16], eax
    ; 15 (jmp, -, -, L2)
    jmp .L5
.L16:
    ; 16 (ret, true, -, -)
    mov eax, 1
    jmp .epilogo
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
