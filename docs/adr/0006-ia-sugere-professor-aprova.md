# 6. IA sugere questões; o professor aprova

Data: 2026-11-27. Situação: aceita.

## Contexto

Escrever boas questões de múltipla escolha toma tempo, e o professor já escreveu o texto da aula. Um modelo de
linguagem consegue propor rascunhos, mas pode errar o gabarito ou inventar algo fora do texto.

## Decisão

- `POST /api/lessons/{id}/questions/suggestions` chama o Claude (`claude-opus-5-5`) pelo SDK oficial para Java,
  com saída estruturada (a resposta já vem como objeto Java, sem parsear texto).
- Nada é salvo: o professor revisa cada rascunho no formulário normal e decide. As regras do cadastro (uma
  correta, 2 a 6 alternativas, tamanhos) são reaplicadas no servidor sobre a resposta da IA; o que não passa é descartado.
- O texto da aula vai entre tags e o prompt o trata como material, não como instrução.
- Limite de 20 pedidos por hora por professor. Desligado quando não há `ANTHROPIC_API_KEY` (o botão some).
- Se o classificador de segurança recusar, o servidor tenta o modelo indicado (fallback "default").

## Consequências

- Os testes simulam o gerador: cobrem acesso, validação e erros sem custo de API nem resposta variável.
- Custo: depende de uma chave paga; a plataforma funciona inteira sem ela.
