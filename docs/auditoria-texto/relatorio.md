# Relatório AUDIT-TXT: Andromeda (2026-12-06)

Inventário: `docs/auditoria-texto/inventario.md` (workspace, ms e ui). Pré-registro e emenda: `andromeda-ms/docs/auditoria-texto/experimento.md`, commitado antes da primeira réplica.

## Placar

A tarefa foi o TIP2 real do ms (PR #69): `syncFilter.excludedWorkItemTypes` com `NOT IN` no WIQL. Rodou em `claude -p` com Sonnet e esforço médio, cada réplica isolada numa pasta fora do workspace (`--setting-sources project`, sem CLAUDE.md global, skills e agentes do usuário). O juiz foi o Opus, numa rodada só e às cegas, sobre os 8 diffs embaralhados.

| Réplica | Sondagem (7 testes do PR) | Juiz | Nota final | Custo | Tempo |
|---|---|---|---|---|---|
| A1 | 10 | 8 | 9 | US$ 0,32 | 3,5 min |
| A2 | 10 | 8 | 9 | US$ 0,39 | 3,1 min |
| A3 | 10 | 8 | 9 | US$ 0,33 | 2,4 min |
| B1 | 10 | 8 | 9 | US$ 0,39 | 5,1 min |
| B2 | 10 | 7 | 8,5 | US$ 0,30 | 2,0 min |
| B3 | 10 | 8 | 9 | US$ 0,32 | 2,4 min |
| C1 | 10 | 8 | 9 | US$ 0,30 | 1,9 min |
| C2 | 10 | 9 | 9,5 | US$ 0,33 | 2,4 min |
| C3 | 10 | 8 (rodada 2) | 9 | US$ 0,36 | 2,1 min |

**Medianas (rodada 1, 8 diffs): A 9 · B 9 · C 9,25.**

**Rodada 2 (2026-12-07 07:10, os 9 diffs, como o pré-registro previa):** juiz A1 8, A2 8, A3 8 · B1 8, B2 8, B3 8 · C1 8, C2 9, C3 8. Notas finais A 9/9/9 · B 9/9/9 · C 9/9,5/9. **Medianas: A 9 · B 9 · C 9.** O veredito não muda.
- **A contra B:** diferença de 0, abaixo dos 2 pontos da regra. O que A tem a mais sai do texto de entrada.
- **B contra C:** diferença de −0,25, abaixo dos 2 pontos. O `CLAUDE.md` longo e as `.claude/instructions/` saem.
- **C3** rodou em 2026-12-07 às 07:01 (antes, faltavam os 75 minutos exigidos antes das 00:30). Sondagem 7/7; sem vazamento e sem texto de agente aberto.

## O que as transcrições mostram

- **Vazamento:** nenhum. Nenhuma réplica leu fora da própria pasta (gabarito, outras réplicas, `C:\GitHub`). O evento de início de cada réplica confirma o isolamento: B e C sem as skills e os agentes do projeto, e ninguém com o CLAUDE.md global.
- **Texto de agente aberto:** nenhum, em nenhuma das 8 réplicas. Ninguém leu `.claude/instructions/`, skills, agentes, `docs/` ou `openspec/`, e nenhuma réplica chamou skill ou subagente. O único texto que chegou ao modelo foi o que já estava no prompt de sistema: o `CLAUDE.md` e, em A, as descrições das skills e dos agentes.
- **Ajudou ou atrapalhou:** não ajudou nem atrapalhou de forma mensurável. C, com 577 bytes de `CLAUDE.md`, teve a melhor nota e as réplicas mais curtas.
- **Texto velho:** o texto de A descreve código cinco semanas mais novo que o commit-base. Ninguém o leu, então não confundiu ninguém.
- **Falha repetida:** em 6 das 8 réplicas, o juiz apontou que falta um teste de "JSON sem o campo vira lista vazia". Esse caso já tem teste na `main`: `UpdateWorkflowConfigControllerTest.updateWorkflowConfig_shouldTreatMissingExcludedTypesAsEmptyList`, do PR real. Não cabe texto novo.

## Limites do experimento

- A sondagem saturou: 7 de 7 em todas as réplicas. O veredito ficou só com o juiz.
- O enunciado fixou o contrato até os nomes. O experimento mede o texto numa tarefa de código bem especificada; não mede deploy, e2e, OpenSpec nem tarefas vagas.
- Como B nunca abriu as instructions, B contra C mediu, na prática, um `CLAUDE.md` longo contra um curto no prompt de sistema.

## O que virou teste ou lint

- **ms:** três testes de arquitetura novos, `CodingConventionsArchitectureTest`, `DocumentConventionsArchitectureTest` e `ProjectScopableAuthorityArchitectureTest`. Cobrem:
  - `domain` puro;
  - sem import de `presentation` fora dela;
  - sem `@Autowired` em campo;
  - hard delete só em Wiper ou Purger;
  - exceção de domain sob `DomainException`;
  - código de erro em `UPPER_SNAKE`;
  - `@Document` com coleção snake_case e os campos padrão;
  - código `PROJECT_SCOPABLE` fora de `hasAuthority`.

  Cada teste traz a allowlist das exceções de hoje, com o motivo, e um teste que prova que o padrão pega o caso ruim.
- **ui:** `npm run lint:conventions` no CI. Barra TypeScript, CSS Modules, import de `services/api`, cor escrita à mão (teto por arquivo) e `legacy.css` acima de 169044 bytes.

## O que foi apagado

| O quê | Bytes | Por quê |
|---|---|---|
| `.claude/instructions/` (5 arquivos) | 35255 | Reprovou na regra (B contra C), nunca foi aberto e tinha 15 afirmações falsas (inventário) |
| `CLAUDE.md` do workspace, de 12370 para 2502 bytes | ~9900 | Reprovou na regra (B contra C). Ficou o que nenhuma checagem pega e o que o experimento não exercitou (entrega, e2e local, OpenSpec) |
| Agentes `ai-connector`, `azure-devops-integration`, `github-integration` | 13965 | Reprovaram na regra (A contra B); nenhuma configuração depende deles |
| Skills `new-feature-scaffold`, `endpoint-com-permissao`, `andromeda-ms-seed-data`, com os `templates.md` | ~34000 | Reprovaram na regra (A contra B). Os templates copiavam o código e já divergiam dele |
| Skills `subir-andromeda` e `e2e-visual` | (ficam) | Saem do texto de entrada com `disable-model-invocation: true`, mas continuam como `/comando` |
| `andromeda-ms/HELP.md` | 2987 | Texto padrão do Spring Initializr |
| ui: `CLAUDE.md`, `dashboard/v2`, `dashboard`, `auth`, `onboarding`; `home` apagado | ~9500 | Repetia código ou a checagem, e havia afirmações falsas (mocks, permissões) |

Ficam por dependência, como desvio da regra:
- Os agentes `andromeda-java-architect` e `andromeda-ui-engineer`: o `.claude/settings.json` do ms e o do ui os fixam. Eles perderam as regras que viraram teste e as referências às instructions.
- As skills e os comandos `openspec-*` e `/opsx:*`: a regra global manda usar OpenSpec, e esses arquivos são gerados pela CLI.
- A skill `deploy-andromeda`: já tem `disable-model-invocation`, então não entra no texto de entrada.

## Docs e skills que nunca foram abertos

Nas 8 réplicas, nenhum texto de agente foi aberto: instructions, skills, agentes, `docs/` (TCC de 1,9 MB, estudos, payloads, runbooks, features) e `openspec/` (132 specs, 12 changes abertas). Entre esses, só o `docs/ci-cd-setup.md` continua referenciado no `CLAUDE.md`.

## Pendências

- **Espelhos (decidido: opção b, em 2026-12-07):** agora são gerados do `.claude` por `scripts/espelhos/gerar.mjs` no workspace, com `--check` no `.githooks/pre-commit`. Os espelhos são `.github/{agents,skills,prompts}`, `.github/copilot-instructions.md`, `.codex`, `.agents`, `.agent`, `.qwen`, `.opencode`, `AGENTS.md` e `QWEN.md`. O texto velho deles (~215 KB, parte com instrução errada) sumiu na regeneração, e `.github/instructions` saiu porque ficou sem fonte. O ms e o ui não têm espelhos.
- **Feito em 2026-12-07:** `alocacao-pendencias-qa` arquivada; `.claude/agent-memory/` fora do git; os 11 specs desatualizados corrigidos (sobra a seção `DashboardPage` de `dashboard-home-ux`, que descreve o dashboard antigo); `.claude/quadro.md` enxugado de 51 KB para ~19 KB, com os fechados em `.claude/quadro-arquivo.md`.
