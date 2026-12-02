import { animate, motion, useReducedMotion } from 'motion/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { AchievementIcon } from '@/components/ui'
import type { QuizResult } from '@/lib/types'
import { FeedbackList } from './FeedbackList'

function CountUp({ to }: { to: number }) {
  const reduce = useReducedMotion()
  const [value, setValue] = useState(reduce ? to : 0)
  useEffect(() => {
    if (reduce) return
    const c = animate(0, to, { duration: 1.1, ease: 'easeOut', onUpdate: (v) => setValue(Math.round(v)) })
    return () => c.stop()
  }, [to, reduce])
  return <>{value}</>
}

/** O momento de recompensa: um único movimento orquestrado (XP contando, conquistas entrando em sequência). */
export function ResultView({ result, onRetry }: { result: QuizResult; onRetry?: () => void }) {
  const reduce = useReducedMotion()
  const gained = result.xpQuestions + result.xpPerfectBonus + result.xpRewards
  const levelUp = result.levelAfter > result.levelBefore
  const headline = result.percent === 100 ? 'Gabaritou!' : result.passed ? 'Aula concluída' : 'Quase lá. Revise e tente de novo'

  return (
    <div className="mx-auto max-w-3xl space-y-8">
      <section className="panel overflow-hidden p-6 text-center sm:p-10" aria-live="polite">
        <h1 className="text-3xl font-bold sm:text-4xl">{headline}</h1>
        <p className="mt-2 text-lg text-ink-soft">
          {result.correct} de {result.total} certas ({result.percent}%)
        </p>
        <div className="mt-8 flex justify-center">
          <span className="relative inline-block px-6 py-2">
            <motion.span
              className="marker-stroke absolute inset-0"
              initial={reduce ? false : { scaleX: 0 }}
              animate={{ scaleX: 1 }}
              style={{ originX: 0 }}
              transition={{ duration: 0.5, ease: 'easeOut' }}
              aria-hidden
            />
            <span className="relative font-display text-6xl font-extrabold text-marker-ink sm:text-7xl">
              +<CountUp to={gained} /> XP
            </span>
          </span>
        </div>
        <dl className="mx-auto mt-6 flex max-w-md flex-wrap justify-center gap-x-6 gap-y-1 text-sm text-ink-soft">
          <div>
            <dt className="inline">Acertos inéditos: </dt>
            <dd className="inline font-bold text-ink">{result.xpQuestions}</dd>
          </div>
          {result.xpPerfectBonus > 0 && (
            <div>
              <dt className="inline">Bônus de gabarito: </dt>
              <dd className="inline font-bold text-ink">{result.xpPerfectBonus}</dd>
            </div>
          )}
          {result.xpRewards > 0 && (
            <div>
              <dt className="inline">Recompensas: </dt>
              <dd className="inline font-bold text-ink">{result.xpRewards}</dd>
            </div>
          )}
        </dl>
        {result.practice ? (
          <p className="mt-4 text-ink-soft">Foi um treino: não vale XP, mas as questões que você errou entram na sua revisão.</p>
        ) : (
          gained === 0 && (
            <p className="mt-4 text-ink-soft">Estas questões você já tinha acertado antes, então não valem XP de novo.</p>
          )
        )}
        {levelUp && (
          <p className="mt-6 inline-block rounded-full bg-lumen px-5 py-2 font-display text-xl font-bold text-lumen-ink">
            Você subiu para o nível {result.levelAfter}
          </p>
        )}
      </section>

      {(result.achievements.length > 0 || result.challengeCompleted) && (
        <section aria-labelledby="new-ach">
          <h2 id="new-ach" className="mb-3 text-xl font-semibold">
            Desbloqueado agora
          </h2>
          <ul className="grid gap-3 sm:grid-cols-2">
            {result.challengeCompleted && (
              <li className="panel flex items-center gap-3 border-marker">
                <AchievementIcon name="trophy" className="size-8 text-lumen" />
                <span className="font-bold">Desafio da semana concluído</span>
              </li>
            )}
            {result.achievements.map((a, i) => (
              <motion.li
                key={a.code}
                className="panel flex items-center gap-3"
                initial={reduce ? false : { opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: 0.9 + i * 0.15 }}
              >
                <span className="grid size-12 place-items-center rounded-2xl bg-marker text-marker-ink">
                  <AchievementIcon name={a.icon} className="size-6" />
                </span>
                <span>
                  <span className="block font-bold">{a.title}</span>
                  <span className="text-sm text-ink-soft">+{a.xp} XP</span>
                </span>
              </motion.li>
            ))}
          </ul>
        </section>
      )}

      <div className="flex flex-wrap gap-2">
        {onRetry && (
          <button className="btn-primary" onClick={onRetry}>
            Refazer quiz
          </button>
        )}
        {result.lessonId ? (
          <Link to={`/aulas/${result.lessonId}`} className="btn-ghost">
            Voltar para a aula
          </Link>
        ) : (
          <Link to="/" className="btn-primary">
            Voltar ao início
          </Link>
        )}
      </div>

      <section aria-labelledby="correction">
        <h2 id="correction" className="mb-3 text-xl font-semibold">
          Correção
        </h2>
        <FeedbackList items={result.feedback} />
      </section>
    </div>
  )
}
