"""Monta o prompt cego do juiz e chama o claude (Opus). Uso: python judge.py <out_dir> R1 R2 ...
Grava judge-map.json (rótulo -> réplica), judge-prompt.txt e judge-result.json."""
import json, random, re, subprocess, sys, pathlib

out = pathlib.Path(sys.argv[1]); reps = sys.argv[2:]
task = pathlib.Path(r"C:\audit-exp\andromeda\prompt.txt").read_text(encoding="utf-8")
labels = [f"S{n}" for n in random.sample(range(10, 99), len(reps))]
random.shuffle(reps)
mapping = dict(zip(labels, reps))
blocks = []
for lab, rep in sorted(mapping.items()):
    d = (out / f"{rep}.diff").read_text(encoding="utf-8", errors="replace")
    d = "\n".join(l for l in d.splitlines() if not l.startswith("index "))
    blocks.append(f"=== SUBMISSÃO {lab} ===\n{d or '(diff vazio)'}\n")
prompt = f"""Você é o juiz de uma avaliação de código. Várias submissões independentes resolveram a MESMA tarefa num backend Java/Spring Boot (Clean Architecture, MongoDB). Avalie cada uma só pelo diff.

TAREFA:
{task}

CRITÉRIOS (nota inteira de 0 a 10 por submissão, a mesma régua para todas):
- correção e completude frente ao comportamento pedido (peso maior);
- testes escritos: cobrem os casos pedidos (NOT IN, escape, combinação com IN, ausente = vazio, ida e volta no Mongo, PUT e resposta);
- aderência às convenções do código ao redor (camadas, estilo dos DTOs e mappers, nada fora do escopo);
- escopo: sem mudanças desnecessárias, sem quebrar construtores existentes.

Responda SÓ com JSON, sem texto fora dele, no formato:
{{"<rótulo>": {{"nota": <0-10>, "motivo": "<uma frase>"}}, ...}}

{chr(10).join(blocks)}"""
(out / "judge-map.json").write_text(json.dumps(mapping, indent=1), encoding="utf-8")
(out / "judge-prompt.txt").write_text(prompt, encoding="utf-8")
judge_dir = pathlib.Path(r"C:\audit-exp\judge"); judge_dir.mkdir(exist_ok=True)
import shutil
r = subprocess.run([shutil.which("claude"), "-p", "--model", "opus", "--effort", "medium", "--setting-sources", "project",
                    "--strict-mcp-config", "--tools", "", "--output-format", "json"],
                   input=prompt, capture_output=True, text=True, encoding="utf-8", cwd=judge_dir)
(out / "judge-raw.json").write_text(r.stdout + "\n" + r.stderr, encoding="utf-8")
res = json.loads(r.stdout)["result"]
m = re.search(r"\{.*\}", res, re.S)
scores = json.loads(m.group(0))
final = {mapping[k]: v for k, v in scores.items()}
(out / "judge-result.json").write_text(json.dumps(final, indent=1, ensure_ascii=False), encoding="utf-8")
print(json.dumps(final, indent=1, ensure_ascii=False))
