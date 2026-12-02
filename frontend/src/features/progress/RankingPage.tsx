import { EyeOff } from 'lucide-react'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { Empty, ErrorState, Loading, PageTitle } from '@/components/ui'
import { useClasses, useMe, useRanking } from '@/lib/queries'
import type { RankingEntry } from '@/lib/types'
import { LeaguePanel } from './LeaguePanel'

const podium = ['bg-marker text-marker-ink', 'bg-lumen-soft text-lumen', 'bg-sunken text-ink']

function Row({ e }: { e: RankingEntry }) {
  return (
    <li className={`flex items-center gap-4 px-5 py-3 ${e.me ? 'bg-lumen-soft' : ''}`} aria-current={e.me ? 'true' : undefined}>
      <span
        className={`grid size-10 shrink-0 place-items-center rounded-full font-display text-lg font-bold ${
          e.position <= 3 ? podium[e.position - 1] : 'text-ink-soft'
        }`}
      >
        {e.position}
      </span>
      <span className="flex-1">
        <span className="block font-bold">
          {e.name}
          {e.me && ' (você)'}
        </span>
        <span className="text-sm text-ink-soft">Nível {e.level}</span>
      </span>
      <span className="font-display text-lg font-bold tabular-nums">{e.xp} XP</span>
    </li>
  )
}

export function RankingPage() {
  const [period, setPeriod] = useState<'week' | 'all'>('week')
  // ?turma=<id> (vindo da tela de turmas) escolhe o ranking da turma; sem ele, a escola toda
  const [params, setParams] = useSearchParams()
  const classId = params.get('turma') ?? undefined
  const classes = useClasses()
  const ranking = useRanking(period, classId)
  const me = useMe()
  const student = me.data?.role === 'STUDENT'
  const tabs = [
    { id: 'week', label: 'Esta semana' },
    { id: 'all', label: 'Geral' },
  ] as const

  return (
    <div className="space-y-6">
      <PageTitle>Ranking</PageTitle>
      {student && <LeaguePanel />}
      <div className="flex flex-wrap items-center gap-3">
        {!!classes.data?.length && (
          <div>
            <label htmlFor="ranking-scope" className="sr-only">
              Quem comparar
            </label>
            <select
              id="ranking-scope"
              className="field w-auto py-2.5"
              value={classId ?? ''}
              onChange={(e) =>
                setParams(e.target.value ? { turma: e.target.value } : {}, {
                  replace: true,
                })
              }
            >
              <option value="">Escola toda</option>
              {classes.data.map((c) => (
                <option key={c.id} value={c.id}>
                  Turma {c.name}
                </option>
              ))}
            </select>
          </div>
        )}
        <div role="tablist" aria-label="Período" className="inline-flex rounded-xl border border-line bg-surface p-1">
          {tabs.map((t) => (
            <button
              key={t.id}
              role="tab"
              aria-selected={period === t.id}
              className={`rounded-lg px-4 py-2 font-bold ${period === t.id ? 'bg-lumen text-lumen-ink' : 'text-ink-soft'}`}
              onClick={() => setPeriod(t.id)}
            >
              {t.label}
            </button>
          ))}
        </div>
      </div>

      {ranking.isPending ? (
        <Loading />
      ) : ranking.isError ? (
        <ErrorState error={ranking.error} />
      ) : (
        <div className="grid gap-6 lg:grid-cols-[1fr_18rem]">
          {ranking.data.top.length === 0 ? (
            <Empty>Ninguém pontuou neste período ainda.</Empty>
          ) : (
            <ol className="panel divide-y divide-line overflow-hidden p-0">
              {ranking.data.top.map((e) => (
                <Row key={`${e.position}-${e.name}-${e.me}`} e={e} />
              ))}
            </ol>
          )}
          {student && (
            <aside className="panel h-fit space-y-2">
              {ranking.data.me ? (
                <>
                  <p className="text-ink-soft">Sua posição</p>
                  <p className="font-display text-5xl font-extrabold">{ranking.data.me.position}º</p>
                  <p>
                    {ranking.data.me.xp} XP {period === 'week' ? 'nesta semana' : 'no total'}
                  </p>
                  {ranking.data.me.hidden && (
                    <p className="flex items-center gap-2 text-sm text-ink-soft">
                      <EyeOff className="size-4" aria-hidden /> Você está oculto: só você vê sua posição.
                    </p>
                  )}
                </>
              ) : null}
              <Link to="/configuracoes" className="inline-block text-sm text-lumen underline-offset-4 hover:underline">
                Privacidade no ranking
              </Link>
            </aside>
          )}
        </div>
      )}
    </div>
  )
}
