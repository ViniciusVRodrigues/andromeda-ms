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
| C3 | não rodou | | | | |

**Medianas: A 9 · B 9 · C 9,25.**
- **A contra B:** diferença de 0, abaixo dos 2 pontos da regra. O que A tem a mais sai do texto de entrada.
- **B contra C:** diferença de −0,25, abaixo dos 2 pontos. O `CLAUDE.md` longo e as `.claude/instructions/` saem.
- **C3** começaria às 23:15, com menos dos 75 minutos que o pré-registro exige antes das 00:30, e fica para depois das 07:00. Não muda o veredito: com C1 e C2 em 9 e 9,5, a mediana de C fica entre 9 e 9,5 qualquer que seja a nota de C3.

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

- **C3**, para depois das 07:00: `bash /c/audit-exp/andromeda/driver.sh C3`. Não muda o veredito.
- **Decisão da pessoa:** os espelhos para outras ferramentas. São eles: `.github/instructions`, `.github/agents`, `.github/skills`, `.codex/agents`, `.agents`, `.agent`, `.qwen`, `.opencode`, `AGENTS.md` e `QWEN.md`, ~215 KB, parte com instrução errada. Opções:
  - (a, recomendada) apagar e ficar só com `.claude`;
  - (b) gerá-los do `.claude` por script, com checagem no CI;
  - (c) manter como estão.
- **Para a coordenadora:**
  - `.claude/quadro.md` (51 KB, "atualizado em 2026-11-05");
  - `.claude/agent-memory/` versionado;
  - a change `alocacao-pendencias-qa`, com 9 de 9 tarefas feitas e ainda não arquivada;
  - 11 specs desatualizados (lista no inventário).
