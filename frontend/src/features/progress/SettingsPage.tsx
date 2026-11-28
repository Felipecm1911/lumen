import { useState } from 'react'
import { toast } from 'sonner'
import { ErrorState, Loading, PageTitle } from '@/components/ui'
import { api, ApiError } from '@/lib/api'
import { usePreferences, useSave } from '@/lib/queries'
import type { Preferences, Visibility } from '@/lib/types'

const visibilities: { value: Visibility; label: string; help: string }[] = [
  { value: 'PUBLIC', label: 'Com meu nome', help: 'Colegas veem seu nome e seu XP.' },
  { value: 'ANONYMOUS', label: 'Anônimo', help: 'Você aparece como "Estudante anônimo".' },
  { value: 'HIDDEN', label: 'Oculto', help: 'Você sai do ranking; só você vê sua posição.' },
]

export function SettingsPage() {
  const prefs = usePreferences()
  if (prefs.isPending) return <Loading />
  if (prefs.isError) return <ErrorState error={prefs.error} />
  return <SettingsForm initial={prefs.data} />
}

function SettingsForm({ initial }: { initial: Preferences }) {
  const [form, setForm] = useState(initial)
  const save = useSave((p: Preferences) => api<Preferences>('/me/preferences', { method: 'PATCH', body: p }))

  return (
    <div className="max-w-xl space-y-6">
      <PageTitle>Preferências</PageTitle>
      <form
        className="space-y-6"
        onSubmit={(e) => {
          e.preventDefault()
          save.mutate(form, { onSuccess: () => toast.success('Preferências salvas') })
        }}
      >
        <fieldset className="panel">
          <legend className="px-1 font-display text-xl font-semibold">Privacidade no ranking</legend>
          <div className="mt-2 space-y-2">
            {visibilities.map((v) => (
              <label
                key={v.value}
                className="flex cursor-pointer gap-3 rounded-xl border border-line p-3 has-[:checked]:border-lumen has-[:checked]:bg-lumen-soft"
              >
                <input
                  type="radio"
                  name="visibility"
                  className="mt-1 size-4 accent-[var(--lumen)]"
                  checked={form.rankingVisibility === v.value}
                  onChange={() => setForm({ ...form, rankingVisibility: v.value })}
                />
                <span>
                  <span className="block font-bold">{v.label}</span>
                  <span className="text-sm text-ink-soft">{v.help}</span>
                </span>
              </label>
            ))}
          </div>
        </fieldset>

        <div className="panel">
          <label htmlFor="goal" className="font-display text-xl font-semibold">
            Meta semanal
          </label>
          <p id="goal-help" className="text-sm text-ink-soft">
            Quantos quizzes você quer fazer por semana (1 a 50).
          </p>
          <input
            id="goal"
            type="number"
            min={1}
            max={50}
            aria-describedby="goal-help"
            className="field mt-3 w-28"
            value={form.weeklyGoal}
            onChange={(e) => setForm({ ...form, weeklyGoal: Number(e.target.value) })}
          />
        </div>

        {save.error instanceof ApiError && (
          <p role="alert" className="text-wrong">
            {Object.values(save.error.fieldErrors)[0] ?? save.error.message}
          </p>
        )}
        <button className="btn-primary" disabled={save.isPending}>
          Salvar preferências
        </button>
      </form>
    </div>
  )
}
