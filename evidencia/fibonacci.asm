; ======================================================================
; Codigo objeto generado por el compilador NetLang (x86 de 32 bits, NASM)
; Ensamblar: nasm -f elf32 salida.asm -o salida.o
;            ld -m elf_i386 salida.o -o salida
; ======================================================================

section .data               ; segmento de datos: variables globales y registros de VLAN
v_k: dd 0                  ; int k   (.data+0)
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
str_3: db "fib(", 0
str_4: db ") = ", 0
str_5: db "  iterativa: ", 0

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
    ; 2 (=, 0, -, k)
    mov dword [v_k], 0
.L3:
    ; 3 (<=, k, 10, t1)
    mov eax, [v_k]
    cmp eax, 10
    setle al
    movzx eax, al
    mov ecx, eax
    ; 4 (jpF, t1, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L19
    ; 5 (wbeg, show, -, -)
    mov eax, str_2
    call rt_print_str
    ; 6 (wpS, "fib(", -, -)
    mov eax, str_3
    call rt_print_str
    ; 7 (wpI, k, -, -)
    mov eax, [v_k]
    call rt_print_int
    ; 8 (wpS, ") = ", -, -)
    mov eax, str_4
    call rt_print_str
    ; 9 (param, k, -, -)
    ; 10 (call, fib, 1, t2)
    push dword [v_k]
    call f_fib
    add esp, 4
    mov ecx, eax
    ; 11 (wpI, t2, -, -)
    mov eax, ecx
    call rt_print_int
    ; 12 (wpS, "  iterativa: ", -, -)
    mov eax, str_5
    call rt_print_str
    ; 13 (param, k, -, -)
    ; 14 (call, fibIter, 1, t3)
    push dword [v_k]
    call f_fibIter
    add esp, 4
    mov ecx, eax
    ; 15 (wpI, t3, -, -)
    mov eax, ecx
    call rt_print_int
    ; 16 (wend, show, -, -)
    call rt_print_nl
    ; 17 (+, k, 1, k)
    mov eax, [v_k]
    add eax, 1
    mov [v_k], eax
    ; 18 (jmp, -, -, L1)
    jmp .L3
.L19:
    ; 19 (fin, -, -, -)
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion fib ----------------
f_fib:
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
    ; 3 (ret, n, -, -)
    mov eax, esi
    jmp .epilogo
.L4:
    ; 4 (-, n, 1, t2)
    mov eax, esi
    sub eax, 1
    mov ecx, eax
    ; 5 (param, t2, -, -)
    ; 6 (call, fib, 1, t3)
    push ecx
    call f_fib
    add esp, 4
    mov edi, eax
    ; 7 (-, n, 2, t4)
    mov eax, esi
    sub eax, 2
    mov ecx, eax
    ; 8 (param, t4, -, -)
    ; 9 (call, fib, 1, t5)
    push ecx
    call f_fib
    add esp, 4
    mov ecx, eax
    ; 10 (+, t3, t5, t6)
    mov eax, edi
    add eax, ecx
    mov esi, eax
    ; 11 (ret, t6, -, -)
    mov eax, esi
    jmp .epilogo
.epilogo:
    mov ebx, [ebp-4]
    mov esi, [ebp-8]
    mov edi, [ebp-12]
    mov esp, ebp
    pop ebp
    ret

; ---------------- funcion fibIter ----------------
f_fibIter:
    push ebp
    mov ebp, esp
    sub esp, 36
    mov [ebp-4], ebx
    mov [ebp-8], esi
    mov [ebp-12], edi
    mov dword [ebp-16], 0
    mov dword [ebp-20], 0
    xor esi, esi
    mov dword [ebp-28], 0
    mov edi, [ebp+8]
    ; 1 (=, 0, -, a)
    mov dword [ebp-16], 0
    ; 2 (=, 1, -, b)
    mov dword [ebp-20], 1
    ; 3 (=, 0, -, i)
    mov esi, 0
.L4:
    ; 4 (<, i, n_fibIter, t1)
    mov eax, esi
    cmp eax, edi
    setl al
    movzx eax, al
    mov ecx, eax
    ; 5 (jpF, t1, -, L2)
    mov eax, ecx
    test eax, eax
    jz .L11
    ; 6 (+, a, b, t2)
    mov eax, [ebp-16]
    add eax, [ebp-20]
    mov ecx, eax
    ; 7 (=, b, -, a)
    mov eax, [ebp-20]
    mov [ebp-16], eax
    ; 8 (=, t2, -, b)
    mov [ebp-20], ecx
    ; 9 (+, i, 1, i)
    mov eax, esi
    add eax, 1
    mov esi, eax
    ; 10 (jmp, -, -, L1)
    jmp .L4
.L11:
    ; 11 (ret, a, -, -)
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
