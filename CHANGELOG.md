# Changelog

Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/); versões em [SemVer](https://semver.org/lang/pt-BR/).

## [1.1.0] - 2026-12-02

### Adicionado
- Ligas semanais (Bronze, Prata, Ouro, Diamante) com promoção e rebaixamento pelo XP da semana.
- Duelo entre colegas de turma no quiz da mesma aula.
- Modo treino: refazer o quiz sem valer XP, conquista, desafio nem sequência.
- Dica opcional por questão; usar a dica faz a questão valer metade do XP.
- Questão de completar a lacuna, com várias respostas aceitas.
- Imagens nas aulas, guardadas no banco.
- Recuperar senha por link com prazo.

## [1.0.0] - 2026-11-27

Primeira versão publicada.

### Para alunos
- Aulas em disciplinas e módulos; quiz de múltipla escolha ou verdadeiro ou falso com correção e explicação.
- XP por dificuldade no primeiro acerto, bônus de gabarito, níveis e 7 conquistas.
- Sequência de dias com escudos (1 a cada 7 dias, até 2).
- Revisão espaçada (1, 3 e 7 dias) com a "Revisão do dia" (+10 XP por dia).
- Desafio semanal que conta aulas e questões diferentes.
- Turmas por código, ranking da escola ou da turma com privacidade, tarefas com prazo.
- Painel com XP por dia, acerto por disciplina, aulas para revisar e questões que ainda erra; histórico paginado.

### Para professores
- Editor de aulas e banco de questões; rascunho até publicar; questões arquivadas sem perder o histórico.
- Sugestões de questões com IA (Claude) a partir do texto da aula, revisadas antes de salvar.
- Turmas, tarefas com quem fez e quem falta, painel da disciplina por turma e planilha CSV.

### Para administradores
- Perfis e acesso com busca; histórico de alterações (auditoria).

### Engenharia
- XP em livro-razão com chave única; correção e pontuação só no servidor.
- Sessão com cookie e CSRF; limites de tentativas guardados no banco; `X-Request-Id`; perfil `prod` com logs JSON.
- 46 testes de regras, 51 de integração (Postgres real), 5 regras de arquitetura, 24 de frontend, 30 no navegador
  com acessibilidade; 100% das mutações mortas nas regras; 93,8% de cobertura de linhas.
- CI no GitHub Actions (backend, mutação, frontend, E2E), CodeQL e Dependabot.
- Teste de carga com k6: 200 alunos simultâneos, 0% de erros, p95 do envio do quiz em 80 ms.
