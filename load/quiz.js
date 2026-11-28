// Teste de carga: alunos simultâneos fazendo o fluxo real (entrar, painel, quiz, envio, ranking).
// Roda dentro da rede do docker compose, sem instalar o k6:
//   docker run --rm -i --network lumen_default -e BASE=http://frontend grafana/k6:1.4.2 run - < load/quiz.js
import http from 'k6/http'
import crypto from 'k6/crypto'
import { check, sleep } from 'k6'

const BASE = __ENV.BASE || 'http://localhost:5183'
const STUDENTS = Number(__ENV.ALUNOS || 50) // -e ALUNOS=200 para mais carga

export const options = {
  noCookiesReset: true, // cada aluno virtual mantém a sessão entre as voltas
  scenarios: {
    alunos: {
      executor: 'ramping-vus',
      stages: [
        { duration: '20s', target: STUDENTS },
        { duration: '60s', target: STUDENTS },
        { duration: '10s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'], // menos de 1% de erros
    'http_req_duration{name:submit}': ['p(95)<800'], // envio do quiz (correção + XP + conquistas)
    'http_req_duration{name:dashboard}': ['p(95)<500'],
    'http_req_duration{name:ranking}': ['p(95)<500'],
  },
}

// os ids dos dados demo são md5 da chave, como no V2__demo.sql
function demoId(key) {
  const h = crypto.md5(key, 'hex')
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`
}
const LESSONS = ['l-fracoes', 'l-porcent', 'l-celula', 'l-organelas', 'l-descobrimento'].map(demoId)

function csrf() {
  http.get(`${BASE}/api/auth/csrf`, { tags: { name: 'csrf' } })
  const jar = http.cookieJar().cookiesForURL(`${BASE}/`)
  return { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': jar['XSRF-TOKEN'][0] }
}

const run = Date.now()

export default function () {
  // 1ª iteração de cada usuário virtual: cria a própria conta (cada um tem a sua sessão)
  if (__ITER === 0) {
    const r = http.post(
      `${BASE}/api/auth/signup`,
      JSON.stringify({ name: `Carga ${__VU}`, email: `carga-${run}-${__VU}@teste.com`, password: 'senha-forte-123' }),
      { headers: csrf(), tags: { name: 'signup' } },
    )
    check(r, { 'cadastro 201': (x) => x.status === 201 })
  }
  const headers = csrf()

  check(http.get(`${BASE}/api/dashboard/student`, { tags: { name: 'dashboard' } }), { 'painel 200': (x) => x.status === 200 })

  const lesson = LESSONS[Math.floor(Math.random() * LESSONS.length)]
  const start = http.post(`${BASE}/api/lessons/${lesson}/attempts`, null, { headers, tags: { name: 'start' } })
  if (!check(start, { 'quiz aberto 201': (x) => x.status === 201 })) return
  const attempt = start.json()
  const answers = {}
  for (const q of attempt.questions) answers[q.id] = q.options[Math.floor(Math.random() * q.options.length)].id
  sleep(1 + Math.random() * 2) // o aluno pensa

  const submit = http.post(`${BASE}/api/attempts/${attempt.attemptId}/submit`, JSON.stringify({ answers }), {
    headers,
    tags: { name: 'submit' },
  })
  check(submit, { 'envio 200': (x) => x.status === 200 })

  check(http.get(`${BASE}/api/ranking?period=week`, { tags: { name: 'ranking' } }), { 'ranking 200': (x) => x.status === 200 })
  sleep(1)
}
