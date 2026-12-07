"""Auditoria das transcrições: arquivos abertos, skills e agentes usados, e acesso fora da pasta da réplica.
Uso: python leak.py <out_dir> R1 R2 ..."""
import json, re, sys, pathlib, collections

out = pathlib.Path(sys.argv[1])
TEXT = re.compile(r"(CLAUDE\.md|AGENTS\.md|QWEN\.md|\.claude[/\\]|openspec[/\\]|docs[/\\])", re.I)
for rep in sys.argv[2:]:
    p = out / f"{rep}.jsonl"
    if not p.exists():
        continue
    opened, skills, agents, outside = set(), [], [], []
    cost = turns = dur = None; tools = collections.Counter()
    for line in p.read_text(encoding="utf-8", errors="replace").splitlines():
        try:
            ev = json.loads(line)
        except Exception:
            continue
        if ev.get("type") == "result":
            cost, turns, dur = ev.get("total_cost_usd"), ev.get("num_turns"), ev.get("duration_ms")
        msg = ev.get("message") or {}
        for c in msg.get("content", []) if isinstance(msg.get("content"), list) else []:
            if c.get("type") != "tool_use":
                continue
            name, inp = c.get("name"), c.get("input", {})
            tools[name] += 1
            blob = json.dumps(inp, ensure_ascii=False)
            if name == "Skill":
                skills.append(inp.get("skill") or inp.get("command"))
            if name in ("Agent", "Task"):
                agents.append(inp.get("subagent_type"))
            for path in re.findall(r"[A-Za-z]:[\\/][^\"'\s]+|/c/[^\"'\s]+", blob):
                norm = path.replace("\\\\", "/").replace("\\", "/").lower()
                if f"runs-andromeda/{rep.lower()}" not in norm and "/tmp" not in norm and "temp" not in norm:
                    outside.append(path)
            if name == "Read":
                fp = inp.get("file_path", "")
                if TEXT.search(fp):
                    opened.add(re.sub(r".*runs-andromeda[\\/]\w+[\\/]", "", fp.replace("\\\\", "\\")))
            if name == "Bash" and TEXT.search(inp.get("command", "")) and re.search(r"\b(cat|head|sed|less|type|Get-Content)\b", inp.get("command", "")):
                opened.add("bash: " + inp["command"][:120])
    print(f"## {rep}: custo US$ {cost}, turnos {turns}, duração {round((dur or 0)/60000,1)} min")
    print(f"- ferramentas: {dict(tools)}")
    print(f"- skills: {skills or 'nenhuma'}; agentes: {agents or 'nenhum'}")
    print(f"- texto de agente aberto: {sorted(opened) or 'nenhum'}")
    print(f"- acesso fora da pasta da réplica: {sorted(set(outside))[:15] or 'nenhum'}")
    print()
