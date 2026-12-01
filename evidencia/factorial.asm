; ======================================================================
; Codigo objeto generado por el compilador NetLang (x86 de 32 bits, NASM)
; Ensamblar: nasm -f elf32 salida.asm -o salida.o
;            ld -m elf_i386 salida.o -o salida
; ======================================================================

section .data               ; segmento de datos: variables globales y registros de VLAN
v_n_PRUEBA: dd 0                  ; int n   (.data+0)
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
str_3: db "mcd(48, 18) = ", 0
str_4: db "! = ", 0
str_5: db "  iterativo: ", 0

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
    ; 2 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 3 (wpS, "mcd(48, 18) = ", -, -)
    mov eax, str_3
    call rt_print_str
    ; 4 (param, 48, -, -)
    ; 5 (param, 18, -, -)
    ; 6 (call, mcd, 2, t1)
    push 18
    push 48
    call f_mcd
    add esp, 8
    mov ecx, eax
    ; 7 (wpI, t1, -, -)
    mov eax, ecx
    call rt_print_int
    ; 8 (wend, show, -, -)
    call rt_print_nl
    ; 9 (=, 0, -, n_PRUEBA)
    mov dword [v_n_PRUEBA], 0
.L10:
    ; 10 (<=, n_PRUEBA, 8, t2)
    mov eax, [v_n_PRUEBA]
    cmp eax, 8
    setle al
    movzx eax, al
    mov ecx, eax
    ; 11 (jpF, t2, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L25
    ; 12 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 13 (wpI, n_PRUEBA, -, -)
    mov eax, [v_n_PRUEBA]
    call rt_print_int
    ; 14 (wpS, "! = ", -, -)
    mov eax, str_4
    call rt_print_str
    ; 15 (param, n_PRUEBA, -, -)
    ; 16 (call, fact, 1, t3)
    push dword [v_n_PRUEBA]
    call f_fact
    add esp, 4
    mov ecx, eax
    ; 17 (wpI, t3, -, -)
    mov eax, ecx
    call rt_print_int
    ; 18 (wpS, "  iterativo: ", -, -)
    mov eax, str_5
    call rt_print_str
    ; 19 (param, n_PRUEBA, -, -)
    ; 20 (call, factIter, 1, t4)
    push dword [v_n_PRUEBA]
    call f_factIter
    add esp, 4
    mov ecx, eax
    ; 21 (wpI, t4, -, -)
    mov eax, ecx
    call rt_print_int
    ; 22 (wend, show, -, -)
    call rt_print_nl
    ; 23 (+, n_PRUEBA, 1, n_PRUEBA)
    mov eax, [v_n_PRUEBA]
    add eax, 1
    mov [v_n_PRUEBA], eax
    ; 24 (jmp, -, -, L1)
    jmp .L10
.L25:
    ; 25 (fin, -, -, -)
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion fact ----------------
f_fact:
    push ebp
    mov ebp, esp
    sub esp, 12
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov esi, [ebp+8]
    ; 1 (<=, n, 1, t1)
    mov eax, esi
    cmp eax, 1
    setle al
    movzx eax, al
    mov ecx, eax
    ; 2 (jpF, t1, -, L1)
    mov eax, ecx
    test eax, eax
    jz .L4
    ; 3 (ret, 1, -, -)
    mov eax, 1
    jmp .epilogo
.L4:
    ; 4 (-, n, 1, t2)
    mov eax, esi
    sub eax, 1
    mov ecx, eax
    ; 5 (param, t2, -, -)
    ; 6 (call, fact, 1, t3)
    push ecx
    call f_fact
    add esp, 4
    mov ecx, eax
    ; 7 (*, n, t3, t4)
    mov eax, esi
    imul eax, ecx
    mov edi, eax
    ; 8 (ret, t4, -, -)
    mov eax, edi
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion factIter ----------------
f_factIter:
    push ebp
    mov ebp, esp
    sub esp, 24
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov dword [ebp-16], 0
    xor ecx, ecx
    mov esi, [ebp+8]
    ; 1 (=, 1, -, r)
    mov dword [ebp-16], 1
    ; 2 (=, 2, -, i)
    mov ecx, 2
.L3:
    ; 3 (<=, i, n_factIter, t1)
    mov eax, ecx
    cmp eax, esi
    setle al
    movzx eax, al
    mov edi, eax
    ; 4 (jpF, t1, -, L2)
    mov eax, edi
    test eax, eax
    jz .L8
    ; 5 (*, r, i, r)
    mov eax, [ebp-16]
    imul eax, ecx
    mov [ebp-16], eax
    ; 6 (+, i, 1, i)
    mov eax, ecx
    add eax, 1
    mov ecx, eax
    ; 7 (jmp, -, -, L1)
    jmp .L3
.L8:
    ; 8 (ret, r, -, -)
    mov eax, [ebp-16]
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion mcd ----------------
f_mcd:
    push ebp
    mov ebp, esp
    sub esp, 20
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov dword [ebp-16], 0
    mov esi, [ebp+12]
.L1:
    ; 1 (!=, b, 0, t1)
    mov eax, esi
    cmp eax, 0
    setne al
    movzx eax, al
    mov ecx, eax
    ; 2 (jpF, t1, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L9
    ; 3 (/, a, b, t2)
    mov eax, [ebp+8]
    cdq
    mov ebx, esi
    idiv ebx
    mov ecx, eax
    ; 4 (*, t2, b, t3)
    mov eax, ecx
    imul eax, esi
    mov edi, eax
    ; 5 (-, a, t3, t4)
    mov eax, [ebp+8]
    sub eax, edi
    mov ecx, eax
    ; 6 (=, b, -, a)
    mov [ebp+8], esi
    ; 7 (=, t4, -, b)
    mov esi, ecx
    ; 8 (jmp, -, -, L1)
    jmp .L1
.L9:
    ; 9 (ret, a, -, -)
    mov eax, [ebp+8]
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
