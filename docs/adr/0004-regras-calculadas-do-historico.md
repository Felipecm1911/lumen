# 4. Sequência, escudos e revisão: regras puras sobre o histórico

Data: 2026-11-27. Situação: aceita.

## Contexto

Sequência de dias, escudos que salvam um dia perdido e a agenda de revisão espaçada são regras que mudam com
o tempo e são fáceis de errar nos cantos (hoje ainda não acabou, dois dias perdidos, acertar antes da hora).

## Decisão

- As regras ficam em classes Java puras (`GamificationRules`, `SpacedReview`), sem Spring nem banco; o
  `ArchitectureTest` garante isso. Os testes delas foram escritos antes do código.
- A sequência e os escudos são **calculados** dos dias com quiz enviado; não há contador guardado. Não existe
  estado para dessincronizar nem para fraudar.
- A revisão espaçada usa intervalos fixos de 1, 3 e 7 dias (errar recomeça). Mais simples de explicar a um
  aluno de 12 anos que o SM-2, e suficiente para um quiz de poucas questões por aula.
- A data "de hoje" vem de um `Clock` com o fuso da escola. Os testes fixam a data (`app.today`); o perfil `prod`
  recusa subir com ela.

## Consequências

- Testes de mutação (PIT) nessas classes: 73 de 73 mutações mortas (100%). Se alguém mudar um `>=` para `>`
  numa regra, algum teste falha.
- Custo: calcular a sequência lê até 400 dias de datas por aluno. Barato no volume de uma escola.
