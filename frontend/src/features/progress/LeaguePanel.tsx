import { ArrowDown, ArrowUp, Medal } from 'lucide-react'
import { ErrorState, Loading } from '@/components/ui'
import { plural } from '@/lib/format'
import { useLeague } from '@/lib/queries'
import type { LeagueTier } from '@/lib/types'

const tierName: Record<LeagueTier, string> = { BRONZE: 'Bronze', PRATA: 'Prata', OURO: 'Ouro', DIAMANTE: 'Diamante' }
// só o ícone leva a cor do metal; o texto fica na tinta do tema (contraste garantido)
const tierColor: Record<LeagueTier, string> = { BRONZE: '#b5703a', PRATA: '#8a94a6', OURO: '#d9a400', DIAMANTE: '#3fb5d6' }

/** Liga da semana: quem está nas zonas de subida e de queda, e quanto falta para fechar. */
export function LeaguePanel() {
  const league = useLeague(true)
  if (league.isPending) return <Loading label="Carregando sua liga" />
  if (league.isError) return <ErrorState error={league.error} />
  const l = league.data
  return (
    <section aria-labelledby="league-title" className="panel space-y-4">
      <div className="flex flex-wrap items-center gap-4">
        <Medal className="size-10 shrink-0" style={{ color: tierColor[l.tier] }} aria-hidden />
        <div className="flex-1">
          <h2 id="league-title" className="font-display text-2xl font-bold">
            Liga {tierName[l.tier]}
          </h2>
          <p className="text-ink-soft">
            Fecha em {plural(l.daysLeft, 'dia', 'dias')}.{' '}
            {l.promote > 0 && `${plural(l.promote, 'sobe', 'sobem')}`}
            {l.promote > 0 && l.demote > 0 && ' e '}
            {l.demote > 0 && `${plural(l.demote, 'cai', 'caem')}`}
            {(l.promote > 0 || l.demote > 0) && ' quando a semana fechar.'}
          </p>
        </div>
      </div>
      <ol className="divide-y divide-line">
        {l.standings.map((e) => (
          <li key={`${e.position}-${e.name}`} className={`flex items-center gap-3 py-2.5 ${e.me ? 'font-bold' : ''}`}>
            <span className="w-8 shrink-0 text-end font-display tabular-nums text-ink-soft">{e.position}º</span>
            <span className="w-5 shrink-0" aria-hidden>
              {e.zone === 'UP' && <ArrowUp className="size-5 text-right" />}
              {e.zone === 'DOWN' && <ArrowDown className="size-5 text-wrong" />}
            </span>
            <span className="flex-1">
              {e.name}
              {e.me && ' (você)'}
              <span className="sr-only">
                {e.zone === 'UP' ? ', na zona de subida' : e.zone === 'DOWN' ? ', na zona de queda' : ''}
              </span>
            </span>
            <span className="font-display tabular-nums">{e.xp} XP</span>
          </li>
        ))}
      </ol>
    </section>
  )
}
