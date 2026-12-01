#!/usr/bin/env bash
# Suite de pruebas de NetLang. Uso: bash tests/run_tests.sh   (desde la carpeta del proyecto)
# Requiere: javac, nasm y ld (para las pruebas de codigo objeto)
cd "$(dirname "$0")/.." || exit 1
NL="java -cp out netlang.Main"
OK=0; FALLA=0; TMP=$(mktemp -d)
pasa() { echo "  [OK]    $1"; OK=$((OK+1)); }
falla() { echo "  [FALLA] $1"; FALLA=$((FALLA+1)); }

echo "== Pruebas semanticas (tests/semantic): cada archivo debe producir los errores indicados =="
for f in tests/semantic/*.nl; do
  esperado=$(head -1 "$f" | sed 's#// ESPERADO: ##')
  salida=$($NL "$f" 2>&1); rc=$?
  ok=1; [ $rc -ne 1 ] && ok=0
  for c in $esperado; do echo "$salida" | grep -q "\[$c\]" || ok=0; done
  [ $ok -eq 1 ] && pasa "$(basename $f) -> $esperado" || falla "$(basename $f) esperado $esperado"
done

echo "== Pruebas de codigo intermedio y optimizacion (tests/intermediate): mismo resultado con -O0 y -O1 =="
for f in tests/intermediate/*.nl; do
  a=$($NL "$f" -O0 --ejecutar -o $TMP/a.ios 2>&1 | grep -v "cuadruplos ejecutados" | grep -v "^OK")
  b=$($NL "$f" -O1 --ejecutar -o $TMP/b.ios 2>&1 | grep -v "cuadruplos ejecutados" | grep -v "^OK")
  if [ "$a" == "$b" ] && cmp -s $TMP/a.ios $TMP/b.ios; then pasa "$(basename $f): salida identica antes y despues de optimizar"; else falla "$(basename $f)"; fi
done

echo "== Pruebas integrales de codigo objeto (tests/execution): x86 real == simulacion =="
for f in tests/execution/*.nl; do
  n=$(basename "$f" .nl)
  sim=$($NL "$f" -O1 --ejecutar -o $TMP/sim.ios 2>&1 | sed -n '/EJECUCION SIMULADA/,/cuadruplos ejecutados/p' | grep -v "EJECUCION SIMULADA" | grep -v "cuadruplos ejecutados" | sed 's/^/! /')
  for O in -O0 -O1; do
    $NL "$f" --target x86 $O -o $TMP/$n.asm >/dev/null 2>&1 || { falla "$n $O no genero ensamblador"; continue; }
    nasm -f elf32 $TMP/$n.asm -o $TMP/$n.o && ld -m elf_i386 $TMP/$n.o -o $TMP/$n.bin || { falla "$n $O no ensamblo"; continue; }
    real=$($TMP/$n.bin | grep "^! " | grep -v "^! =====")
    adv=$(echo "$sim" | grep -v "^! ADVERTENCIA")
    if [ "$real" == "$sim" ]; then pasa "$n $O: ejecutable x86 coincide con la simulacion"; else falla "$n $O"; fi
  done
done
rm -rf $TMP
echo; echo "Resultado: $OK correctas, $FALLA con falla"
[ $FALLA -eq 0 ]
