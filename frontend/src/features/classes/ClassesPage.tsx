import { Copy, Trophy, UserMinus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { toast } from 'sonner'
import { Empty, ErrorState, Loading, PageTitle } from '@/components/ui'
import { api, ApiError, path } from '@/lib/api'
import { formatDay, plural } from '@/lib/format'
import { useClassAssignments, useClasses, useClassMembers, useMe, useSave } from '@/lib/queries'
import type { ClassView } from '@/lib/types'

/** Professor cria turmas e divulga o código; aluno entra com o código. O ranking da turma fica no Ranking. */
export function ClassesPage() {
  const me = useMe()
  const classes = useClasses()
  const staff = me.data?.role !== 'STUDENT'

  return (
    <div className="space-y-6">
      <PageTitle>Turmas</PageTitle>
      {/* no computador: turmas à esquerda, formulário fixo à direita (a tela inteira trabalha) */}
      <div className="grid items-start gap-6 lg:grid-cols-[1fr_20rem]">
        <div className="lg:order-2 lg:sticky lg:top-8">{staff ? <CreateForm /> : <JoinForm />}</div>
        <div className="min-w-0">
          {classes.isPending ? (
            <Loading />
          ) : classes.isError ? (
            <ErrorState error={classes.error} onRetry={() => classes.refetch()} />
          ) : classes.data.length === 0 ? (
            <Empty>
              {staff
                ? 'Crie uma turma e passe o código para os alunos entrarem.'
                : 'Peça o código da turma ao professor para comparar seu XP com o dos colegas.'}
            </Empty>
          ) : (
            <ul className="space-y-4">
              {classes.data.map((c) => (
                <ClassCard key={c.id} c={c} myId={me.data?.id} />
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  )
}

function CreateForm() {
  const [name, setName] = useState('')
  const create = useSave((body: { name: string }) => api<ClassView>('/classes', { method: 'POST', body }))
  return (
    <form
      className="panel flex flex-wrap items-end gap-3"
      onSubmit={(e) => {
        e.preventDefault()
        create.mutate({ name }, { onSuccess: (c) => (setName(''), toast.success(`Turma criada. Código: ${c.code}`)) })
      }}
    >
      <div className="min-w-56 flex-1">
        <label htmlFor="class-name" className="label">
          Nome da turma
        </label>
        <input
          id="class-name"
          className="field"
          maxLength={120}
          placeholder="Ex.: 9º ano A"
          value={name}
          onChange={(e) => setName(e.target.value)}
        />
      </div>
      <button className="btn-primary" disabled={create.isPending || !name.trim()}>
        Criar turma
      </button>
      {create.error instanceof ApiError && (
        <p role="alert" className="w-full text-wrong">
          {create.error.message}
        </p>
      )}
    </form>
  )
}

function JoinForm() {
  const [code, setCode] = useState('')
  const join = useSave((body: { code: string }) => api<ClassView>('/classes/join', { method: 'POST', body }))
  return (
    <form
      className="panel flex flex-wrap items-end gap-3"
      onSubmit={(e) => {
        e.preventDefault()
        join.mutate({ code }, { onSuccess: (c) => (setCode(''), toast.success(`Você entrou na turma ${c.name}`)) })
      }}
    >
      <div className="min-w-48 flex-1">
        <label htmlFor="class-code" className="label">
          Código da turma
        </label>
        <input
          id="class-code"
          className="field font-display text-lg uppercase tracking-[0.2em]"
          maxLength={8}
          autoComplete="off"
          aria-describedby={join.error ? 'class-code-erro' : undefined}
          value={code}
          onChange={(e) => setCode(e.target.value)}
        />
      </div>
      <button className="btn-primary" disabled={join.isPending || !code.trim()}>
        Entrar na turma
      </button>
      {join.error instanceof ApiError && (
        <p id="class-code-erro" role="alert" className="w-full text-wrong">
          {join.error.message}
        </p>
      )}
    </form>
  )
}

function ClassCard({ c, myId }: { c: ClassView; myId?: string }) {
  const [open, setOpen] = useState(false)
  const remove = useSave(() => api<void>(path`/classes/${c.id}`, { method: 'DELETE' }))
  const leave = useSave(() => api<void>(path`/classes/${c.id}/members/${myId}`, { method: 'DELETE' }))

  return (
    <li className="panel space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-xl font-semibold">{c.name}</h2>
          <p className="text-sm text-ink-soft">
            Prof. {c.teacherName}, {plural(c.members, 'aluno', 'alunos')}
          </p>
        </div>
        {c.code && (
          <div className="sm:text-end">
            <p className="text-sm text-ink-soft">Código para entrar</p>
            <p className="flex items-center gap-2">
              <span className="font-display text-2xl font-bold tracking-[0.2em]">{c.code}</span>
              <button
                className="btn-ghost px-2 py-1"
                aria-label={`Copiar código ${c.code}`}
                onClick={() => navigator.clipboard.writeText(c.code!).then(() => toast.success('Código copiado'))}
              >
                <Copy className="size-4" aria-hidden />
              </button>
            </p>
          </div>
        )}
      </div>

      <div className="flex flex-wrap gap-2">
        <Link to={`/ranking?turma=${c.id}`} className="btn-ghost">
          <Trophy className="size-4" aria-hidden /> Ranking da turma
        </Link>
        {c.canManage ? (
          <>
            <button className="btn-ghost" aria-expanded={open} onClick={() => setOpen((o) => !o)}>
              {open ? 'Esconder alunos' : 'Ver alunos'}
            </button>
            <button
              className="btn-danger"
              disabled={remove.isPending}
              onClick={() =>
                window.confirm(`Apagar a turma "${c.name}"? Os alunos saem dela, mas não perdem XP.`) && remove.mutate(undefined)
              }
            >
              Apagar turma
            </button>
          </>
        ) : (
          <button
            className="btn-ghost"
            disabled={leave.isPending}
            onClick={() => window.confirm(`Sair da turma "${c.name}"?`) && leave.mutate(undefined)}
          >
            Sair da turma
          </button>
        )}
      </div>
      {c.canManage && <Assignments classId={c.id} />}
      {open && <Members classId={c.id} />}
    </li>
  )
}

/** Tarefas da turma: barra de quem já fez (≥ 70%) e a lista de quem falta. */
function Assignments({ classId }: { classId: string }) {
  const list = useClassAssignments(classId)
  const remove = useSave((id: string) => api<void>(path`/classes/assignments/${id}`, { method: 'DELETE' }))
  const [today] = useState(() => new Date().toISOString().slice(0, 10)) // hooks antes de qualquer return
  if (!list.data?.length) {
    return (
      <p className="text-sm text-ink-soft">
        Sem tarefas. Abra uma aula e use <strong>Passar como tarefa</strong>.
      </p>
    )
  }
  return (
    <section aria-label="Tarefas da turma" className="space-y-3 border-t border-line pt-4">
      <h3 className="font-semibold">Tarefas</h3>
      <ul className="space-y-3">
        {list.data.map((a) => (
          <li key={a.id}>
            <div className="flex flex-wrap items-baseline justify-between gap-2">
              <Link to={`/aulas/${a.lessonId}`} className="font-bold hover:text-lumen">
                {a.lessonTitle}
              </Link>
              <span className={`text-sm ${a.dueOn < today ? 'text-wrong' : 'text-ink-soft'}`}>
                Prazo {formatDay(a.dueOn)}, {a.done} de {a.members} fizeram
              </span>
            </div>
            <div className="mt-1 h-2 rounded-full bg-sunken" aria-hidden>
              <div className="h-full rounded-full bg-chart" style={{ width: `${a.members ? (100 * a.done) / a.members : 0}%` }} />
            </div>
            <div className="mt-1 flex flex-wrap items-center justify-between gap-2 text-sm">
              <span className="text-ink-soft">{a.pending.length ? `Falta: ${a.pending.join(', ')}` : 'Todos fizeram.'}</span>
              <button
                className="text-ink-soft underline underline-offset-4 hover:text-wrong"
                onClick={() => window.confirm(`Tirar a tarefa "${a.lessonTitle}"?`) && remove.mutate(a.id)}
              >
                Tirar tarefa
              </button>
            </div>
          </li>
        ))}
      </ul>
    </section>
  )
}

function Members({ classId }: { classId: string }) {
  const members = useClassMembers(classId)
  const kick = useSave((studentId: string) => api<void>(path`/classes/${classId}/members/${studentId}`, { method: 'DELETE' }))
  if (members.isPending) return <Loading />
  if (members.isError) return <ErrorState error={members.error} />
  if (members.data.length === 0) return <p className="text-ink-soft">Ninguém entrou ainda. Passe o código para a turma.</p>
  return (
    <ul className="divide-y divide-line border-t border-line">
      {members.data.map((m) => (
        <li key={m.id} className="flex items-center gap-3 py-2">
          <span className="flex-1">
            <span className="block font-bold">{m.name}</span>
            <span className="text-sm text-ink-soft">{m.email}</span>
          </span>
          <button
            className="btn-ghost px-2 py-1"
            aria-label={`Tirar ${m.name} da turma`}
            disabled={kick.isPending}
            onClick={() => window.confirm(`Tirar ${m.name} da turma?`) && kick.mutate(m.id)}
          >
            <UserMinus className="size-4" aria-hidden />
          </button>
        </li>
      ))}
    </ul>
  )
}
