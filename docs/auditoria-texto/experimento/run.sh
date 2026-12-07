#!/usr/bin/env bash
# Roda as réplicas em série. Uso: run.sh A1 B1 C1 ...
# Pula réplica que já tem resultado de sondagem (retomada depois das 07:00).
E=/c/audit-exp/andromeda
RUNS=/c/audit-exp/runs-andromeda       # pastas de trabalho das réplicas
OUT=/c/audit-exp/out-andromeda         # transcrições, diffs, sondagem
LOCK=/c/.claude/locks/audit-txt.lock
STATE=$OUT/progress.log
mkdir -p /c/.claude/locks $RUNS $OUT
log(){ echo "$(date '+%F %T') $*" | tee -a $STATE; }
# segundos até a próxima 00:30
secs_to_quiet(){ local now=$(date +%s); local t=$(date -d "today 00:30" +%s); [ $t -le $now ] && t=$(date -d "tomorrow 00:30" +%s); echo $((t-now)); }
in_quiet_hours(){ local hm=$((10#$(date +%H)*60 + 10#$(date +%M))); [ $hm -ge 30 ] && [ $hm -lt 420 ]; }
# precisa de 55 min de réplica + 20 min de folga para o juiz
can_start(){ ! in_quiet_hours && [ $(secs_to_quiet) -gt 4500 ]; }
acquire(){
  if ! can_start; then log "sem tempo antes das 00:30 para $1; parando"; exit 3; fi
  if mkdir $LOCK 2>/dev/null; then echo "andromeda $(date '+%F %T') $1" > $LOCK/dono.txt; log "$1 trava pega"; return 0; fi
  age=$(( $(date +%s) - $(stat -c %Y $LOCK 2>/dev/null || date +%s) ))
  if [ $age -gt 5400 ]; then log "trava abandonada ($age s), apagando"; rm -rf $LOCK
     if mkdir $LOCK 2>/dev/null; then echo "andromeda $(date '+%F %T') $1" > $LOCK/dono.txt; log "$1 trava pega"; return 0; fi; fi
  echo "$(cat $LOCK/dono.txt 2>/dev/null)" > $OUT/ultimo-dono.txt; exit 4
}
release(){ rm -rf $LOCK; }
freeram(){ powershell -NoProfile -c "[int]((Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory/1024)" | tr -d '\r'; }
for R in "$@"; do
  if [ -s $OUT/$R.probe.txt ]; then log "$R já rodou; pulando"; continue; fi
  C=${R:0:1}
  acquire $R
  while [ "$(freeram)" -lt 4000 ]; do log "RAM livre $(freeram) MB < 4000; esperando 2 min"; sleep 120; can_start || { release; log "sem tempo; parando"; exit 3; }; done
  log "$R inicio (RAM livre $(freeram) MB)"
  D=$RUNS/$R; rm -rf $D; mkdir -p $D/andromeda-ms
  cp -r $E/texts/$C/. $D/
  tar -xf $E/base.tar -C $D/andromeda-ms
  ( cd $D/andromeda-ms && git init -q && git add -A && git -c user.name=exp -c user.email=exp@local commit -q -F $E/basemsg.txt )
  lim=$(( $(secs_to_quiet) - 1500 )); [ $lim -gt 2100 ] && lim=2100
  ( cd $D && timeout $lim claude -p "$(cat $E/prompt.txt)" --model sonnet --effort medium \
      --setting-sources project --strict-mcp-config --permission-mode acceptEdits \
      --allowedTools Read Edit Write Glob Grep Bash Skill Agent TodoWrite \
      --output-format stream-json --verbose > $OUT/$R.jsonl 2> $OUT/$R.err ); rc=$?
  log "$R claude rc=$rc (limite ${lim}s)"
  ( cd $D/andromeda-ms && git add -A && git diff --cached -- . ':!build' ':!.gradle' > $OUT/$R.diff )
  # sondagem
  rm -rf $D/andromeda-ms/build/test-results
  cp -r $E/probe/src/. $D/andromeda-ms/src/
  ( cd $D/andromeda-ms && timeout 900 ./gradlew --no-daemon test --tests '*WiqlQueryBuilderTest' --tests '*AzureProjectBindingDocumentMapperTest' --tests '*UpdateWorkflowConfigControllerTest' > $OUT/$R.probe.log 2>&1 ); prc=$?
  python $E/probe.py "$D/andromeda-ms/build/test-results/test" > $OUT/$R.probe.txt
  log "$R sondagem rc=$prc $(cat $OUT/$R.probe.txt)"
  release
done
log "fim do lote: $*"
