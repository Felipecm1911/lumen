import { Link, useParams } from 'react-router'
import { ErrorState, Loading } from '@/components/ui'
import { formatDateTime } from '@/lib/format'
import { useReview } from '@/lib/queries'
import { FeedbackList } from './FeedbackList'

export function ReviewPage() {
  const { id } = useParams()
  const review = useReview(id)
  if (review.isPending) return <Loading />
  if (review.isError) return <ErrorState error={review.error} />
  const r = review.data
  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <Link to={r.lessonId ? `/aulas/${r.lessonId}` : '/'} className="text-sm text-ink-soft hover:text-ink">
        ← {r.lessonTitle}
      </Link>
      <div>
        <h1 className="text-3xl font-bold">
          {r.correct} de {r.total} certas ({r.percent}%)
        </h1>
        <p className="mt-1 text-ink-soft">
          Enviado em {formatDateTime(r.submittedAt)}. Valeu {r.xp} XP.
        </p>
      </div>
      <FeedbackList items={r.feedback} />
    </div>
  )
}
