# 2. Sessão em cookie com CSRF, não JWT

Data: 2026-11-27. Situação: aceita.

## Contexto

O frontend é servido pelo mesmo nginx que a API (mesma origem). Precisamos derrubar sessões na hora quando um
admin muda o perfil ou desativa uma conta.

## Decisão

Spring Session JDBC com cookie `HttpOnly`, `SameSite=Lax` (e `Secure` no perfil `prod`), CSRF no padrão SPA do
Spring Security (cookie `XSRF-TOKEN` lido pelo frontend e devolvido no header `X-XSRF-TOKEN`).

## Consequências

- O token nunca fica acessível ao JavaScript: um XSS não leva a sessão embora.
- Mudar perfil ou desativar encerra as sessões da pessoa no mesmo instante (`UserService.update`), o que um JWT
  só faria com lista de revogação.
- Custo: cada pedido lê e atualiza a sessão no Postgres. Foi isso que pediu um pool de 20 conexões com 200
  alunos simultâneos (`docs/carga.md`).
