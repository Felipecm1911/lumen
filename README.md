# Lumen

[![CI](https://github.com/Felipecm1911/lumen/actions/workflows/ci.yml/badge.svg)](https://github.com/Felipecm1911/lumen/actions/workflows/ci.yml)
[![CodeQL](https://github.com/Felipecm1911/lumen/actions/workflows/codeql.yml/badge.svg)](https://github.com/Felipecm1911/lumen/actions/workflows/codeql.yml)
![Cobertura](https://img.shields.io/badge/cobertura-94%25%20linhas-brightgreen)
![Mutação](https://img.shields.io/badge/muta%C3%A7%C3%A3o-100%25-brightgreen)
![Java 21](https://img.shields.io/badge/Java-21-informational)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4-informational)
![React 19](https://img.shields.io/badge/React-19-informational)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue)](LICENSE)

**Plataforma de estudos gamificada para escolas.** Professores publicam aulas curtas e quizzes; alunos ganham XP,
sobem de nível, mantêm a sequência de dias, revisam o que erraram e disputam o ranking da turma. Toda a
pontuação é calculada no servidor, num livro-razão que não paga o mesmo prêmio duas vezes.

<p align="center"><img src="docs/img/demo.gif" alt="Aluno novo faz o quiz de Organelas, acerta tudo, ganha 130 XP, sobe para o nível 2 e desbloqueia duas conquistas" width="880"></p>

## Telas

| Painel do aluno | Quiz no celular (tema escuro) |
|---|---|
| ![Painel do aluno: nível 3, barra de XP, sequência de 7 dias com escudo, desafio semanal, revisão do dia e gráfico de XP](docs/img/aluno-painel-desktop-claro.png) | ![Quiz no celular, uma questão por vez, alternativa B marcada](docs/img/aluno-quiz-celular-escuro.png) |
| **Turmas do professor: tarefas e quem falta** | **Painel da turma com filtro e planilha** |
| ![Turma 9º ano A com código LUMEN9, duas tarefas com barra de progresso e a lista de alunos](docs/img/professor-turmas-desktop-claro.png) | ![Painel da disciplina filtrado pela turma, com acerto por aula e questões mais erradas](docs/img/professor-painel-desktop-claro.png) |
| **Resultado do quiz** | **Login** |
| ![Resultado com XP ganho, conquistas desbloqueadas e correção questão a questão](docs/img/aluno-resultado-desktop-claro.png) | ![Tela de entrada com uma prévia do resultado de um quiz](docs/img/login-claro.png) |

## O que tem

**Aluno**
- Disciplinas → módulos → aulas; aula concluída com 70% de acerto.
- Quiz de múltipla escolha (ou verdadeiro ou falso), uma questão por vez, com correção na hora e explicação.
- XP por dificuldade (10, 20 ou 30) **só no primeiro acerto** de cada questão, +20 de gabarito, níveis, 7 conquistas.
- **Sequência de dias com escudos:** a cada 7 dias seguidos, um escudo (até 2) salva a sequência num dia perdido.
- **Revisão espaçada:** cada questão errada volta em 1, 3 e 7 dias; a "Revisão do dia" vale +10 XP uma vez por dia.
- **Desafio semanal** igual para todos, que conta aulas e questões *diferentes* (repetir o mesmo quiz não vale).
- **Turmas:** entra com o código de 6 letras; ranking da escola ou da turma, com privacidade (nome, anônimo ou oculto).
- **Tarefas:** vê o que o professor passou, o prazo e o que está atrasado.

**Professor**
- Escreve aulas (títulos, listas, negrito) e o banco de questões. Rascunho invisível até publicar.
- **Sugestões de questões com IA** a partir do texto da aula (Claude): revisa cada rascunho antes de salvar.
- **Turmas e tarefas:** passa uma aula com prazo e vê quem fez e quem falta.
- **Painel da disciplina** (todos ou só uma turma): alunos ativos, acerto por aula, questões mais erradas.
- **Planilha CSV** para o Excel (acentos certos, colunas separadas, protegida contra injeção de fórmulas).

**Administrador**
- Gestão de perfis e acesso, com busca; a mudança derruba as sessões abertas da pessoa.
- **Histórico de alterações:** quem mudou o perfil de quem, e quando.

## Arquitetura

```mermaid
flowchart LR
  B[Navegador<br/>React 19 + TanStack Query] -->|"/ e /assets"| N[nginx<br/>CSP, cabeçalhos]
  N -->|"/api, /swagger-ui"| A[Spring Boot 4<br/>sessão + CSRF]
  A --> P[(PostgreSQL 17<br/>Flyway)]
  A -. opcional .-> C[API do Claude<br/>sugestões de questões]
```

Pacotes por funcionalidade (`auth`, `content`, `quiz`, `gamification`, `review`, `classes`, `analytics`, `users`).
As regras de pontuação e revisão são Java puro, sem Spring, e um teste de arquitetura (ArchUnit) impede ciclos
entre pacotes e escrita de XP fora do livro-razão.

O envio de um quiz, que é onde a integridade importa:

```mermaid
sequenceDiagram
  participant N as Navegador
  participant Q as QuizService
  participant G as GamificationService
  participant DB as Postgres
  N->>Q: POST /attempts/{id}/submit {questão → alternativa}
  Q->>DB: SELECT ... FOR UPDATE (envio único)
  Q->>Q: confere dono, questões servidas, alternativa da questão
  loop cada acerto
    Q->>G: award(aluno, QUESTION, questão, xp)
    G->>DB: INSERT xp_event ... ON CONFLICT DO NOTHING
  end
  Q->>DB: agenda da revisão espaçada (1/3/7 dias)
  Q->>G: evaluate: conquistas e desafio (também no livro-razão)
  Q-->>N: correção, XP ganho, nível, conquistas
```

## Decisões técnicas

Cada uma tem o contexto e o custo escritos em [`docs/adr/`](docs/adr):

1. [XP como livro-razão com chave única](docs/adr/0001-xp-como-livro-razao.md): dois envios simultâneos não pagam duas vezes, e o banco garante isso.
2. [Sessão em cookie com CSRF, não JWT](docs/adr/0002-sessao-com-csrf.md): token fora do alcance do JavaScript e sessões derrubadas na hora.
3. [Correção só no servidor](docs/adr/0003-correcao-no-servidor.md): o gabarito não sai antes do envio, e envios manipulados viram 400/409.
4. [Regras puras sobre o histórico](docs/adr/0004-regras-calculadas-do-historico.md): sequência e escudos calculados, sem contador para dessincronizar.
5. [JPA para agregados, SQL para painéis](docs/adr/0005-jpa-e-sql-direto.md): o critério de quando usar cada um.
6. [IA sugere, professor aprova](docs/adr/0006-ia-sugere-professor-aprova.md): saída estruturada, validação no servidor e nada salvo sem revisão.

## Como testei

| Camada | O que | Resultado |
|---|---|---|
| Regras (JUnit 5) | XP, níveis, sequência, escudos, revisão espaçada, desafio, conquistas, CSV. Escritos antes do código | 46 testes |
| Mutação (PIT) | Altera o código das regras e confere se algum teste falha | **73 de 73 mutações mortas (100%)** |
| Integração (Testcontainers) | API real contra Postgres real: permissões, idempotência com envios paralelos, envios manipulados, limites de tentativa, privacidade do ranking | 51 testes |
| Arquitetura (ArchUnit) | Regras sem framework, sem ciclos entre pacotes, XP só pelo livro-razão | 5 regras |
| Cobertura (JaCoCo) | Unitários + integração | **93,8% das linhas, 84% dos ramos** |
| Frontend (Vitest) | Parser das aulas, validação, fluxo do quiz, recomeçar quando o quiz muda | 24 testes |
| Navegador (Playwright + axe) | Fluxos reais no desktop e no celular, quiz só pelo teclado, acessibilidade WCAG 2.1 AA nos temas claro e escuro | 30 testes |
| Carga (k6) | 200 alunos simultâneos fazendo o fluxo completo | **0% de erros, p95 do envio do quiz em 80 ms** ([detalhes](docs/carga.md)) |

O teste de carga achou um gargalo real: o pool padrão de 10 conexões fazia o p95 do envio chegar a 915 ms; com 20, caiu para 80 ms.

## Segurança

- Senhas com BCrypt; limite de tentativas de login por conta e IP, com trava que impede pedidos paralelos de furar a contagem.
- Limites guardados no banco (valem para várias instâncias): cadastros por IP, códigos de turma por aluno, pedidos à IA por professor.
- Cookie `HttpOnly` + CSRF; CSP, `nosniff` e `Referrer-Policy` no nginx; o nginx sobrescreve `X-Forwarded-For` (um IP forjado não dribla o limite de login).
- Identificador por requisição (`X-Request-Id`) em todo log; o valor vindo do cliente só é aceito se tiver formato seguro.
- Perfil `prod`: logs JSON (ECS), cookie `Secure` e recusa a subir com a data fixa usada nos testes.
- CodeQL e Dependabot no repositório.

## Como rodar

Requisitos: Docker. Para desenvolver: Java 21 e Node 24.

```bash
cp .env.example .env          # troque POSTGRES_PASSWORD
docker compose up -d --build
```

Abra http://localhost:5183. Contas de demonstração (senha `demo1234`), também com botões na tela de login:

| Conta | Perfil |
|---|---|
| aluno@lumen.test | Aluno com histórico, conquistas, sequência, revisão pendente e tarefas |
| professor@lumen.test | Professor das disciplinas e da turma "9º ano A" (código `LUMEN9`) |
| admin@lumen.test | Administrador |

- Documentação interativa da API: http://localhost:5183/swagger-ui/index.html (e [`docs/openapi.yaml`](docs/openapi.yaml)).
- Sugestões com IA: defina `ANTHROPIC_API_KEY` no `.env` e suba de novo.
- Sem dados de demonstração: `FLYWAY_LOCATIONS=classpath:db/migration` no `.env`.

### Desenvolvimento

```bash
docker compose up -d db
cd backend && set -a && . ../.env && set +a && ./mvnw spring-boot:run   # API em :8082
cd frontend && npm install && npm run dev                               # http://localhost:5182
```

### Testes

```bash
cd backend && ./mvnw verify                 # unitários + integração + cobertura (target/site/jacoco)
cd backend && ./mvnw -Pmutation test-compile org.pitest:pitest-maven:mutationCoverage
cd frontend && npm run format:check && npm run lint && npm run typecheck && npm test
cd frontend && npm run e2e                  # contra o docker compose
# carga: numa stack separada, para não encher o ranking da demo (passo a passo em docs/carga.md)
docker compose -p lumen-carga up -d --build
docker run --rm -i --network lumen-carga_default -e BASE=http://frontend -e ALUNOS=200 grafana/k6:1.4.2 run - < load/quiz.js
```

### Capturas e GIF

```bash
cd frontend && npm run screenshots          # docs/img/*.png, contra o compose
node scripts/demo-gif.mjs                   # docs/img/demo.webm; depois, para GIF:
docker run --rm -v "$PWD/../docs/img:/w" jrottenberg/ffmpeg:7.1-alpine -y -i /w/demo.webm \
  -vf "fps=12,scale=880:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=96[p];[b][p]paletteuse" /w/demo.gif
```

## Estrutura

```
backend/    API Spring Boot, pacotes por funcionalidade; regras puras em */domain
frontend/   SPA React (features/*), e2e/ com Playwright, scripts/ de capturas
load/       teste de carga (k6)
docs/       ADRs, OpenAPI, resultado da carga, imagens
```

## Licença

[MIT](LICENSE)
