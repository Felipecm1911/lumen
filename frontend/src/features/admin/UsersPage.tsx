import { useState } from 'react'
import { toast } from 'sonner'
import { ErrorState, Loading, PageTitle } from '@/components/ui'
import { api, ApiError, path } from '@/lib/api'
import { formatDateTime, roleLabel } from '@/lib/format'
import { useAudit, useMe, useSave, useUsers } from '@/lib/queries'
import type { Role } from '@/lib/types'

export function UsersPage() {
  const users = useUsers()
  const me = useMe()
  const update = useSave((v: { id: string; role: Role; active: boolean }) =>
    api(path`/admin/users/${v.id}`, { method: 'PATCH', body: { role: v.role, active: v.active } }),
  )
  const change = (v: { id: string; role: Role; active: boolean }) =>
    update.mutate(v, {
      onSuccess: () => toast.success('Usuário atualizado. As sessões dele foram encerradas.'),
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível atualizar.'),
    })

  const [search, setSearch] = useState('')

  if (users.isPending) return <Loading />
  if (users.isError) return <ErrorState error={users.error} />
  const term = search.trim().toLocaleLowerCase('pt-BR')
  const shown = term
    ? users.data.filter((u) => u.name.toLocaleLowerCase('pt-BR').includes(term) || u.email.includes(term))
    : users.data

  return (
    <div className="space-y-6">
      <PageTitle>Usuários</PageTitle>
      <p className="max-w-[68ch] text-ink-soft">
        Novos cadastros entram como aluno. Promova professores aqui; a mudança encerra as sessões abertas da pessoa.
      </p>
      <div className="flex flex-wrap items-center gap-3">
        <label htmlFor="user-search" className="sr-only">
          Buscar usuário
        </label>
        <input
          id="user-search"
          type="search"
          className="field max-w-sm"
          placeholder="Buscar por nome ou e-mail"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <span className="text-sm text-ink-soft" aria-live="polite">
          {shown.length} de {users.data.length}
        </span>
      </div>
      <div className="panel overflow-x-auto p-0">
        <table className="w-full min-w-[40rem] text-left">
          <thead className="text-sm text-ink-soft">
            <tr>
              <th className="px-5 py-3 font-bold">Nome</th>
              <th className="px-5 py-3 font-bold">Perfil</th>
              <th className="px-5 py-3 font-bold">Situação</th>
              <th className="px-5 py-3 font-bold">Desde</th>
            </tr>
          </thead>
          <tbody>
            {shown.map((u) => {
              const self = u.id === me.data?.id
              return (
                <tr key={u.id} className="border-t border-line">
                  <td className="px-5 py-3">
                    <span className="block font-bold">{u.name}</span>
                    <span className="text-sm text-ink-soft">{u.email}</span>
                  </td>
                  <td className="px-5 py-3">
                    <label className="sr-only" htmlFor={`role-${u.id}`}>
                      Perfil de {u.name}
                    </label>
                    <select
                      id={`role-${u.id}`}
                      className="field py-1.5"
                      value={u.role}
                      disabled={self || update.isPending}
                      onChange={(e) => change({ id: u.id, role: e.target.value as Role, active: u.active })}
                    >
                      {(Object.keys(roleLabel) as Role[]).map((r) => (
                        <option key={r} value={r}>
                          {roleLabel[r]}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td className="px-5 py-3">
                    <label className="flex items-center gap-2">
                      <input
                        type="checkbox"
                        className="size-4 accent-[var(--lumen)]"
                        checked={u.active}
                        disabled={self || update.isPending}
                        onChange={(e) => change({ id: u.id, role: u.role, active: e.target.checked })}
                      />
                      {u.active ? 'Ativo' : 'Desativado'}
                    </label>
                  </td>
                  <td className="px-5 py-3 text-sm">{formatDateTime(u.createdAt)}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
      <AuditLog />
    </div>
  )
}

const actionLabel: Record<string, string> = {
  ROLE_CHANGED: 'mudou o perfil de',
  ACTIVATED: 'reativou',
  DEACTIVATED: 'desativou',
}

/** Quem mudou o quê na administração: as 100 alterações mais recentes. */
function AuditLog() {
  const audit = useAudit()
  return (
    <section aria-labelledby="audit-title" className="space-y-3">
      <h2 id="audit-title" className="text-xl font-semibold">
        Histórico de alterações
      </h2>
      {audit.isPending ? (
        <Loading />
      ) : audit.isError ? (
        <ErrorState error={audit.error} />
      ) : audit.data.length === 0 ? (
        <p className="text-ink-soft">Nenhuma alteração de perfil ou acesso ainda.</p>
      ) : (
        <ol className="panel divide-y divide-line p-0">
          {audit.data.map((e) => (
            <li key={e.id} className="flex flex-wrap items-baseline justify-between gap-2 px-5 py-3">
              <span>
                <strong>{e.actorName}</strong> {actionLabel[e.action] ?? e.action}{' '}
                <strong>{e.targetName ?? 'conta removida'}</strong>
                {e.details && (
                  <span className="text-ink-soft">
                    {' '}
                    ({e.details.replace('STUDENT', 'Aluno').replace('TEACHER', 'Professor').replace('ADMIN', 'Admin')})
                  </span>
                )}
              </span>
              <span className="text-sm text-ink-soft">{formatDateTime(e.at)}</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}
