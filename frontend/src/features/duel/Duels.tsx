import { Swords } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { toast } from 'sonner'
import { api, ApiError } from '@/lib/api'
import { useDuels, useOpponents, useSave } from '@/lib/queries'
import type { Duel } from '@/lib/types'

const outcomeText: Record<Duel['outcome'], string> = {
  WAITING_ME: 'Sua vez',
  WAITING_THEM: 'Esperando o colega',
  WON: 'Você venceu',
  LOST: 'Você perdeu',
  DRAW: 'Empate',
  EXPIRED: 'Venceu o prazo',
}

/** Na aula: desafia um colega da turma (só os que aparecem no ranking com nome) a fazer o mesmo quiz. */
export function ChallengeForm({ lessonId }: { lessonId: string }) {
  const opponents = useOpponents(true)
  const [opponentId, setOpponentId] = useState('')
  const challenge = useSave((id: string) => api<Duel>('/duels', { method: 'POST', body: { opponentId: id, lessonId } }))
  if (!opponents.data?.length) return null
  const chosen = opponentId || opponents.data[0].id
  return (
    <form
      className="panel space-y-3"
      onSubmit={(e) => {
        e.preventDefault()
        challenge.mutate(chosen, {
          onSuccess: (d) => toast.success(`Desafio enviado para ${d.opponentName}. Faça o quiz em até 3 dias.`),
          onError: (err) => toast.error(err instanceof ApiError ? err.message : 'Não foi possível desafiar.'),
        })
      }}
    >
      <h2 className="flex items-center gap-2 font-semibold">
        <Swords className="size-5 text-lumen" aria-hidden /> Desafiar um colega
      </h2>
      <p className="text-sm text-ink-soft">
        Os dois fazem este quiz; vence quem acertar mais. A nota do outro só aparece no fim.
      </p>
      <div>
        <label htmlFor="duel-opponent" className="label">
          Colega
        </label>
        <select id="duel-opponent" className="field" value={chosen} onChange={(e) => setOpponentId(e.target.value)}>
          {opponents.data.map((o) => (
            <option key={o.id} value={o.id}>
              {o.name}
            </option>
          ))}
        </select>
      </div>
      <button className="btn-ghost w-full" disabled={challenge.isPending}>
        Desafiar
      </button>
    </form>
  )
}

/** No painel: duelos em andamento e os últimos resultados. Some quando não há nenhum. */
export function DuelsPanel() {
  const duels = useDuels()
  const list = (duels.data ?? []).slice(0, 5)
  if (!list.length) return null
  return (
    <section aria-labelledby="duels-title" className="panel">
      <h2 id="duels-title" className="flex items-center gap-2 text-xl font-semibold">
        <Swords className="size-6 text-lumen" aria-hidden /> Duelos
      </h2>
      <ul className="mt-3 divide-y divide-line">
        {list.map((d) => (
          <li key={d.id} className="flex flex-wrap items-center gap-3 py-3">
            <span className="flex-1">
              <span className="block font-bold">
                {d.challengedByMe ? 'Você desafiou' : 'Desafio de'} {d.opponentName}
              </span>
              <span className="text-sm text-ink-soft">
                {d.lessonTitle}
                {d.myPercent !== null && `, você: ${d.myPercent}%`}
                {d.theirPercent !== null && `, ${d.opponentName.split(' ')[0]}: ${d.theirPercent}%`}
              </span>
            </span>
            {d.outcome === 'WAITING_ME' ? (
              <Link to={`/aulas/${d.lessonId}/quiz`} className="btn-primary px-4 py-1.5">
                Responder
              </Link>
            ) : (
              <span
                className={`rounded-full px-2.5 py-0.5 text-sm font-bold text-ink ${
                  d.outcome === 'WON' ? 'bg-right-soft' : d.outcome === 'LOST' ? 'bg-wrong-soft' : 'bg-sunken'
                }`}
              >
                {outcomeText[d.outcome]}
              </span>
            )}
          </li>
        ))}
      </ul>
    </section>
  )
}
