## O que muda

<!-- Uma ou duas frases: o que o usuário (aluno, professor, admin) passa a ver ou fazer. -->

## Como testei

- [ ] `./mvnw verify` (backend)
- [ ] `npm run format:check && npm run lint && npm run typecheck && npm test` (frontend)
- [ ] `npm run e2e` contra o `docker compose` (quando muda tela ou fluxo)

## Cuidados

- [ ] Migração nova numerada depois da última (de `db/migration` **e** `db/demo`), sem editar migração já aplicada
- [ ] XP só pelo `GamificationService.award` (o teste de arquitetura confere)
