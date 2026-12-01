; ======================================================================
; Codigo objeto generado por el compilador NetLang (x86 de 32 bits, NASM)
; Ensamblar: nasm -f elf32 salida.asm -o salida.o
;            ld -m elf_i386 salida.o -o salida
; ======================================================================

section .data               ; segmento de datos: variables globales y registros de VLAN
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
str_3: db "7 + 5 = ", 0
str_4: db "7 - 5 = ", 0
str_5: db "7 * 5 = ", 0
str_6: db "35 / 5 = ", 0
str_7: db "2 ^ 10 = ", 0
str_8: db "(3 + 4) * (10 - 6) = ", 0
str_9: db "negativo: ", 0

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
    ; 3 (wpS, "7 + 5 = ", -, -)
    mov eax, str_3
    call rt_print_str
    ; 4 (param, 7, -, -)
    ; 5 (param, 5, -, -)
    ; 6 (call, suma, 2, t1)
    push 5
    push 7
    call f_suma
    add esp, 8
    mov ecx, eax
    ; 7 (wpI, t1, -, -)
    mov eax, ecx
    call rt_print_int
    ; 8 (wend, show, -, -)
    call rt_print_nl
    ; 9 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 10 (wpS, "7 - 5 = ", -, -)
    mov eax, str_4
    call rt_print_str
    ; 11 (param, 7, -, -)
    ; 12 (param, 5, -, -)
    ; 13 (call, resta, 2, t2)
    push 5
    push 7
    call f_resta
    add esp, 8
    mov ecx, eax
    ; 14 (wpI, t2, -, -)
    mov eax, ecx
    call rt_print_int
    ; 15 (wend, show, -, -)
    call rt_print_nl
    ; 16 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 17 (wpS, "7 * 5 = ", -, -)
    mov eax, str_5
    call rt_print_str
    ; 18 (param, 7, -, -)
    ; 19 (param, 5, -, -)
    ; 20 (call, mult, 2, t3)
    push 5
    push 7
    call f_mult
    add esp, 8
    mov ecx, eax
    ; 21 (wpI, t3, -, -)
    mov eax, ecx
    call rt_print_int
    ; 22 (wend, show, -, -)
    call rt_print_nl
    ; 23 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 24 (wpS, "35 / 5 = ", -, -)
    mov eax, str_6
    call rt_print_str
    ; 25 (param, 35, -, -)
    ; 26 (param, 5, -, -)
    ; 27 (call, div, 2, t4)
    push 5
    push 35
    call f_div
    add esp, 8
    mov ecx, eax
    ; 28 (wpI, t4, -, -)
    mov eax, ecx
    call rt_print_int
    ; 29 (wend, show, -, -)
    call rt_print_nl
    ; 30 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 31 (wpS, "2 ^ 10 = ", -, -)
    mov eax, str_7
    call rt_print_str
    ; 32 (param, 2, -, -)
    ; 33 (param, 10, -, -)
    ; 34 (call, potencia, 2, t5)
    push 10
    push 2
    call f_potencia
    add esp, 8
    mov ecx, eax
    ; 35 (wpI, t5, -, -)
    mov eax, ecx
    call rt_print_int
    ; 36 (wend, show, -, -)
    call rt_print_nl
    ; 37 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 38 (wpS, "(3 + 4) * (10 - 6) = ", -, -)
    mov eax, str_8
    call rt_print_str
    ; 39 (param, 3, -, -)
    ; 40 (param, 4, -, -)
    ; 41 (call, suma, 2, t6)
    push 4
    push 3
    call f_suma
    add esp, 8
    mov esi, eax
    ; 42 (param, 10, -, -)
    ; 43 (param, 6, -, -)
    ; 44 (call, resta, 2, t7)
    push 6
    push 10
    call f_resta
    add esp, 8
    mov ecx, eax
    ; 45 (param, t6, -, -)
    ; 46 (param, t7, -, -)
    ; 47 (call, mult, 2, t8)
    push ecx
    push esi
    call f_mult
    add esp, 8
    mov ecx, eax
    ; 48 (wpI, t8, -, -)
    mov eax, ecx
    call rt_print_int
    ; 49 (wend, show, -, -)
    call rt_print_nl
    ; 50 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 51 (wpS, "negativo: ", -, -)
    mov eax, str_9
    call rt_print_str
    ; 52 (param, 3, -, -)
    ; 53 (param, 10, -, -)
    ; 54 (call, resta, 2, t9)
    push 10
    push 3
    call f_resta
    add esp, 8
    mov ecx, eax
    ; 55 (wpI, t9, -, -)
    mov eax, ecx
    call rt_print_int
    ; 56 (wend, show, -, -)
    call rt_print_nl
    ; 57 (fin, -, -, -)
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion suma ----------------
f_suma:
    push ebp
    mov ebp, esp
    sub esp, 12
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov ecx, [ebp+8]
    mov esi, [ebp+12]
    ; 1 (+, a, b, t1)
    mov eax, ecx
    add eax, esi
    mov edi, eax
    ; 2 (ret, t1, -, -)
    mov eax, edi
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion resta ----------------
f_resta:
    push ebp
    mov ebp, esp
    sub esp, 12
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov ecx, [ebp+8]
    mov esi, [ebp+12]
    ; 1 (-, a_resta, b_resta, t1)
    mov eax, ecx
    sub eax, esi
    mov edi, eax
    ; 2 (ret, t1, -, -)
    mov eax, edi
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion mult ----------------
f_mult:
    push ebp
    mov ebp, esp
    sub esp, 12
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov ecx, [ebp+8]
    mov esi, [ebp+12]
    ; 1 (*, a_mult, b_mult, t1)
    mov eax, ecx
    imul eax, esi
    mov edi, eax
    ; 2 (ret, t1, -, -)
    mov eax, edi
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion div ----------------
f_div:
    push ebp
    mov ebp, esp
    sub esp, 12
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov ecx, [ebp+8]
    mov esi, [ebp+12]
    ; 1 (/, a_div, b_div, t1)
    mov eax, ecx
    cdq
    mov ebx, esi
    idiv ebx
    mov edi, eax
    ; 2 (ret, t1, -, -)
    mov eax, edi
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion potencia ----------------
f_potencia:
    push ebp
    mov ebp, esp
    sub esp, 20
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov dword [ebp-16], 0
    mov edi, [ebp+8]
    mov esi, [ebp+12]
    ; 1 (=, 1, -, r)
    mov dword [ebp-16], 1
.L2:
    ; 2 (>, exp, 0, t1)
    mov eax, esi
    cmp eax, 0
    setg al
    movzx eax, al
    mov ecx, eax
    ; 3 (jpF, t1, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L11
    ; 4 (param, r, -, -)
    ; 5 (param, base, -, -)
    ; 6 (call, mult, 2, r)
    push edi
    push dword [ebp-16]
    call f_mult
    add esp, 8
    mov [ebp-16], eax
    ; 7 (param, exp, -, -)
    ; 8 (param, 1, -, -)
    ; 9 (call, resta, 2, exp)
    push 1
    push esi
    call f_resta
    add esp, 8
    mov esi, eax
    ; 10 (jmp, -, -, L1)
    jmp .L2
.L11:
    ; 11 (ret, r, -, -)
    mov eax, [ebp-16]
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
