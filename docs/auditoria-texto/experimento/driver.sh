#!/usr/bin/env bash
# Chama run.sh uma réplica por vez.
# Trava ocupada (rc 4): tenta de novo a cada 30 s. Depois de soltar a trava, espera 3 min antes da próxima.
for R in "$@"; do
  while true; do
    bash /c/audit-exp/andromeda/run.sh $R; rc=$?
    [ $rc -eq 4 ] && { sleep 30; continue; }
    [ $rc -eq 3 ] && exit 3
    break
  done
  [ -s /c/audit-exp/out-andromeda/$R.probe.txt ] && sleep 180
done
