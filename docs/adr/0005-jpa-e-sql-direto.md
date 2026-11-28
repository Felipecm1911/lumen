# 5. JPA para escrever entidades, SQL direto para ler painéis

Data: 2026-11-27. Situação: aceita.

## Contexto

O projeto usa os dois: entidades JPA (disciplina, aula, questão, tentativa) e `JdbcTemplate` (XP, ranking,
painéis, turmas). Sem um critério, cada novo código escolheria ao acaso.

## Decisão

- **JPA** quando há um agregado com regras ao ser alterado: a questão e suas alternativas (exatamente uma
  correta, ids preservados ao corrigir texto), a tentativa (envio único com trava).
- **SQL direto** quando o resultado é uma leitura agregada (ranking com janelas, painéis com `count filter`,
  progresso por aula) ou uma escrita atômica que o banco garante melhor que o ORM (`INSERT ... ON CONFLICT`
  do livro-razão, limite de tentativas com advisory lock).

## Consequências

- Painéis em uma consulta cada, sem N+1. O histórico do aluno, que fazia até 100 consultas, virou uma.
- Custo: SQL nos serviços precisa de teste de integração com Postgres real (Testcontainers), e tem.
