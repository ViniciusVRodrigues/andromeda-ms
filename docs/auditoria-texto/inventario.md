# Inventário do texto para agentes: andromeda-ms (AUDIT-TXT, 2026-12-06)

O repositório do ms quase não tem texto para agentes. O que orienta quem mexe no ms está no workspace (`andromeda-workspace`: `CLAUDE.md`, `.claude/instructions/andromeda-ms-*.md`, `.claude/agents`, `.claude/skills`), inventariado em `andromeda-workspace/docs/auditoria-texto/inventario.md`.

| Arquivo | Bytes | Classe | Destino |
|---|---|---|---|
| `HELP.md` | 2987 | R (texto padrão do Spring Initializr) | Apagado |
| `README.md` | 14 | J | Fica |
| `.claude/settings.json` | 42 | J | Fica: escolhe o agente `andromeda-java-architect` |
| `src/test/resources/fixtures/azure-repos/README.md` | 1075 | J | Fica: diz de onde vieram as fixtures |

## Regras do texto que viraram teste (`src/test/java/andromeda/sei/ms/architecture/`)

| Regra | Teste | Exceções de hoje |
|---|---|---|
| `domain` sem Spring, sem Lombok e sem import de application, infrastructure ou presentation | `CodingConventionsArchitectureTest` | `AiUsageAllocationRepository` usa `Page`/`Pageable` |
| application e infrastructure não importam presentation | idem | nenhuma |
| `@Autowired` só em construtor | idem | nenhuma |
| Soft delete; hard delete só em `*Wiper` e `*Purger` | idem | 10 arquivos (alocação, lote de upload, log de sync), cada um com o motivo |
| Exceção de domain estende `DomainException`; código literal em `UPPER_SNAKE` | idem | `VcsBranchNotFoundException` |
| `@Document` com coleção snake_case e os campos padrão (`@Version` incluso) | `DocumentConventionsArchitectureTest` | Organization, Permission, EmailVerification e PasswordReset; `IntegrationSyncLog` não tinha exceção documentada |
| Código `PROJECT_SCOPABLE` nunca em `hasAuthority` | `ProjectScopableAuthorityArchitectureTest` | `WorkItemController#detail` |

Os testes leem o código-fonte, para imports e chamadas, e usam reflexão do Spring, para anotações e campos, no mesmo padrão dos dois testes de arquitetura que já existiam. O ArchUnit não entrou: o toolchain é Java 26, e uma dependência nova só para isso não se pagava.

Ficaram fora de teste:
- `application → infrastructure`: 80 imports em 54 arquivos. A regra escrita não vale no código de hoje.
- "Toda consulta filtra por `organizationId`": não dá para conferir com regex.
