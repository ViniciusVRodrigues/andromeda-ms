#!/usr/bin/env bash
# Rodada do juiz com a trava compartilhada. Uso: judge.sh R1 R2 ... (tenta a cada 30 s)
LOCK=/c/.claude/locks/audit-txt.lock; OUT=/c/audit-exp/out-andromeda
until mkdir $LOCK 2>/dev/null; do
  age=$(( $(date +%s) - $(stat -c %Y $LOCK 2>/dev/null || date +%s) ))
  [ $age -gt 5400 ] && rm -rf $LOCK && continue
  sleep 30
done
echo "andromeda $(date '+%F %T') juiz" > $LOCK/dono.txt
echo "$(date '+%F %T') juiz trava pega" >> $OUT/progress.log
python /c/audit-exp/andromeda/judge.py $OUT "$@" > $OUT/judge.log 2>&1; rc=$?
rm -rf $LOCK
echo "$(date '+%F %T') juiz rc=$rc" >> $OUT/progress.log
