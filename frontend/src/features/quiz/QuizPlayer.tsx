import { AnimatePresence, motion, useReducedMotion } from 'motion/react'
import { useState } from 'react'
import { DifficultyTag } from '@/components/ui'
import type { AttemptView } from '@/lib/types'

/** Uma questão por vez. Alternativas são rádios nativos (setas do teclado funcionam). */
export function QuizPlayer({
  attempt,
  onSubmit,
  submitting,
}: {
  attempt: AttemptView
  onSubmit: (answers: Record<string, string>) => void
  submitting: boolean
}) {
  const [index, setIndex] = useState(0)
  const [answers, setAnswers] = useState<Record<string, string>>({})
  const reduce = useReducedMotion()
  const q = attempt.questions[index]
  const total = attempt.questions.length
  const last = index === total - 1
  const answered = Object.keys(answers).length

  return (
    <div className="mx-auto max-w-2xl">
      <div className="mb-6 flex items-center gap-1.5" aria-hidden>
        {attempt.questions.map((x, i) => (
          <span
            key={x.id}
            className={`h-2 flex-1 rounded-full transition-colors ${
              i === index ? 'bg-lumen' : answers[x.id] ? 'bg-lumen/45' : 'bg-sunken'
            }`}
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
        </motion.fieldset>
      </AnimatePresence>

      <div className="mt-8 flex items-center justify-between gap-3">
        <button className="btn-ghost" disabled={index === 0} onClick={() => setIndex((i) => i - 1)}>
          Anterior
        </button>
        {last ? (
          <button className="btn-primary" disabled={answered < total || submitting} onClick={() => onSubmit(answers)}>
            {submitting ? 'Corrigindo…' : answered < total ? `Responda todas (${answered}/${total})` : 'Enviar respostas'}
          </button>
        ) : (
          <button className="btn-primary" disabled={!answers[q.id]} onClick={() => setIndex((i) => i + 1)}>
            Próxima
          </button>
        )}
      </div>
    </div>
  )
}
