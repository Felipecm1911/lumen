import { BarChart3, Check, Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { Empty, ErrorState, Loading } from '@/components/ui'
import { api, ApiError, path } from '@/lib/api'
import { plural } from '@/lib/format'
import { useSave, useSubject } from '@/lib/queries'
import type { LessonDetail, ModuleView, SubjectDetail } from '@/lib/types'
import { SubjectForm, type SubjectValues } from './SubjectForm'

/** Campo de texto único para criar/renomear módulos e aulas sem sair da página. */
function InlineText({
  label,
  initial = '',
  submitLabel,
  onSubmit,
  onCancel,
}: {
  label: string
  initial?: string
  submitLabel: string
  onSubmit: (v: string) => void
  onCancel: () => void
}) {
  const [value, setValue] = useState(initial)
  const id = `inline-${label.replace(/\s/g, '-')}`
  return (
    <form
      className="flex flex-wrap items-end gap-2"
      onSubmit={(e) => {
        e.preventDefault()
        if (value.trim()) onSubmit(value.trim())
      }}
    >
      <div className="min-w-48 flex-1">
        <label htmlFor={id} className="sr-only">
          {label}
        </label>
        <input
          id={id}
          className="field"
          placeholder={label}
          value={value}
          maxLength={160}
          onChange={(e) => setValue(e.target.value)}
          autoFocus
        />
      </div>
      <button className="btn-primary" type="submit">
        {submitLabel}
      </button>
      <button className="btn-ghost" type="button" onClick={onCancel}>
        Cancelar
      </button>
    </form>
  )
}

function confirmDelete(what: string) {
  return window.confirm(`Excluir ${what}? Esta ação não pode ser desfeita.`)
}

const errorToast = (e: unknown) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível concluir.')

function ModuleBlock({ module, canEdit, color }: { module: ModuleView; canEdit: boolean; color: string }) {
  const [renaming, setRenaming] = useState(false)
  const [adding, setAdding] = useState(false)
  const navigate = useNavigate()
  const rename = useSave((title: string) =>
    api(path`/modules/${module.id}`, { method: 'PUT', body: { title, position: module.position } }),
  )
  const remove = useSave(() => api(path`/modules/${module.id}`, { method: 'DELETE' }))
  const addLesson = useSave((title: string) =>
    api<LessonDetail>(path`/modules/${module.id}/lessons`, {
      method: 'POST',
      body: { title, content: '', position: module.lessons.length },
    }),
  )

  return (
    <section className="panel" aria-labelledby={`mod-${module.id}`}>
      <div className="flex flex-wrap items-center justify-between gap-2">
        {renaming ? (
          <InlineText
            label="Nome do módulo"
            initial={module.title}
            submitLabel="Salvar"
            onCancel={() => setRenaming(false)}
            onSubmit={(t) => rename.mutate(t, { onSuccess: () => setRenaming(false), onError: errorToast })}
          />
        ) : (
          <h2 id={`mod-${module.id}`} className="text-xl font-semibold">
            {module.title}
          </h2>
        )}
        {canEdit && !renaming && (
          <div className="flex gap-1">
            <button className="btn-ghost px-2.5 py-1.5" aria-label={`Renomear ${module.title}`} onClick={() => setRenaming(true)}>
              <Pencil className="size-4" aria-hidden />
            </button>
            <button
              className="btn-danger px-2.5 py-1.5"
              aria-label={`Excluir ${module.title}`}
              onClick={() =>
                confirmDelete(`o módulo "${module.title}" e suas aulas`) && remove.mutate(undefined, { onError: errorToast })
              }
            >
              <Trash2 className="size-4" aria-hidden />
            </button>
          </div>
        )}
      </div>

      {module.lessons.length === 0 ? (
        <p className="mt-3 text-ink-soft">Nenhuma aula neste módulo.</p>
      ) : (
        <ol className="mt-3 divide-y divide-line">
          {module.lessons.map((l, i) => {
            const passed = (l.bestPercent ?? 0) >= 70
            return (
              <li key={l.id}>
                <Link to={`/aulas/${l.id}`} className="flex items-center gap-4 py-3 hover:text-lumen">
                  <span
                    className="grid size-9 shrink-0 place-items-center rounded-full border-2 font-bold"
                    // fundo translúcido + ícone na cor do texto: legível com qualquer cor que o professor escolher
                    style={
                      passed
                        ? { background: `color-mix(in srgb, ${color} 30%, transparent)`, borderColor: color }
                        : { borderColor: 'var(--line)' }
                    }
                    aria-hidden
                  >
                    {passed ? <Check className="size-5" /> : i + 1}
                  </span>
                  <span className="flex-1">
                    <span className="block font-bold">{l.title}</span>
                    <span className="text-sm text-ink-soft">
                      {plural(l.questionCount, 'questão', 'questões')}
                      {l.bestPercent !== null && `, melhor resultado ${l.bestPercent}%`}
                    </span>
                  </span>
                  {passed && <span className="sr-only">Concluída</span>}
                </Link>
              </li>
            )
          })}
        </ol>
      )}

      {canEdit &&
        (adding ? (
          <div className="mt-3">
            <InlineText
              label="Título da aula"
              submitLabel="Criar aula"
              onCancel={() => setAdding(false)}
              onSubmit={(t) =>
                addLesson.mutate(t, { onSuccess: (l) => navigate(`/aulas/${l.id}?editar=1`), onError: errorToast })
              }
            />
          </div>
        ) : (
          <button className="btn-ghost mt-3" onClick={() => setAdding(true)}>
            <Plus className="size-4" aria-hidden /> Aula
          </button>
        ))}
    </section>
  )
}

export function SubjectPage() {
  const { id } = useParams()
  const subject = useSubject(id)
  const navigate = useNavigate()
  const [editing, setEditing] = useState(false)
  const [addingModule, setAddingModule] = useState(false)
  const update = useSave((v: SubjectValues) => api<SubjectDetail>(path`/subjects/${id}`, { method: 'PUT', body: v }))
  const remove = useSave(() => api(path`/subjects/${id}`, { method: 'DELETE' }))
  const addModule = useSave((title: string) =>
    api(path`/subjects/${id}/modules`, { method: 'POST', body: { title, position: subject.data?.modules.length ?? 0 } }),
  )

  if (subject.isPending) return <Loading />
  if (subject.isError) return <ErrorState error={subject.error} />
  const s = subject.data

  return (
    <div className="space-y-6">
      <Link to="/disciplinas" className="text-sm text-ink-soft hover:text-ink">
        ← Disciplinas
      </Link>

      {editing ? (
        <SubjectForm
          initial={{ name: s.name, description: s.description, color: s.color, published: s.published }}
          submitLabel="Salvar"
          pending={update.isPending}
          error={update.error}
          onCancel={() => setEditing(false)}
          onSubmit={(v) => update.mutate(v, { onSuccess: () => (setEditing(false), toast.success('Disciplina salva')) })}
        />
      ) : (
        <header className="border-l-8 pl-5" style={{ borderColor: s.color }}>
          <h1 className="text-4xl font-bold">{s.name}</h1>
          {s.description && <p className="mt-2 max-w-[68ch] text-lg text-ink-soft">{s.description}</p>}
          {!s.published && <p className="mt-2 font-bold text-wrong">Rascunho: alunos ainda não veem esta disciplina.</p>}
          {s.canEdit && (
            <div className="mt-4 flex flex-wrap gap-2">
              <button className="btn-ghost" onClick={() => setEditing(true)}>
                <Pencil className="size-4" aria-hidden /> Editar
              </button>
              <Link to={`/disciplinas/${s.id}/turma`} className="btn-ghost">
                <BarChart3 className="size-4" aria-hidden /> Painel da turma
              </Link>
              <button
                className="btn-danger"
                onClick={() =>
                  confirmDelete(`a disciplina "${s.name}"`) &&
                  remove.mutate(undefined, {
                    onSuccess: () => (toast.success('Disciplina excluída'), navigate('/disciplinas')),
                    onError: errorToast,
                  })
                }
              >
                <Trash2 className="size-4" aria-hidden /> Excluir
              </button>
            </div>
          )}
        </header>
      )}

      {s.modules.length === 0 && !s.canEdit && <Empty>Esta disciplina ainda não tem aulas.</Empty>}
      {s.modules.map((m) => (
        <ModuleBlock key={m.id} module={m} canEdit={s.canEdit} color={s.color} />
      ))}

      {s.canEdit &&
        (addingModule ? (
          <InlineText
            label="Nome do módulo"
            submitLabel="Criar módulo"
            onCancel={() => setAddingModule(false)}
            onSubmit={(t) => addModule.mutate(t, { onSuccess: () => setAddingModule(false), onError: errorToast })}
          />
        ) : (
          <button className="btn-primary" onClick={() => setAddingModule(true)}>
            <Plus className="size-5" aria-hidden /> Módulo
          </button>
        ))}
    </div>
  )
}
