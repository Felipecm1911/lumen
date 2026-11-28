import { Download } from 'lucide-react'
import { Link, useParams, useSearchParams } from 'react-router'
import { Empty, ErrorState, Loading } from '@/components/ui'
import { path, qs } from '@/lib/api'
import { plural } from '@/lib/format'
import { useClasses, useSubjectDashboard } from '@/lib/queries'

export function SubjectDashboardPage() {
  const { id } = useParams()
  // ?turma=<id>: só os alunos dessa turma, no painel e na planilha
  const [params, setParams] = useSearchParams()
  const classId = params.get('turma') ?? undefined
  const classes = useClasses()
  const dash = useSubjectDashboard(id, classId)
  if (dash.isPending) return <Loading />
  if (dash.isError) return <ErrorState error={dash.error} />
  const d = dash.data
  // GET com o cookie de sessão: o navegador baixa direto, sem passar pelo fetch
  const csvUrl = `/api${path`/dashboard/subjects/${id}/export.csv`}${qs({ classId })}`

  const stats = [
    { label: 'alunos ativos nos últimos 30 dias', value: d.activeStudents },
    { label: 'quizzes enviados', value: d.attempts },
    { label: 'de acerto médio', value: d.accuracy === null ? '—' : `${d.accuracy}%` },
  ]

  return (
    <div className="space-y-6">
      <Link to={`/disciplinas/${id}`} className="text-sm text-ink-soft hover:text-ink">
        ← {d.name}
      </Link>
      <h1 className="text-4xl font-bold">Painel da turma</h1>

      <div className="flex flex-wrap items-end gap-3">
        {!!classes.data?.length && (
          <div>
            <label htmlFor="dash-scope" className="label">
              Alunos
            </label>
            <select
              id="dash-scope"
              className="field w-auto py-2.5"
              value={classId ?? ''}
              onChange={(e) => setParams(e.target.value ? { turma: e.target.value } : {}, { replace: true })}
            >
              <option value="">Todos que fizeram quizzes</option>
              {classes.data.map((c) => (
                <option key={c.id} value={c.id}>
                  Turma {c.name}
                </option>
              ))}
            </select>
          </div>
        )}
        <a href={csvUrl} download className="btn-ghost">
          <Download className="size-4" aria-hidden /> Baixar planilha
        </a>
      </div>

      <dl className="grid gap-4 sm:grid-cols-3">
        {stats.map((s) => (
          <div key={s.label} className="panel flex flex-col-reverse">
            <dt className="text-ink-soft">{s.label}</dt>
            <dd className="font-display text-4xl font-extrabold">{s.value}</dd>
          </div>
        ))}
      </dl>

      <section className="panel" aria-labelledby="by-lesson">
        <h2 id="by-lesson" className="text-xl font-semibold">
          Acerto por aula
        </h2>
        {d.lessons.length === 0 ? (
          <p className="mt-2 text-ink-soft">Sem aulas.</p>
        ) : (
          <ul className="mt-4 space-y-4">
            {d.lessons.map((l) => (
              <li key={l.lessonId}>
                <div className="mb-1 flex justify-between gap-2">
                  <Link to={`/aulas/${l.lessonId}`} className="font-bold hover:text-lumen">
                    {l.title}
                  </Link>
                  <span className="tabular-nums">
                    {l.accuracy === null ? 'sem tentativas' : `${l.accuracy}%`}{' '}
                    <span className="text-sm text-ink-soft">({plural(l.attempts, 'tentativa', 'tentativas')})</span>
                  </span>
                </div>
                <div className="h-2.5 rounded-full bg-sunken" aria-hidden>
                  <div
                    className={`h-full rounded-full ${(l.accuracy ?? 100) < 70 ? 'bg-wrong' : 'bg-chart'}`}
                    style={{ width: `${l.accuracy ?? 0}%` }}
                  />
                </div>
              </li>
            ))}
          </ul>
        )}
        <p className="mt-4 text-sm text-ink-soft">Em vermelho: aulas abaixo de 70% de acerto.</p>
      </section>

      <section className="panel" aria-labelledby="hardest">
        <h2 id="hardest" className="text-xl font-semibold">
          Questões mais erradas
        </h2>
        {d.hardest.length === 0 ? (
          <Empty>Ainda não há respostas suficientes.</Empty>
        ) : (
          <ol className="mt-3 divide-y divide-line">
            {d.hardest.map((q) => (
              <li key={q.questionId} className="flex items-start gap-4 py-3">
                <span className="font-display text-2xl font-bold tabular-nums text-wrong">{q.errorRate}%</span>
                <span>
                  <span className="block">{q.statement}</span>
                  <span className="text-sm text-ink-soft">
                    {q.lessonTitle}, {plural(q.answers, 'resposta', 'respostas')}
                  </span>
                </span>
              </li>
            ))}
          </ol>
        )}
      </section>
    </div>
  )
}
