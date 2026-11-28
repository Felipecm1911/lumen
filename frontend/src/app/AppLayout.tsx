import { BookOpen, Gauge, LogOut, Moon, School, Settings, Sun, Trophy, Users, Award } from 'lucide-react'
import { useState } from 'react'
import { Navigate, NavLink, Outlet, useLocation } from 'react-router'
import { Loading, ErrorState } from '@/components/ui'
import { applyTheme, currentTheme, type Theme } from '@/app/theme'
import { roleLabel } from '@/lib/format'
import { useLogout, useMe } from '@/lib/queries'
import type { Role } from '@/lib/types'

/** inBottomBar: false tira o item da barra do celular (no máximo 5 lá; Preferências vai para o topo). */
type Item = { to: string; label: string; icon: typeof Gauge; roles: Role[]; inBottomBar?: false }

const items: Item[] = [
  { to: '/', label: 'Início', icon: Gauge, roles: ['STUDENT'] },
  { to: '/disciplinas', label: 'Disciplinas', icon: BookOpen, roles: ['STUDENT', 'TEACHER', 'ADMIN'] },
  { to: '/conquistas', label: 'Conquistas', icon: Award, roles: ['STUDENT'] },
  { to: '/ranking', label: 'Ranking', icon: Trophy, roles: ['STUDENT', 'TEACHER', 'ADMIN'] },
  { to: '/turmas', label: 'Turmas', icon: School, roles: ['STUDENT', 'TEACHER', 'ADMIN'] },
  { to: '/usuarios', label: 'Usuários', icon: Users, roles: ['ADMIN'] },
  { to: '/configuracoes', label: 'Preferências', icon: Settings, roles: ['STUDENT'], inBottomBar: false },
]

export function Logo() {
  return (
    <span className="flex items-center gap-2 font-display text-2xl font-bold">
      <svg viewBox="0 0 32 32" className="size-8" aria-hidden>
        <rect width="32" height="32" rx="8" fill="var(--lumen)" />
        <path
          d="M9 22 L16 8 L23 22"
          stroke="var(--marker)"
          strokeWidth="4"
          fill="none"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
      Lumen
    </span>
  )
}

export function ThemeToggle() {
  const [theme, setTheme] = useState<Theme>(currentTheme)
  const next = theme === 'dark' ? 'light' : 'dark'
  return (
    <button
      className="btn-ghost px-3"
      aria-label={next === 'dark' ? 'Usar tema escuro' : 'Usar tema claro'}
      onClick={() => {
        applyTheme(next, true)
        setTheme(next)
      }}
    >
      {theme === 'dark' ? <Sun className="size-5" aria-hidden /> : <Moon className="size-5" aria-hidden />}
    </button>
  )
}

export function AppLayout() {
  const me = useMe()
  const logout = useLogout()
  const location = useLocation()

  if (me.isPending) return <Loading />
  if (me.isError) return <ErrorState error={me.error} onRetry={() => me.refetch()} />
  if (!me.data) return <Navigate to="/entrar" replace state={{ from: location.pathname }} />

  const role = me.data.role
  // professor e admin começam pelas disciplinas
  if (location.pathname === '/' && role !== 'STUDENT') return <Navigate to="/disciplinas" replace />
  const nav = items.filter((i) => i.roles.includes(role))

  return (
    <div className="min-h-dvh md:grid md:grid-cols-[15rem_1fr]">
      <a href="#conteudo" className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-4 focus:z-50 btn-primary">
        Pular para o conteúdo
      </a>
      <aside className="hidden border-r border-line bg-surface md:flex md:flex-col md:gap-6 md:p-5">
        <Logo />
        <nav aria-label="Principal" className="flex flex-col gap-1">
          {nav.map((i) => (
            <NavLink
              key={i.to}
              to={i.to}
              end={i.to === '/'}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-xl px-3 py-2.5 font-bold transition-colors ${
                  isActive ? 'bg-lumen-soft text-lumen' : 'text-ink-soft hover:bg-sunken hover:text-ink'
                }`
              }
            >
              <i.icon className="size-5" aria-hidden />
              {i.label}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto space-y-3">
          <div>
            <p className="font-bold">{me.data.name}</p>
            <p className="text-sm text-ink-soft">{roleLabel[role]}</p>
          </div>
          <div className="flex gap-2">
            <ThemeToggle />
            <button className="btn-ghost flex-1" onClick={() => logout.mutate()}>
              <LogOut className="size-4" aria-hidden /> Sair
            </button>
          </div>
        </div>
      </aside>

      <header className="flex items-center justify-between border-b border-line bg-surface px-4 py-3 md:hidden">
        <Logo />
        <div className="flex gap-2">
          {role === 'STUDENT' && (
            <NavLink to="/configuracoes" className="btn-ghost px-3" aria-label="Preferências">
              <Settings className="size-5" aria-hidden />
            </NavLink>
          )}
          <ThemeToggle />
          <button className="btn-ghost px-3" aria-label="Sair" onClick={() => logout.mutate()}>
            <LogOut className="size-5" aria-hidden />
          </button>
        </div>
      </header>

      <main id="conteudo" className="mx-auto w-full max-w-6xl px-4 pb-28 pt-6 sm:px-8 md:pb-12 md:pt-10">
        <Outlet />
      </main>

      <nav
        aria-label="Principal"
        className="fixed inset-x-0 bottom-0 z-40 flex justify-around border-t border-line bg-surface pb-[env(safe-area-inset-bottom)] md:hidden"
      >
        {nav
          .filter((i) => i.inBottomBar !== false)
          .map((i) => (
            <NavLink
              key={i.to}
              to={i.to}
              end={i.to === '/'}
              className={({ isActive }) =>
                `flex min-w-0 flex-1 flex-col items-center gap-0.5 py-2 text-xs font-bold ${isActive ? 'text-lumen' : 'text-ink-soft'}`
              }
            >
              <i.icon className="size-5" aria-hidden />
              <span className="truncate">{i.label}</span>
            </NavLink>
          ))}
      </nav>
    </div>
  )
}

/** Barra rotas por perfil: o servidor também barra, isto só evita telas vazias. */
export function RequireRole({ roles, children }: { roles: Role[]; children: React.ReactNode }) {
  const me = useMe()
  if (!me.data) return null
  if (!roles.includes(me.data.role)) return <Navigate to="/disciplinas" replace />
  return <>{children}</>
}
