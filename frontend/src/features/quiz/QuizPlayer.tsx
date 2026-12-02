import { Lightbulb } from 'lucide-react'
import { AnimatePresence, motion, useReducedMotion } from 'motion/react'
import { useState } from 'react'
import { DifficultyTag } from '@/components/ui'
import type { AttemptView } from '@/lib/types'

/** O que vai para o servidor: alternativa escolhida (múltipla escolha) ou texto digitado (lacuna). */
export type Submission = { answers: Record<string, string>; texts: Record<string, string> }

/**
 * Uma questão por vez. Alternativas são rádios nativos (setas do teclado funcionam); lacuna é um campo de texto.
 * A dica é pedida ao servidor (fica registrada: a questão passa a valer metade do XP).
 */
export function QuizPlayer({
  attempt,
  onSubmit,
  submitting,
  onHint,
}: {
  attempt: AttemptView
  onSubmit: (s: Submission) => void
  submitting: boolean
  onHint?: (questionId: string) => Promise<string>
}) {
  const [index, setIndex] = useState(0)
  const [answers, setAnswers] = useState<Record<string, string>>({})
  const [texts, setTexts] = useState<Record<string, string>>({})
  const [hints, setHints] = useState<Record<string, string>>({})
  const [loadingHint, setLoadingHint] = useState(false)
  const reduce = useReducedMotion()
  const q = attempt.questions[index]
  const total = attempt.questions.length
  const last = index === total - 1
  const done = (id: string) => !!answers[id] || !!texts[id]?.trim()
  const answered = attempt.questions.filter((x) => done(x.id)).length

  const askHint = async () => {
    if (!onHint) return
    setLoadingHint(true)
    try {
      const hint = await onHint(q.id)
      setHints((h) => ({ ...h, [q.id]: hint }))
    } finally {
      setLoadingHint(false)
    }
  }

  const submit = () => {
    const chosen: Submission = { answers: {}, texts: {} }
    for (const x of attempt.questions) {
      if (x.kind === 'TEXT') chosen.texts[x.id] = texts[x.id].trim()
      else chosen.answers[x.id] = answers[x.id]
    }
    onSubmit(chosen)
  }

  return (
    <div className="mx-auto max-w-2xl">
      <div className="mb-6 flex items-center gap-1.5" aria-hidden>
        {attempt.questions.map((x, i) => (
          <span
            key={x.id}
            className={`h-2 flex-1 rounded-full transition-colors ${i === index ? 'bg-lumen' : done(x.id) ? 'bg-lumen/45' : 'bg-sunken'}`}
          />
        ))}
      </div>

      <AnimatePresence mode="wait" initial={false}>
        <motion.fieldset
          key={q.id}
          initial={reduce ? false : { opacity: 0, x: 24 }}
          animate={{ opacity: 1, x: 0 }}
          exit={reduce ? undefined : { opacity: 0, x: -24 }}
          transition={{ duration: 0.18 }}
        >
          <div className="mb-3 flex items-center justify-between gap-2">
            <p className="font-bold text-ink-soft">
              Questão {index + 1} de {total}
            </p>
            <DifficultyTag value={q.difficulty} />
          </div>
          <legend className="sr-only">
            Questão {index + 1} de {total}: {q.statement}
          </legend>
          <p className="font-display text-2xl font-semibold leading-snug sm:text-3xl" aria-hidden>
            {q.statement}
          </p>

          {q.kind === 'TEXT' ? (
            <div className="mt-6">
              <label htmlFor={`t-${q.id}`} className="label">
                Sua resposta
              </label>
              <input
                id={`t-${q.id}`}
                className="field text-lg"
                autoComplete="off"
                maxLength={200}
                value={texts[q.id] ?? ''}
                onChange={(e) => setTexts((t) => ({ ...t, [q.id]: e.target.value }))}
                onKeyDown={(e) => {
                  // Enter avança (ou envia na última), como clicar no botão
                  if (e.key !== 'Enter' || !done(q.id)) return
                  if (!last) setIndex((i) => i + 1)
                  else if (answered === total) submit()
                }}
              />
              <p className="mt-1 text-sm text-ink-soft">Maiúsculas e acentos não importam.</p>
            </div>
          ) : (
            <div className="mt-6 space-y-3">
              {q.options.map((o, i) => {
                const checked = answers[q.id] === o.id
                return (
                  <label
                    key={o.id}
                    className={`flex cursor-pointer items-center gap-4 rounded-2xl border-2 px-4 py-4 text-lg transition-colors has-[:focus-visible]:outline has-[:focus-visible]:outline-3 has-[:focus-visible]:outline-lumen ${
                      checked ? 'border-lumen bg-lumen-soft ring-2 ring-lumen/30' : 'border-line bg-surface hover:border-lumen/50'
                    }`}
                  >
                    <input
                      type="radio"
                      name={`q-${q.id}`}
                      value={o.id}
                      checked={checked}
                      onChange={() => setAnswers((a) => ({ ...a, [q.id]: o.id }))}
                      className="sr-only"
                    />
                    <span
                      className={`grid size-9 shrink-0 place-items-center rounded-xl font-display font-bold ${
                        checked ? 'bg-lumen text-lumen-ink' : 'bg-sunken text-ink-soft'
                      }`}
                      aria-hidden
                    >
                      {String.fromCharCode(65 + i)}
                    </span>
                    {o.text}
                  </label>
                )
              })}
            </div>
          )}

          {q.hasHint && onHint && (
            <div className="mt-5">
              {hints[q.id] ? (
                <p role="status" className="flex gap-2 rounded-xl bg-marker/20 px-4 py-3">
                  <Lightbulb className="mt-0.5 size-5 shrink-0" aria-hidden />
                  <span>
                    <strong>Dica:</strong> {hints[q.id]}
                  </span>
                </p>
              ) : (
                <button type="button" className="btn-ghost" disabled={loadingHint} onClick={askHint}>
                  <Lightbulb className="size-4" aria-hidden /> {loadingHint ? 'Abrindo dica…' : 'Ver dica'}
                  {!attempt.practice && <span className="font-normal text-ink-soft">(vale metade do XP)</span>}
                </button>
              )}
            </div>
          )}
        </motion.fieldset>
      </AnimatePresence>

      <div className="mt-8 flex items-center justify-between gap-3">
        <button className="btn-ghost" disabled={index === 0} onClick={() => setIndex((i) => i - 1)}>
          Anterior
        </button>
        {last ? (
          <button className="btn-primary" disabled={answered < total || submitting} onClick={submit}>
            {submitting ? 'Corrigindo…' : answered < total ? `Responda todas (${answered}/${total})` : 'Enviar respostas'}
          </button>
        ) : (
          <button className="btn-primary" disabled={!done(q.id)} onClick={() => setIndex((i) => i + 1)}>
            Próxima
          </button>
        )}
      </div>
    </div>
  )
}
