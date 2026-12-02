import { Lock } from 'lucide-react'
import { AchievementIcon, ErrorState, Loading, MarkerBar, PageTitle } from '@/components/ui'
import { formatDateTime, levelProgress } from '@/lib/format'
import { useHistory, useProgress } from '@/lib/queries'
import { Link } from 'react-router'

export function AchievementsPage() {
  const progress = useProgress()
  const history = useHistory()
  if (progress.isPending) return <Loading />
  if (progress.isError) return <ErrorState error={progress.error} />
  const p = progress.data
  const unlocked = p.achievements.filter((a) => a.unlockedAt).length

  return (
    <div className="space-y-8">
      <PageTitle>Conquistas</PageTitle>

      <section className="panel">
        <p className="font-display text-2xl font-bold">
          Nível {p.level}, {p.xp} XP
        </p>
        <div className="mt-3">
          <MarkerBar value={levelProgress(p.xp, p.levelStartXp, p.nextLevelXp)} label={`Progresso para o nível ${p.level + 1}`} />
        </div>
        <p className="mt-2 text-sm text-ink-soft">
          {unlocked} de {p.achievements.length} conquistas. Cada uma vale 25 XP.
        </p>
      </section>

      <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {p.achievements.map((a) => {
          const on = !!a.unlockedAt
          return (
            <li key={a.code} className={`panel flex gap-4 ${on ? '' : 'border-dashed bg-transparent'}`}>
              <span
                className={`grid size-14 shrink-0 place-items-center rounded-2xl ${on ? 'bg-marker text-marker-ink' : 'bg-sunken text-ink-soft'}`}
              >
                {on ? <AchievementIcon name={a.icon} className="size-7" /> : <Lock className="size-6" aria-hidden />}
              </span>
              <div>
                <h2 className={`text-lg font-semibold ${on ? '' : 'text-ink-soft'}`}>{a.title}</h2>
                <p className="text-ink-soft">{a.description}</p>
                <p className="mt-1 text-sm">
                  {on ? `Desbloqueada em ${formatDateTime(a.unlockedAt!)}` : <span className="text-ink-soft">Bloqueada</span>}
                </p>
              </div>
            </li>
          )
        })}
      </ul>

      <section aria-labelledby="hist">
        <h2 id="hist" className="mb-3 text-xl font-semibold">
          Histórico de quizzes
        </h2>
        {history.data?.length ? (
          <div className="panel overflow-x-auto p-0">
            <table className="w-full min-w-[32rem] text-left">
              <thead className="text-sm text-ink-soft">
                <tr>
                  <th className="px-5 py-3 font-bold">Aula</th>
                  <th className="px-5 py-3 font-bold">Quando</th>
                  <th className="px-5 py-3 text-end font-bold">Acertos</th>
                  <th className="px-5 py-3 text-end font-bold">XP</th>
                </tr>
              </thead>
              <tbody>
                {history.data.map((h) => (
                  <tr key={h.attemptId} className="border-t border-line">
                    <td className="px-5 py-3">
                      <Link to={`/tentativas/${h.attemptId}`} className="font-bold hover:text-lumen">
                        {h.lessonTitle}
                      </Link>
                      <span className="block text-sm text-ink-soft">
                        {h.subjectName}
                        {h.practice && ', treino (não vale XP)'}
                      </span>
                    </td>
                    <td className="px-5 py-3 text-sm">{formatDateTime(h.submittedAt)}</td>
                    <td className="px-5 py-3 text-end tabular-nums">
                      {h.correct}/{h.total}
                    </td>
                    <td className="px-5 py-3 text-end tabular-nums">{h.xp}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {history.hasNextPage && (
              <div className="border-t border-line p-3 text-center">
                <button className="btn-ghost" disabled={history.isFetchingNextPage} onClick={() => history.fetchNextPage()}>
                  {history.isFetchingNextPage ? 'Carregando…' : 'Carregar mais'}
                </button>
              </div>
            )}
          </div>
        ) : (
          <p className="text-ink-soft">Nenhum quiz enviado ainda.</p>
        )}
      </section>
    </div>
  )
}
