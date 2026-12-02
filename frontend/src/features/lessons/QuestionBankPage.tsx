import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { Check, Pencil, Plus, Sparkles, Trash2, X } from 'lucide-react'
import { useState } from 'react'
import { useFieldArray, useForm } from 'react-hook-form'
import { Link, useParams } from 'react-router'
import { toast } from 'sonner'
import { DifficultyTag, Empty, ErrorState, FieldError, Loading, PageTitle } from '@/components/ui'
import { api, ApiError, path } from '@/lib/api'
import { difficultyLabel } from '@/lib/format'
import { useFeatures, useLesson, useQuestions, useSave } from '@/lib/queries'
import type { QuestionDraft, QuestionView } from '@/lib/types'
import { questionSchema, type QuestionValues } from './questionSchema'

const empty: QuestionValues = {
  statement: '',
  difficulty: 'EASY',
  kind: 'CHOICE',
  explanation: '',
  hint: '',
  options: [
    { text: '', correct: true },
    { text: '', correct: false },
    { text: '', correct: false },
  ],
}

function QuestionForm({
  initial,
  onSave,
  onCancel,
  pending,
  error,
}: {
  initial: QuestionValues
  onSave: (v: QuestionValues) => void
  onCancel: () => void
  pending: boolean
  error: unknown
}) {
  const form = useForm<QuestionValues>({ resolver: zodResolver(questionSchema), defaultValues: initial })
  const options = useFieldArray({ control: form.control, name: 'options' })
  const { errors } = form.formState
  const correctIndex = form.watch('options').findIndex((o) => o.correct)
  const isText = form.watch('kind') === 'TEXT'
  const optionsError = errors.options?.message ?? errors.options?.root?.message

  return (
    <form onSubmit={form.handleSubmit(onSave)} noValidate className="panel space-y-4">
      <div>
        <label htmlFor="q-statement" className="label">
          Enunciado
        </label>
        <textarea
          id="q-statement"
          rows={2}
          className="field"
          aria-invalid={!!errors.statement}
          aria-describedby="q-statement-erro"
          {...form.register('statement')}
        />
        <FieldError id="q-statement-erro" message={errors.statement?.message} />
      </div>

      <fieldset>
        <legend className="label">Dificuldade</legend>
        <div className="flex flex-wrap gap-2">
          {(['EASY', 'MEDIUM', 'HARD'] as const).map((d) => (
            <label
              key={d}
              className="flex cursor-pointer items-center gap-2 rounded-xl border border-line px-3 py-2 has-[:checked]:border-lumen has-[:checked]:bg-lumen-soft"
            >
              <input type="radio" value={d} className="accent-[var(--lumen)]" {...form.register('difficulty')} />
              {difficultyLabel[d]}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset>
        <legend className="label">Tipo</legend>
        <div className="flex flex-wrap gap-2">
          {(
            [
              ['CHOICE', 'Múltipla escolha'],
              ['TEXT', 'Completar a lacuna'],
            ] as const
          ).map(([k, label]) => (
            <label
              key={k}
              className="flex cursor-pointer items-center gap-2 rounded-xl border border-line px-3 py-2 has-[:checked]:border-lumen has-[:checked]:bg-lumen-soft"
            >
              <input type="radio" value={k} className="accent-[var(--lumen)]" {...form.register('kind')} />
              {label}
            </label>
          ))}
        </div>
      </fieldset>

      <fieldset aria-describedby={optionsError ? 'q-options-erro' : undefined}>
        <legend className="label">
          {isText
            ? 'Respostas aceitas (qualquer uma vale; maiúsculas e acentos não importam)'
            : 'Alternativas (marque a correta)'}
        </legend>
        <div className="space-y-2">
          {options.fields.map((field, i) => (
            <div key={field.id} className="flex items-center gap-2">
              {!isText && (
                <input
                  type="radio"
                  name="correct"
                  aria-label={`Alternativa ${i + 1} é a correta`}
                  className="size-5 accent-[var(--right)]"
                  checked={correctIndex === i}
                  onChange={() =>
                    options.fields.forEach((_, j) =>
                      form.setValue(`options.${j}.correct`, j === i, { shouldValidate: form.formState.isSubmitted }),
                    )
                  }
                />
              )}
              <input
                className="field"
                aria-label={isText ? `Resposta aceita ${i + 1}` : `Texto da alternativa ${i + 1}`}
                aria-invalid={!!errors.options?.[i]?.text}
                {...form.register(`options.${i}.text`)}
              />
              <button
                type="button"
                className="btn-ghost px-2.5"
                aria-label={isText ? `Remover resposta ${i + 1}` : `Remover alternativa ${i + 1}`}
                disabled={options.fields.length <= (isText ? 1 : 2)}
                onClick={() => options.remove(i)}
              >
                <X className="size-4" aria-hidden />
              </button>
            </div>
          ))}
        </div>
        <FieldError id="q-options-erro" message={optionsError ?? errors.options?.find?.((o) => o?.text)?.text?.message} />
        {options.fields.length < 6 && (
          <button type="button" className="btn-ghost mt-2" onClick={() => options.append({ text: '', correct: isText })}>
            <Plus className="size-4" aria-hidden /> {isText ? 'Outra resposta aceita' : 'Alternativa'}
          </button>
        )}
      </fieldset>

      <div>
        <label htmlFor="q-hint" className="label">
          Dica (opcional; quem usar ganha metade do XP)
        </label>
        <input
          id="q-hint"
          className="field"
          maxLength={300}
          aria-invalid={!!errors.hint}
          aria-describedby="q-hint-erro"
          {...form.register('hint')}
        />
        <FieldError id="q-hint-erro" message={errors.hint?.message} />
      </div>

      <div>
        <label htmlFor="q-explanation" className="label">
          Explicação (mostrada depois da resposta)
        </label>
        <textarea id="q-explanation" rows={2} className="field" {...form.register('explanation')} />
      </div>

      {error instanceof ApiError && (
        <p role="alert" className="text-wrong">
          {error.message}
        </p>
      )}
      <div className="flex gap-2">
        <button className="btn-primary" disabled={pending}>
          Salvar questão
        </button>
        <button type="button" className="btn-ghost" onClick={onCancel}>
          Cancelar
        </button>
      </div>
    </form>
  )
}

function QuestionCard({ q, onEdit }: { q: QuestionView; onEdit: () => void }) {
  const archive = useSave(() => api(path`/questions/${q.id}`, { method: 'DELETE' }))
  return (
    <li className="panel">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <p className="flex-1 font-bold">{q.statement}</p>
        <DifficultyTag value={q.difficulty} />
      </div>
      {q.kind === 'TEXT' ? (
        <p className="mt-3">
          <span className="text-ink-soft">Lacuna. Respostas aceitas: </span>
          <strong>{q.options.map((o) => o.text).join(', ')}</strong>
        </p>
      ) : (
        <ul className="mt-3 space-y-1">
          {q.options.map((o) => (
            <li key={o.id} className={`flex items-center gap-2 ${o.correct ? 'font-bold text-right' : 'text-ink-soft'}`}>
              {o.correct ? <Check className="size-4" aria-hidden /> : <span className="size-4" aria-hidden />}
              {o.text}
              {o.correct && <span className="sr-only">(correta)</span>}
            </li>
          ))}
        </ul>
      )}
      {q.hint && (
        <p className="mt-3 text-sm">
          <strong>Dica:</strong> {q.hint}
        </p>
      )}
      {q.explanation && <p className="mt-3 text-sm text-ink-soft">{q.explanation}</p>}
      <div className="mt-4 flex gap-2">
        <button className="btn-ghost px-3 py-1.5" onClick={onEdit}>
          <Pencil className="size-4" aria-hidden /> Editar
        </button>
        <button
          className="btn-danger px-3 py-1.5"
          onClick={() =>
            window.confirm('Remover esta questão dos quizzes? O histórico dos alunos é mantido.') &&
            archive.mutate(undefined, { onSuccess: () => toast.success('Questão removida') })
          }
        >
          <Trash2 className="size-4" aria-hidden /> Remover
        </button>
      </div>
    </li>
  )
}

const trueFalse: QuestionValues = {
  statement: '',
  difficulty: 'EASY',
  kind: 'CHOICE',
  explanation: '',
  hint: '',
  options: [
    { text: 'Verdadeiro', correct: true },
    { text: 'Falso', correct: false },
  ],
}

/** Rascunhos da IA: o professor revisa cada um no formulário normal antes de salvar. */
function Suggestions({
  drafts,
  onReview,
  onDiscard,
}: {
  drafts: QuestionDraft[]
  onReview: (i: number) => void
  onDiscard: (i: number) => void
}) {
  return (
    <section aria-labelledby="ai-title" className="panel space-y-4 border-lumen/40">
      <h2 id="ai-title" className="flex items-center gap-2 text-xl font-semibold">
        <Sparkles className="size-5 text-lumen" aria-hidden /> Sugestões da IA
      </h2>
      <p className="text-sm text-ink-soft">
        Rascunhos feitos a partir do texto desta aula. Confira o conteúdo antes de adicionar: nada entra no quiz sem você salvar.
      </p>
      <ol className="space-y-3">
        {drafts.map((d, i) => (
          <li key={`${i}-${d.statement}`} className="rounded-xl border border-line p-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <p className="flex-1 font-bold">{d.statement}</p>
              <DifficultyTag value={d.difficulty} />
            </div>
            <ul className="mt-2 space-y-1 text-sm">
              {d.options.map((o) => (
                <li key={o.text} className={o.correct ? 'font-bold' : 'text-ink-soft'}>
                  {o.correct ? '✓ ' : '· '}
                  {o.text}
                  {o.correct && <span className="sr-only">(correta)</span>}
                </li>
              ))}
            </ul>
            <div className="mt-3 flex gap-2">
              <button className="btn-primary px-3 py-1.5" onClick={() => onReview(i)}>
                Revisar e adicionar
              </button>
              <button className="btn-ghost px-3 py-1.5" onClick={() => onDiscard(i)}>
                Descartar
              </button>
            </div>
          </li>
        ))}
      </ol>
    </section>
  )
}

export function QuestionBankPage() {
  const { id } = useParams()
  const lesson = useLesson(id)
  const questions = useQuestions(id)
  const features = useFeatures()
  const [editing, setEditing] = useState<string | 'new' | null>(null)
  const [newInitial, setNewInitial] = useState<QuestionValues>(empty)
  const [drafts, setDrafts] = useState<QuestionDraft[]>([])
  const [reviewing, setReviewing] = useState<number | null>(null)
  const create = useSave((v: QuestionValues) => api(path`/lessons/${id}/questions`, { method: 'POST', body: v }))
  const update = useSave((v: QuestionValues & { id: string }) => api(path`/questions/${v.id}`, { method: 'PUT', body: v }))
  // sem invalidar nada: sugestões não mudam dados no servidor
  const suggest = useMutation({
    mutationFn: () => api<QuestionDraft[]>(path`/lessons/${id}/questions/suggestions` + '?count=5', { method: 'POST' }),
    onSuccess: (list) =>
      list.length
        ? (setDrafts(list), toast.success(`${list.length} sugestões prontas para revisar`))
        : toast.info('A IA não trouxe sugestões válidas. Tente de novo.'),
    onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível gerar sugestões.'),
  })

  if (lesson.isPending || questions.isPending) return <Loading />
  if (lesson.isError) return <ErrorState error={lesson.error} />
  if (questions.isError) return <ErrorState error={questions.error} />

  const startNew = (initial: QuestionValues, fromDraft: number | null = null) => {
    setNewInitial(initial)
    setReviewing(fromDraft)
    setEditing('new')
  }
  const dropDraft = (i: number) => setDrafts((ds) => ds.filter((_, j) => j !== i))

  return (
    <div className="space-y-6">
      <Link to={`/aulas/${id}`} className="text-sm text-ink-soft hover:text-ink">
        ← {lesson.data.title}
      </Link>
      <PageTitle
        aside={
          editing !== 'new' && (
            <div className="flex flex-wrap gap-2">
              {features.data?.aiQuestions && (
                <button className="btn-ghost" disabled={suggest.isPending} onClick={() => suggest.mutate()}>
                  <Sparkles className="size-5" aria-hidden /> {suggest.isPending ? 'Gerando sugestões…' : 'Sugerir com IA'}
                </button>
              )}
              <button className="btn-ghost" onClick={() => startNew(trueFalse)}>
                Verdadeiro ou falso
              </button>
              <button className="btn-primary" onClick={() => startNew(empty)}>
                <Plus className="size-5" aria-hidden /> Nova questão
              </button>
            </div>
          )
        }
      >
        Banco de questões
      </PageTitle>

      {editing === 'new' && (
        <QuestionForm
          key={JSON.stringify(newInitial)}
          initial={newInitial}
          pending={create.isPending}
          error={create.error}
          onCancel={() => setEditing(null)}
          onSave={(v) =>
            create.mutate(v, {
              onSuccess: () => {
                toast.success('Questão criada')
                if (reviewing !== null) dropDraft(reviewing)
                setEditing(null)
              },
            })
          }
        />
      )}

      {drafts.length > 0 && editing !== 'new' && (
        <Suggestions
          drafts={drafts}
          onReview={(i) => startNew({ ...drafts[i], kind: 'CHOICE', hint: '', explanation: drafts[i].explanation ?? '' }, i)}
          onDiscard={dropDraft}
        />
      )}

      {questions.data.length === 0 && editing !== 'new' ? (
        <Empty>Sem questões ainda. Crie a primeira para liberar o quiz desta aula.</Empty>
      ) : (
        <ul className="space-y-4">
          {questions.data.map((q) =>
            editing === q.id ? (
              <li key={q.id}>
                <QuestionForm
                  initial={{
                    statement: q.statement,
                    difficulty: q.difficulty,
                    kind: q.kind,
                    hint: q.hint,
                    explanation: q.explanation,
                    options: q.options.map(({ text, correct }) => ({ text, correct })),
                  }}
                  pending={update.isPending}
                  error={update.error}
                  onCancel={() => setEditing(null)}
                  onSave={(v) =>
                    update.mutate({ ...v, id: q.id }, { onSuccess: () => (toast.success('Questão salva'), setEditing(null)) })
                  }
                />
              </li>
            ) : (
              <QuestionCard key={q.id} q={q} onEdit={() => setEditing(q.id)} />
            ),
          )}
        </ul>
      )}
    </div>
  )
}
