import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { ErrorState, Loading } from '@/components/ui'
import { ApiError, api, path } from '@/lib/api'
import type { AttemptView, QuizResult } from '@/lib/types'
import { QuizPlayer } from './QuizPlayer'
import { ResultView } from './ResultView'

/** Quiz de uma aula, ou (review) a revisão do dia com as questões vencidas de várias aulas. */
export function QuizPage({ review = false }: { review?: boolean }) {
  const { id } = useParams()
  const qc = useQueryClient()
  const [round, setRound] = useState(0)
  const exitTo = review ? '/' : `/aulas/${id}`
  // a tentativa é aberta no servidor; a query (e não um efeito) evita abrir duas no StrictMode
  const attempt = useQuery({
    queryKey: ['quiz-start', review ? 'review' : id, round],
    queryFn: () => api<AttemptView>(review ? '/review/attempts' : path`/lessons/${id}/attempts`, { method: 'POST' }),
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  })
  const submit = useMutation({
    mutationFn: (answers: Record<string, string>) =>
      api<QuizResult>(path`/attempts/${attempt.data!.attemptId}/submit`, { method: 'POST', body: { answers } }),
    onSuccess: () => {
      for (const key of [['progress'], ['dashboard'], ['ranking'], ['subjects'], ['lessons'], ['attempts']]) {
        qc.invalidateQueries({ queryKey: key })
      }
    },
  })

  if (attempt.isPending) return <Loading label="Preparando o quiz" />
  if (attempt.isError) {
    return (
      <div className="space-y-4">
        <ErrorState error={attempt.error} />
        <Link to={exitTo} className="btn-ghost">
          {review ? 'Voltar ao início' : 'Voltar para a aula'}
        </Link>
      </div>
    )
  }
  const restart = () => {
    submit.reset()
    setRound((r) => r + 1)
  }
  // revisão não se refaz no mesmo dia: o que errou volta amanhã
  if (submit.data) return <ResultView result={submit.data} onRetry={review ? undefined : restart} />

  return (
    <div>
      <Link to={exitTo} className="text-sm text-ink-soft hover:text-ink">
        ← Sair do quiz
      </Link>
      <h1 className="mb-8 mt-2 text-center text-xl font-semibold text-ink-soft">{attempt.data.lessonTitle}</h1>
      <QuizPlayer attempt={attempt.data} onSubmit={(a) => submit.mutate(a)} submitting={submit.isPending} />
      {submit.isError && (
        <div className="mx-auto mt-6 max-w-2xl">
          {/* 409: o professor mudou o quiz; 404: a tentativa aberta expirou. Só uma tentativa nova resolve */}
          <ErrorState
            error={submit.error}
            onRetry={submit.error instanceof ApiError && [404, 409].includes(submit.error.status) ? restart : undefined}
          />
        </div>
      )}
    </div>
  )
}
