# 1. XP como livro-razão com chave única

Data: 2026-11-27. Situação: aceita.

## Contexto

XP é o que o aluno mais quer, então é o que alguém mais vai tentar fraudar: reenviar o mesmo quiz, mandar dois
envios ao mesmo tempo, refazer a aula até decorar. Um campo `user.xp += n` perde para qualquer corrida entre
dois pedidos e não guarda por que o ponto foi dado.

## Decisão

Todo XP é uma linha em `xp_event (aluno, origem, referência, valor)` com `UNIQUE (aluno, origem, referência)`,
inserida com `ON CONFLICT DO NOTHING`. A referência diz o que foi premiado: a questão (1º acerto), a aula
(gabarito), a conquista, a semana (desafio), o dia (revisão). O total é `sum(valor)`.

Só `GamificationService.award` escreve no livro-razão; o `ArchitectureTest` quebra o build se outro pacote
chamar o método.

## Consequências

- Envios simultâneos não pagam duas vezes: o banco garante, não o código (teste `tentativasSimultaneasNaoDuplicamXp`).
- Ranking semanal, XP por dia e auditoria saem de consultas sobre a mesma tabela.
- Custo: o total é uma soma. Com milhares de alunos o ranking precisará de cache (ver `docs/carga.md`).
