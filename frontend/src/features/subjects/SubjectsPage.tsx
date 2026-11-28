import { Plus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { toast } from 'sonner'
import { Empty, ErrorState, Loading, PageTitle } from '@/components/ui'
import { api } from '@/lib/api'
import { plural } from '@/lib/format'
import { useMe, useSave, useSubjects } from '@/lib/queries'
import type { SubjectDetail } from '@/lib/types'
import { SubjectForm, type SubjectValues } from './SubjectForm'

export function SubjectsPage() {
  const me = useMe()
  const subjects = useSubjects()
  const navigate = useNavigate()
  const [creating, setCreating] = useState(false)
  const create = useSave((v: SubjectValues) => api<SubjectDetail>('/subjects', { method: 'POST', body: v }))
  const staff = me.data?.role !== 'STUDENT'

  return (
    <>
      <PageTitle
        aside={
          staff &&
          !creating && (
            <button className="btn-primary" onClick={() => setCreating(true)}>
              <Plus className="size-5" aria-hidden /> Nova disciplina
            </button>
          )
        }
      >
        Disciplinas
      </PageTitle>

      {creating && (
        <div className="mb-6">
          <SubjectForm
            submitLabel="Criar disciplina"
            pending={create.isPending}
            error={create.error}
            onCancel={() => setCreating(false)}
            onSubmit={(v) =>
              create.mutate(v, {
                onSuccess: (s) => {
                  toast.success('Disciplina criada')
                  navigate(`/disciplinas/${s.id}`)
                },
              })
            }
          />
        </div>
      )}

      {subjects.isPending ? (
        <Loading />
      ) : subjects.isError ? (
        <ErrorState error={subjects.error} onRetry={() => subjects.refetch()} />
      ) : subjects.data.length === 0 ? (
        <Empty>{staff ? 'Crie a primeira disciplina para começar.' : 'Ainda não há disciplinas publicadas.'}</Empty>
      ) : (
        <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {subjects.data.map((s) => {
            const done = s.lessonCount ? s.completedLessons / s.lessonCount : 0
            return (
              <li key={s.id}>
                <Link
                  to={`/disciplinas/${s.id}`}
                  className="group flex h-full flex-col rounded-2xl border border-line bg-surface p-5 transition-colors hover:border-[color:var(--c)]"
                  style={{ '--c': s.color } as React.CSSProperties}
                >
                  <span className="mb-4 block h-1.5 w-12 rounded-full" style={{ background: s.color }} aria-hidden />
                  <h2 className="text-xl font-semibold group-hover:underline">{s.name}</h2>
                  <p className="mt-1 flex-1 text-ink-soft">{s.description}</p>
                  {!s.published && <p className="mt-3 text-sm font-bold text-wrong">Rascunho, alunos ainda não veem</p>}
                  <div className="mt-4">
                    <div className="h-2 rounded-full bg-sunken" aria-hidden>
                      <div className="h-full rounded-full" style={{ width: `${done * 100}%`, background: s.color }} />
                    </div>
                    <p className="mt-1.5 text-sm text-ink-soft">
                      {s.completedLessons} de {plural(s.lessonCount, 'aula concluída', 'aulas concluídas')}
                    </p>
                  </div>
                </Link>
              </li>
            )
          })}
        </ul>
      )}
    </>
  )
}
