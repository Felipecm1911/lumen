import { CalendarCheck, ImagePlus, ListChecks, Pencil, Play, Trash2 } from 'lucide-react'
import { ChallengeForm } from '@/features/duel/Duels'
import { useRef, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { toast } from 'sonner'
import { ErrorState, LessonContent, Loading } from '@/components/ui'
import { api, ApiError, path } from '@/lib/api'
import { formatDateTime, plural } from '@/lib/format'
import { useClasses, useHistory, useLesson, useMe, useSave } from '@/lib/queries'
import type { LessonDetail } from '@/lib/types'

function LessonEditor({ lesson, onDone }: { lesson: LessonDetail; onDone: () => void }) {
  const [title, setTitle] = useState(lesson.title)
  const [content, setContent] = useState(lesson.content)
  const save = useSave(() =>
    api(path`/lessons/${lesson.id}`, { method: 'PUT', body: { title, content, position: lesson.position } }),
  )
  const textarea = useRef<HTMLTextAreaElement>(null)
  const [uploading, setUploading] = useState(false)
  // envia a imagem e põe a linha ![...](/api/files/id) onde está o cursor; o professor troca a descrição
  const insertImage = async (file: File) => {
    const form = new FormData()
    form.append('file', file)
    setUploading(true)
    try {
      const { url } = await api<{ url: string }>('/files', { method: 'POST', form })
      const at = textarea.current?.selectionStart ?? content.length
      const line = `\n\n![Descreva a imagem para quem não enxerga](${url})\n\n`
      setContent((c) => c.slice(0, at) + line + c.slice(at))
      toast.success('Imagem inserida. Troque a descrição pelo que ela mostra.')
    } catch (e) {
      toast.error(e instanceof ApiError ? e.message : 'Não foi possível enviar a imagem.')
    } finally {
      setUploading(false)
    }
  }
  return (
    <form
      className="panel space-y-4"
      onSubmit={(e) => {
        e.preventDefault()
        save.mutate(undefined, { onSuccess: () => (toast.success('Aula salva'), onDone()) })
      }}
    >
      <div>
        <label htmlFor="l-title" className="label">
          Título
        </label>
        <input id="l-title" className="field" required maxLength={160} value={title} onChange={(e) => setTitle(e.target.value)} />
      </div>
      <div>
        <label htmlFor="l-content" className="label">
          Conteúdo
        </label>
        <p id="l-content-help" className="mb-2 text-sm text-ink-soft">
          Use "## " para títulos, "- " para listas, **negrito** e `código`. Imagens: PNG, JPEG, WebP ou GIF de até 2 MB.
        </p>
        <label className="btn-ghost mb-2 cursor-pointer has-[:focus-visible]:outline has-[:focus-visible]:outline-3 has-[:focus-visible]:outline-lumen">
          <ImagePlus className="size-4" aria-hidden /> {uploading ? 'Enviando imagem…' : 'Inserir imagem'}
          <input
            type="file"
            accept="image/png,image/jpeg,image/webp,image/gif"
            className="sr-only"
            disabled={uploading}
            onChange={(e) => {
              const f = e.target.files?.[0]
              e.target.value = ''
              if (f) void insertImage(f)
            }}
          />
        </label>
        <textarea
          ref={textarea}
          id="l-content"
          aria-describedby="l-content-help"
          rows={14}
          maxLength={50000}
          className="field font-mono text-sm"
          value={content}
          onChange={(e) => setContent(e.target.value)}
        />
      </div>
      {save.error instanceof ApiError && (
        <p role="alert" className="text-wrong">
          {save.error.message}
        </p>
      )}
      <div className="flex gap-2">
        <button className="btn-primary" disabled={save.isPending}>
          Salvar aula
        </button>
        <button type="button" className="btn-ghost" onClick={onDone}>
          Cancelar
        </button>
      </div>
    </form>
  )
}

/** Professor passa a aula como tarefa para uma das suas turmas, com prazo (o padrão é daqui a uma semana). */
function AssignForm({ lessonId }: { lessonId: string }) {
  const classes = useClasses()
  // datas calculadas uma vez, ao abrir o formulário
  const [today] = useState(() => new Date().toISOString().slice(0, 10))
  const [classId, setClassId] = useState('')
  const [dueOn, setDueOn] = useState(() => new Date(Date.now() + 7 * 864e5).toISOString().slice(0, 10))
  const assign = useSave((b: { classId: string; dueOn: string }) =>
    api(path`/classes/${b.classId}/assignments`, { method: 'POST', body: { lessonId, dueOn: b.dueOn } }),
  )
  const mine = (classes.data ?? []).filter((c) => c.canManage)
  if (!mine.length) return null
  const chosen = classId || mine[0].id

  return (
    <form
      className="panel space-y-3"
      onSubmit={(e) => {
        e.preventDefault()
        assign.mutate(
          { classId: chosen, dueOn },
          {
            onSuccess: () => toast.success('Tarefa passada para a turma'),
            onError: (err) => toast.error(err instanceof ApiError ? err.message : 'Não foi possível passar a tarefa.'),
          },
        )
      }}
    >
      <h2 className="flex items-center gap-2 font-semibold">
        <CalendarCheck className="size-5 text-lumen" aria-hidden /> Passar como tarefa
      </h2>
      <div>
        <label htmlFor="assign-class" className="label">
          Turma
        </label>
        <select id="assign-class" className="field" value={chosen} onChange={(e) => setClassId(e.target.value)}>
          {mine.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </div>
      <div>
        <label htmlFor="assign-due" className="label">
          Prazo
        </label>
        <input
          id="assign-due"
          type="date"
          className="field"
          min={today}
          value={dueOn}
          onChange={(e) => setDueOn(e.target.value)}
        />
      </div>
      <button className="btn-primary w-full" disabled={assign.isPending || !dueOn}>
        Passar tarefa
      </button>
    </form>
  )
}

export function LessonPage() {
  const { id } = useParams()
  const [params, setParams] = useSearchParams()
  const me = useMe()
  const lesson = useLesson(id)
  const student = me.data?.role === 'STUDENT'
  const history = useHistory(student ? id : undefined)
  const navigate = useNavigate()
  const remove = useSave(() => api(path`/lessons/${id}`, { method: 'DELETE' }))
  const editing = params.get('editar') === '1'

  if (lesson.isPending) return <Loading />
  if (lesson.isError) return <ErrorState error={lesson.error} />
  const l = lesson.data
  const attempts = student ? (history.data ?? []).filter((h) => h.lessonId === l.id) : []

  return (
    <div className="space-y-6">
      <Link to={`/disciplinas/${l.subjectId}`} className="text-sm text-ink-soft hover:text-ink">
        ← {l.subjectName}
      </Link>

      {editing ? (
        <LessonEditor lesson={l} onDone={() => setParams({})} />
      ) : (
        <div className="grid gap-8 lg:grid-cols-[1fr_18rem]">
          <article>
            <h1 className="border-l-8 pl-5 text-4xl font-bold" style={{ borderColor: l.subjectColor }}>
              {l.title}
            </h1>
            <div className="mt-4 text-lg">
              {l.content.trim() ? (
                <LessonContent markdown={l.content} />
              ) : (
                <p className="text-ink-soft">Esta aula ainda não tem texto.</p>
              )}
            </div>
          </article>

          <aside className="space-y-4 lg:sticky lg:top-8 lg:self-start">
            {student && (
              <div className="panel">
                <h2 className="text-xl font-semibold">Quiz da aula</h2>
                <p className="mt-1 text-ink-soft">
                  {l.questionCount === 0
                    ? 'Ainda sem questões.'
                    : `${plural(l.questionCount, 'questão', 'questões')}. Cada acerto inédito vale XP.`}
                </p>
                {l.bestPercent !== null && (
                  <p className="mt-2">
                    Seu melhor: <strong>{l.bestPercent}%</strong>
                  </p>
                )}
                <button
                  className="btn-primary mt-4 w-full"
                  disabled={l.questionCount === 0}
                  onClick={() => navigate(`/aulas/${l.id}/quiz`)}
                >
                  <Play className="size-5" aria-hidden />
                  {l.bestPercent === null ? 'Começar quiz' : 'Refazer quiz'}
                </button>
                {l.questionCount > 0 && (
                  <Link to={`/aulas/${l.id}/quiz?treino=1`} className="btn-ghost mt-2 w-full">
                    Treinar sem valer XP
                  </Link>
                )}
              </div>
            )}
            {student && attempts.length > 0 && (
              <div className="panel">
                <h2 className="font-semibold">Suas tentativas</h2>
                <ul className="mt-2 divide-y divide-line">
                  {attempts.map((a) => (
                    <li key={a.attemptId}>
                      <Link to={`/tentativas/${a.attemptId}`} className="flex justify-between gap-2 py-2 hover:text-lumen">
                        <span className="text-sm">{formatDateTime(a.submittedAt)}</span>
                        <span className="font-bold tabular-nums">
                          {a.correct}/{a.total}
                        </span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </div>
            )}
            {student && l.questionCount > 0 && <ChallengeForm lessonId={l.id} />}
            {!student && <AssignForm lessonId={l.id} />}
            {l.canEdit && (
              <div className="panel space-y-2">
                <Link to={`/aulas/${l.id}/questoes`} className="btn-primary w-full">
                  <ListChecks className="size-5" aria-hidden /> Banco de questões ({l.questionCount})
                </Link>
                <button className="btn-ghost w-full" onClick={() => setParams({ editar: '1' })}>
                  <Pencil className="size-4" aria-hidden /> Editar aula
                </button>
                <button
                  className="btn-danger w-full"
                  onClick={() =>
                    window.confirm(`Excluir a aula "${l.title}"?`) &&
                    remove.mutate(undefined, {
                      onSuccess: () => navigate(`/disciplinas/${l.subjectId}`),
                      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível excluir.'),
                    })
                  }
                >
                  <Trash2 className="size-4" aria-hidden /> Excluir aula
                </button>
              </div>
            )}
          </aside>
        </div>
      )}
    </div>
  )
}
