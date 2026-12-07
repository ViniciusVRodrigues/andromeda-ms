# Andromeda (workspace)

Backend em `andromeda-ms/`: Spring Boot 4, Java 26 (toolchain do Gradle), MongoDB, Lombok.

- Testes: `cd andromeda-ms && ./gradlew test --tests '<Classe>'`. Testes de Mongo sobem container (Docker).
- Fatia vertical por feature: `domain` (Java puro) ← `application` (casos de uso, portas) ← `presentation` (controllers, DTOs); `infrastructure` implementa as portas.
- Toda consulta ao Mongo filtra por `organizationId`. Soft delete (`active = false`).
- Endpoint com dado de projeto usa `@perm` (o `ProjectScopedEndpointsArchitectureTest` cobra).
