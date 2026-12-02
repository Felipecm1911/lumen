import { Check, X } from 'lucide-react'
import { DifficultyTag } from '@/components/ui'
import type { Feedback } from '@/lib/types'

/** Correção questão a questão: a escolhida errada em vermelho, a certa "pintada" de marca-texto. */
export function FeedbackList({ items }: { items: Feedback[] }) {
  return (
    <ol className="space-y-4">
      {items.map((f, n) => {
        // o professor pode ter reescrito a alternativa depois: só marca a atual se o texto ainda é o que o aluno viu
        const chosenNow = f.options.find((o) => o.id === f.chosenOptionId)
        const chosenStillSame = !!chosenNow && (f.chosenText == null || chosenNow.text === f.chosenText)
        return (
          <li key={f.questionId} className={`panel border-l-8 ${f.correct ? 'border-l-right' : 'border-l-wrong'}`}>
            <div className="flex flex-wrap items-start justify-between gap-3">
              <p className="flex-1 font-bold">
                {n + 1}. {f.statement}
              </p>
              <div className="flex items-center gap-2">
                {f.hintUsed && <span className="rounded-full bg-sunken px-2.5 py-0.5 text-sm">Com dica</span>}
                <DifficultyTag value={f.difficulty} />
                {f.xp > 0 && (
                  <span className="rounded-full bg-marker px-2.5 py-0.5 text-sm font-bold text-marker-ink">+{f.xp} XP</span>
                )}
              </div>
            </div>
            <p className={`mt-1 flex items-center gap-1.5 font-bold ${f.correct ? 'text-right' : 'text-wrong'}`}>
              {f.correct ? <Check className="size-4" aria-hidden /> : <X className="size-4" aria-hidden />}
              {f.correct ? 'Você acertou' : 'Você errou'}
            </p>
            {f.kind === 'TEXT' ? (
              <div className="mt-3 space-y-1">
                <p>
                  Você escreveu: <span className={f.correct ? 'font-bold' : 'text-wrong'}>{f.chosenText || '(em branco)'}</span>
                </p>
                <p className="text-ink-soft">
                  {f.options.length > 1 ? 'Respostas aceitas: ' : 'Resposta: '}
                  <strong className="text-ink">{f.options.map((o) => o.text).join(', ')}</strong>
                </p>
              </div>
            ) : (
              <ul className="mt-3 space-y-1.5">
                {f.options.map((o) => {
                  const isCorrect = o.id === f.correctOptionId
                  const chosen = chosenStillSame && o.id === f.chosenOptionId
                  return (
                    <li key={o.id} className="flex items-center gap-2">
                      <span className="w-5 shrink-0" aria-hidden>
                        {isCorrect ? (
                          <Check className="size-5 text-right" />
                        ) : chosen ? (
                          <X className="size-5 text-wrong" />
                        ) : null}
                      </span>
                      <span className={isCorrect ? 'relative font-bold' : chosen ? 'text-wrong line-through' : 'text-ink-soft'}>
                        {isCorrect && (
                          <span className="marker-stroke absolute inset-x-[-4px] bottom-0 top-1/2 opacity-70" aria-hidden />
                        )}
                        <span className="relative">{o.text}</span>
                      </span>
                      <span className="sr-only">
                        {isCorrect ? '(resposta correta)' : ''}
                        {chosen ? '(sua resposta)' : ''}
                      </span>
                    </li>
                  )
                })}
              </ul>
            )}
            {f.kind !== 'TEXT' && !chosenStillSame && f.chosenText && (
              <p className="mt-2">
                Sua resposta na época: <span className={f.correct ? 'font-bold' : 'text-wrong'}>{f.chosenText}</span>
              </p>
            )}
            {f.explanation && <p className="mt-3 rounded-xl bg-sunken px-3 py-2">{f.explanation}</p>}
          </li>
        )
      })}
    </ol>
  )
}
