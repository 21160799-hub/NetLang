#!/usr/bin/env bash
# Ejecucion final en ensamblador x86 (Linux o WSL). Uso: bash demo_wsl.sh [archivo.nl]
cd "$(dirname "$0")" || exit 1
F=${1:-tests/execution/fibonacci.nl}
mkdir -p /tmp/netlang_demo
java -cp out netlang.Main "$F" --target x86 --regs -o /tmp/netlang_demo/prog.asm || exit 1
nasm -f elf32 /tmp/netlang_demo/prog.asm -o /tmp/netlang_demo/prog.o && ld -m elf_i386 /tmp/netlang_demo/prog.o -o /tmp/netlang_demo/prog || exit 1
echo "===== EJECUCION DEL PROGRAMA x86 ====="
/tmp/netlang_demo/prog
