import { CalendarCheck, Flame, RotateCcw, Shield, Target, Trophy } from 'lucide-react'
import { Link } from 'react-router'
import { AchievementIcon, Empty, ErrorState, Loading, MarkerBar, SubjectDot } from '@/components/ui'
import { formatDay, levelProgress, plural } from '@/lib/format'
import { useMe, useMyAssignments, useProgress, useStudentDashboard } from '@/lib/queries'
import { lazy, Suspense, useState } from 'react'
import { DuelsPanel } from '@/features/duel/Duels'

// Recharts é o grosso do bundle e só esta página usa: carrega à parte
const XpChart = lazy(() => import('./XpChart').then((m) => ({ default: m.XpChart })))

/** Tarefas que o professor passou: atrasadas em vermelho; as feitas somem depois do prazo. */
function TasksPanel() {
  const tasks = useMyAssignments()
  const [today] = useState(() => new Date().toISOString().slice(0, 10))
  const visible = (tasks.data ?? []).filter((t) => t.status !== 'DONE' || t.dueOn >= today)
  if (!visible.length) return null
  const open = visible.filter((t) => t.status !== 'DONE').length
  return (
    <section className="panel" aria-labelledby="tasks-title">
      <div className="flex items-center gap-3">
        <CalendarCheck className="size-6 shrink-0 text-lumen" aria-hidden />
        <h2 id="tasks-title" className="text-xl font-semibold">
          Tarefas da turma
        </h2>
        <span className="ml-auto text-sm text-ink-soft">{open ? plural(open, 'para fazer', 'para fazer') : 'Tudo em dia'}</span>
      </div>
      <ul className="mt-3 divide-y divide-line">
        {visible.map((t) => (
          <li key={t.id}>
            <Link to={`/aulas/${t.lessonId}`} className="flex items-center gap-3 py-3 hover:text-lumen">
              <SubjectDot color={t.subjectColor} />
              <span className="flex-1">
                <span className={`block font-bold ${t.status === 'DONE' ? 'text-ink-soft line-through' : ''}`}>
                  {t.lessonTitle}
                </span>
                <span className="text-sm text-ink-soft">
                  {t.subjectName}, turma {t.className}
                </span>
              </span>
              <span
                className={`rounded-full px-2.5 py-0.5 text-sm font-bold ${
                  t.status === 'DONE'
                    ? 'bg-right-soft text-ink'
                    : t.status === 'LATE'
                      ? 'bg-wrong-soft text-ink'
                      : 'bg-sunken text-ink'
                }`}
              >
                {t.status === 'DONE'
                  ? 'Feita'
                  : t.status === 'LATE'
                    ? `Atrasada (${formatDay(t.dueOn)})`
                    : `Até ${formatDay(t.dueOn)}`}
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}

export function HomePage() {
  const me = useMe()
  const progress = useProgress()
  const dash = useStudentDashboard()

  if (progress.isPending || dash.isPending) return <Loading />
  if (progress.isError) return <ErrorState error={progress.error} onRetry={() => progress.refetch()} />
  if (dash.isError) return <ErrorState error={dash.error} onRetry={() => dash.refetch()} />

  const p = progress.data
  const d = dash.data
  const toNext = p.nextLevelXp - p.xp
  const firstName = me.data?.name.split(' ')[0]

  return (
    <div className="space-y-8">
      {/* Cabeçalho: o nível é o centro da página */}
      <section className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
        <div className="panel relative flex flex-col overflow-hidden p-6 sm:p-8">
          <p className="text-lg text-ink-soft">Olá, {firstName}.</p>
          <div className="mt-2 flex items-end gap-4">
            <p className="font-display text-7xl font-extrabold leading-none tracking-tight sm:text-8xl">{p.level}</p>
            <div className="pb-2">
              <p className="font-display text-2xl font-bold">nível</p>
              <p className="text-ink-soft">{p.xp} XP no total</p>
            </div>
          </div>
          <div className="mt-6">
            <MarkerBar
              value={levelProgress(p.xp, p.levelStartXp, p.nextLevelXp)}
              label={`Progresso para o nível ${p.level + 1}`}
            />
            <p className="mt-2 text-sm text-ink-soft">
              Faltam <strong className="text-ink">{toNext} XP</strong> para o nível {p.level + 1}
            </p>
          </div>
          <p className="mt-6 flex items-baseline gap-2">
            <span className="font-display text-3xl font-bold tabular-nums">+{p.weekXp} XP</span>
            <span className="text-ink-soft">nesta semana</span>
          </p>
          <div className="mt-auto flex flex-wrap items-center gap-2 pt-8">
            {p.achievements
              .filter((a) => a.unlockedAt)
              .map((a) => (
                <span
                  key={a.code}
                  title={a.title}
                  className="grid size-10 place-items-center rounded-xl bg-marker text-marker-ink"
                >
                  <AchievementIcon name={a.icon} className="size-5" />
                  <span className="sr-only">{a.title}</span>
                </span>
              ))}
            <Link to="/conquistas" className="ml-1 text-sm font-bold text-lumen underline underline-offset-4">
              {p.achievements.filter((a) => a.unlockedAt).length} de {p.achievements.length} conquistas
            </Link>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-3 lg:grid-cols-1">
          <div className="panel flex items-center gap-4">
            <Flame className={`size-8 shrink-0 ${p.streak > 0 ? 'text-wrong' : 'text-ink-soft'}`} aria-hidden />
            <div>
              <p className="font-display text-2xl font-bold">{plural(p.streak, 'dia seguido', 'dias seguidos')}</p>
              <p className="text-sm text-ink-soft">
                {p.streak > 0 ? 'Faça um quiz hoje para manter.' : 'Faça um quiz para começar uma sequência.'}
              </p>
              <p className="mt-1 flex items-center gap-1.5 text-sm">
                <Shield className={`size-4 ${p.streakShields > 0 ? 'text-lumen' : 'text-ink-soft'}`} aria-hidden />
                {p.streakShields > 0
                  ? `${plural(p.streakShields, 'escudo guardado', 'escudos guardados')}: salva a sequência se faltar um dia`
                  : `Estude ${7 - (p.streak % 7)} ${7 - (p.streak % 7) === 1 ? 'dia' : 'dias'} seguidos para ganhar um escudo`}
              </p>
            </div>
          </div>
          <div className="panel">
            <div className="flex items-center gap-3">
              <Target className="size-6 shrink-0 text-lumen" aria-hidden />
              <p className="font-bold">
                Meta: {Math.min(p.quizzesThisWeek, p.weeklyGoal)} de {plural(p.weeklyGoal, 'quiz', 'quizzes')} na semana
              </p>
            </div>
            <div className="mt-3">
              <MarkerBar value={Math.min(1, p.quizzesThisWeek / p.weeklyGoal)} label="Meta semanal de quizzes" />
            </div>
            <Link to="/configuracoes" className="mt-2 inline-block text-sm text-lumen underline-offset-4 hover:underline">
              Mudar meta
            </Link>
          </div>
          <div className={`panel ${p.challenge.completed ? 'border-marker bg-marker/15' : ''}`}>
            <div className="flex items-center gap-3">
              <Trophy className="size-6 shrink-0 text-lumen" aria-hidden />
              <p className="font-bold">Desafio da semana</p>
            </div>
            <p className="mt-1">{p.challenge.title}</p>
            <p className="mt-2 text-sm text-ink-soft">
              {p.challenge.completed
                ? `Concluído! +${p.challenge.rewardXp} XP`
                : `${p.challenge.progress} de ${p.challenge.target} feitos. Vale ${p.challenge.rewardXp} XP.`}
            </p>
          </div>
        </div>
      </section>

      {d.reviewDue > 0 && (
        <section aria-labelledby="review-title" className="panel flex flex-wrap items-center gap-4 border-lumen/40">
          <RotateCcw className="size-8 shrink-0 text-lumen" aria-hidden />
          <div className="min-w-48 flex-1">
            <h2 id="review-title" className="text-xl font-semibold">
              Revisão do dia
            </h2>
            <p className="text-ink-soft">
              {plural(d.reviewDue, 'questão que você errou voltou', 'questões que você errou voltaram')} para você fixar.
              Completar vale +10 XP.
            </p>
          </div>
          <Link to="/revisao" className="btn-primary">
            Revisar agora
          </Link>
        </section>
      )}

      <TasksPanel />
      <DuelsPanel />

      <div className="grid gap-6 lg:grid-cols-2">
        <section className="panel" aria-labelledby="next-title">
          <h2 id="next-title" className="text-xl font-semibold">
            Continue de onde parou
          </h2>
          {d.next.length === 0 ? (
            <p className="mt-3 text-ink-soft">Você já tentou todas as aulas disponíveis. Que tal revisar as abaixo?</p>
          ) : (
            <ul className="mt-3 divide-y divide-line">
              {d.next.map((l) => (
                <li key={l.lessonId}>
                  <Link to={`/aulas/${l.lessonId}`} className="flex items-center gap-3 py-3 hover:text-lumen">
                    <SubjectDot color={l.subjectColor} />
                    <span className="flex-1">
                      <span className="block font-bold">{l.title}</span>
                      <span className="text-sm text-ink-soft">{l.subjectName}</span>
                    </span>
                    <span className="text-sm font-bold text-lumen">Estudar</span>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="panel" aria-labelledby="review-title">
          <h2 id="review-title" className="text-xl font-semibold">
            Vale revisar
          </h2>
          {d.toReview.length === 0 ? (
            <p className="mt-3 text-ink-soft">Nenhuma aula abaixo de 70% de acerto. Siga assim.</p>
          ) : (
            <ul className="mt-3 divide-y divide-line">
              {d.toReview.map((l) => (
                <li key={l.lessonId}>
                  <Link to={`/aulas/${l.lessonId}`} className="flex items-center gap-3 py-3 hover:text-lumen">
                    <SubjectDot color={l.subjectColor} />
                    <span className="flex-1">
                      <span className="block font-bold">{l.title}</span>
                      <span className="text-sm text-ink-soft">{l.subjectName}</span>
                    </span>
                    <span className="text-sm text-ink-soft">melhor: {l.bestPercent}%</span>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      {/* reserva a altura do gráfico: a página não pula quando ele chega */}
      <Suspense
        fallback={
          <div className="panel grid h-[19.5rem] place-items-center">
            <Loading label="Carregando gráfico" />
          </div>
        }
      >
        <XpChart data={d.xpByDay} />
      </Suspense>

      <div className="grid gap-6 lg:grid-cols-2">
        <section className="panel" aria-labelledby="subj-title">
          <h2 id="subj-title" className="text-xl font-semibold">
            Acerto por disciplina
          </h2>
          {d.subjects.length === 0 ? (
            <Empty>Responda um quiz para ver seu desempenho aqui.</Empty>
          ) : (
            <ul className="mt-4 space-y-4">
              {d.subjects.map((s) => (
                <li key={s.subjectId}>
                  <div className="mb-1 flex items-center justify-between gap-2">
                    <span className="flex items-center gap-2 font-bold">
                      <SubjectDot color={s.color} />
                      {s.name}
                    </span>
                    <span className="tabular-nums">
                      {s.accuracy}% <span className="text-sm text-ink-soft">em {plural(s.attempts, 'quiz', 'quizzes')}</span>
                    </span>
                  </div>
                  <div className="h-2.5 rounded-full bg-sunken" aria-hidden>
                    <div className="h-full rounded-full" style={{ width: `${Math.max(s.accuracy, 2)}%`, background: s.color }} />
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="panel" aria-labelledby="missed-title">
          <h2 id="missed-title" className="text-xl font-semibold">
            Questões que você ainda erra
          </h2>
          {d.missed.length === 0 ? (
            <p className="mt-3 text-ink-soft">Nada pendente: as questões que você errou já foram acertadas depois.</p>
          ) : (
            <ul className="mt-3 divide-y divide-line">
              {d.missed.map((q) => (
                <li key={q.questionId} className="py-3">
                  <p>{q.statement}</p>
                  <p className="text-sm text-ink-soft">
                    <Link to={`/aulas/${q.lessonId}`} className="text-lumen underline underline-offset-4">
                      {q.lessonTitle}
                    </Link>
                    , errou {plural(q.misses, 'vez', 'vezes')}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  )
}
