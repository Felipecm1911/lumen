# Teste de carga

Script: [`load/quiz.js`](../load/quiz.js) (k6). Cada aluno virtual cria a própria conta e repete o fluxo real:
abre o painel, começa o quiz de uma aula, "pensa" de 1 a 3 segundos, envia as respostas (correção, XP no
livro-razão, conquistas, desafio e revisão espaçada) e abre o ranking.

```bash
# numa stack separada (projeto "lumen-carga"), para os alunos de teste não entrarem no ranking da demo
docker compose -p lumen-carga up -d --build    # use WEB_PORT/DB_PORT diferentes no .env se a demo estiver rodando
docker run --rm -i --network lumen-carga_default -e BASE=http://frontend -e ALUNOS=200 grafana/k6:1.4.2 run - < load/quiz.js
docker compose -p lumen-carga down -v          # apaga o banco de teste
```

Cada rodada cria uma conta por aluno virtual (`carga-...@teste.com`). Rodando contra a stack da demo, essas contas
ganham XP na semana e tomam o ranking.

## Resultado (2026-11-27)

Máquina de desenvolvimento (Windows 11, Docker Desktop), tudo no mesmo computador: nginx, Spring Boot e Postgres.
90 segundos por rodada: 20 s subindo, 60 s estável, 10 s descendo.

| Alunos ao mesmo tempo | Pool do banco | Pedidos/s | Erros | p95 painel | p95 ranking | p95 envio do quiz |
|---|---|---|---|---|---|---|
| 50  | 10 | 68  | 0% | 13 ms  | 9 ms   | 20 ms  |
| 200 | 10 | 205 | 0% | 879 ms | 891 ms | 915 ms |
| 200 | **20** | **272** | **0%** | **27 ms** | **50 ms** | **80 ms** |

**O que mudou:** com 200 alunos, o pool padrão de 10 conexões virou fila. Cada pedido usa o banco ao menos duas
vezes (a sessão do Spring Session e os dados). Com 20 conexões (`DB_POOL_SIZE`, padrão agora), o p95 do envio
caiu de 915 ms para 80 ms, sem nenhum erro.

**O que o teste também mostrou:** o limite de cadastros por IP funciona. Rodando a carga várias vezes seguidas,
o 501º cadastro na hora recebeu 429, como esperado (no compose local o limite é 500/h; em produção, 20/h).

**Próximo gargalo provável:** o ranking soma todo o histórico de XP a cada visita (anotado como `shortcut:` em
`RankingService`). Com milhares de alunos, cortar o top 20 no SQL ou guardar o resultado por um minuto.
