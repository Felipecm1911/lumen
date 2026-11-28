# 3. Correção e pontuação só no servidor

Data: 2026-11-27. Situação: aceita.

## Contexto

Se o navegador soubesse o gabarito ou mandasse "acertei 3", qualquer aluno com o DevTools aberto chegaria ao topo.

## Decisão

- Abrir o quiz cria a tentativa no servidor e registra quais questões foram servidas. O gabarito não sai antes do envio.
- O cliente manda só `questão → alternativa escolhida`. O servidor confere: dono da tentativa, envio único
  (trava pessimista na linha), conjunto exato de questões servidas e alternativa pertencente à questão.
- O desafio semanal conta aulas e questões **diferentes**: repetir o mesmo quiz não cumpre a meta.

## Consequências

- Envios manipulados viram 400/409 (teste `rejeitaEnviosManipulados`).
- Se o professor muda as alternativas durante o quiz, o envio volta 409 e a tela oferece recomeçar.
- Tentativas abertas e nunca enviadas são apagadas depois de 1 dia, para não acumular nem travar a exclusão de aulas.
