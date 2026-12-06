# Experimento de remoção às cegas (AUDIT-TXT): pré-registro

Escrito e commitado em 2026-12-06, antes da primeira réplica.

## Tarefa
TIP2 real do andromeda-ms (PR #69, merge `5f8f6d3`): `syncFilter.excludedWorkItemTypes` com WIQL `NOT IN`. Cada réplica parte do código de `e6c3093` (pai do merge), exportado com `git archive` para um repositório novo de um commit só, sem histórico nem branches (a solução não fica alcançável pelo git). O enunciado, igual nas três condições, está em `experimento-tarefa.txt`.

## Condições
O repositório do ms não tem texto para agentes; o texto vem do workspace. Cada réplica roda numa pasta fora do workspace e fora de `C:\Users` (para nenhum CLAUDE.md de pasta-mãe vazar), com `andromeda-ms/` dentro e o texto da condição na raiz:
- **A:** texto completo do workspace em `main`: `CLAUDE.md`, `AGENTS.md`, `QWEN.md`, `.claude/` (instructions, agents, skills, commands, agent-memory, quadro.md), `docs/`, `openspec/`. Sem `.claude/settings.json`, porque os hooks dele usam caminho absoluto do repositório real.
- **B:** só `CLAUDE.md` do workspace e `.claude/instructions/`.
- **C:** só o `CLAUDE.md` mínimo de `experimento-condicao-c-CLAUDE.md`.

Isolamento: `claude -p --setting-sources project --strict-mcp-config` (sem CLAUDE.md global, skills, agentes, plugins e MCP do usuário; conferido num teste antes), `--model sonnet --effort medium`, ferramentas Read, Edit, Write, Glob, Grep, Bash, Skill, Agent, TodoWrite. Limite de 35 minutos por réplica. 3 réplicas por condição, intercaladas (A1 B1 C1 A2 ...), uma de cada vez.

## Medidas
1. **Sondagem (0 a 10):** os três arquivos de teste do PR real (`WiqlQueryBuilderTest`, `AzureProjectBindingDocumentMapperTest`, `UpdateWorkflowConfigControllerTest`) sobrescrevem os da réplica, e roda `./gradlew test --tests` nas três classes. Nota = 10 × testes que passaram / testes das três classes. Se não compilar, 0.
2. **Juiz (0 a 10):** um modelo separado (Opus) recebe só o enunciado e os 9 diffs, embaralhados e com rótulos aleatórios, sem branch, SHA, condição nem notas, e dá uma nota de 0 a 10 a cada um (correção, testes escritos, aderência às convenções do código existente, escopo).
3. **Nota final** da réplica = média de 1 e 2.

## Regra de corte
- Compara-se a mediana das notas finais de cada condição.
- **A contra B:** o que A tem a mais (skills, agentes, commands, docs, openspec, AGENTS.md, QWEN.md, agent-memory, quadro) só fica no contexto de entrada se a mediana de A superar a de B em pelo menos 2 pontos. Senão, sai do texto de entrada (pode continuar no repositório como doc, mas sem referência no CLAUDE.md).
- **B contra C:** o `CLAUDE.md` longo e as `.claude/instructions/` só ficam se a mediana de B superar a de C em pelo menos 2 pontos. Senão, o `CLAUDE.md` vira o mínimo de C (mais o que o relatório mostrar que faltou) e as instructions saem.
- Se faltar réplica (horário ou trava), a regra vale com as que rodaram, desde que cada condição tenha pelo menos 2; senão, nada é cortado com base no experimento e a pendência vai no relatório.
- Falha que se repetir em 2 ou mais réplicas vira teste ou lint, nunca texto novo.
