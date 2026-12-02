import { zodResolver } from '@hookform/resolvers/zod'
import { Target } from 'lucide-react'
import { motion, useReducedMotion } from 'motion/react'
import { useForm } from 'react-hook-form'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { z } from 'zod'
import { Logo, ThemeToggle } from '@/app/AppLayout'
import { FieldError } from '@/components/ui'
import { ApiError } from '@/lib/api'
import { useAuthMutation, useMe } from '@/lib/queries'

const loginSchema = z.object({
  email: z.string().trim().min(1, 'Informe o e-mail'),
  password: z.string().min(1, 'Informe a senha'),
})

const signupSchema = z.object({
  name: z.string().trim().min(1, 'Informe seu nome').max(120),
  email: z.email('E-mail inválido').max(254),
  password: z.string().min(8, 'A senha precisa ter pelo menos 8 caracteres').max(72),
})

type Form = { name?: string; email: string; password: string }

const demos = [
  { label: 'Aluno', email: 'aluno@lumen.test' },
  { label: 'Professor', email: 'professor@lumen.test' },
  { label: 'Admin', email: 'admin@lumen.test' },
]

/**
 * Um pedaço da tela de resultado, montado com os mesmos estilos do app: mostra o que o aluno ganha ao
 * terminar um quiz. A barra de XP enche uma vez ao abrir (sem movimento para quem pediu menos animação).
 */
function ResultPreview() {
  const reduce = useReducedMotion()
  return (
    <div data-ui aria-hidden className="mt-10 max-w-md rounded-2xl bg-surface p-5 text-ink">
      <div className="flex items-baseline justify-between gap-3">
        <p className="font-display text-xl font-bold">Organelas</p>
        <p className="text-sm text-ink-soft">Biologia</p>
      </div>
      <p className="mt-1 text-ink-soft">3 de 3 certas. Gabarito!</p>
      <div className="mt-4 flex items-center gap-3">
        <div className="h-3 flex-1 overflow-hidden rounded-full bg-sunken">
          <motion.div
            className="marker-stroke h-full origin-left"
            initial={reduce ? false : { scaleX: 0.35 }}
            animate={{ scaleX: 0.82 }}
            transition={{ duration: 1.1, delay: 0.4, ease: [0.22, 1, 0.36, 1] }}
          />
        </div>
        <span className="font-display text-lg font-bold tabular-nums">+80 XP</span>
      </div>
      <div className="mt-4 flex items-center gap-3 rounded-xl bg-sunken px-3 py-2">
        <span className="grid size-9 place-items-center rounded-lg bg-marker text-marker-ink">
          <Target className="size-5" />
        </span>
        <span>
          <span className="block font-bold">Conquista: Gabaritou</span>
          <span className="text-sm text-ink-soft">Acerte 100% de um quiz</span>
        </span>
      </div>
    </div>
  )
}

export function AuthPage({ mode }: { mode: 'login' | 'signup' }) {
  const me = useMe()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const auth = useAuthMutation(mode)
  const signup = mode === 'signup'
  const form = useForm<Form>({ resolver: zodResolver(signup ? signupSchema : loginSchema) as never })
  const { errors } = form.formState

  if (me.data) return <Navigate to={from} replace />

  const submit = form.handleSubmit((values) =>
    auth.mutate(values as Record<string, string>, {
      onSuccess: () => navigate(from, { replace: true }),
      onError: (e) => {
        if (e instanceof ApiError) {
          for (const [field, message] of Object.entries(e.fieldErrors)) form.setError(field as keyof Form, { message })
        }
      },
    }),
  )

  const input = (name: keyof Form, label: string, type: string, autoComplete: string) => (
    <div>
      <label htmlFor={name} className="label">
        {label}
      </label>
      <input
        id={name}
        type={type}
        autoComplete={autoComplete}
        className="field"
        aria-invalid={!!errors[name]}
        aria-describedby={errors[name] ? `${name}-erro` : undefined}
        {...form.register(name)}
      />
      <FieldError id={`${name}-erro`} message={errors[name]?.message} />
    </div>
  )

  return (
    <div className="grid min-h-dvh lg:grid-cols-[1.1fr_1fr]">
      <section className="relative hidden overflow-hidden bg-lumen p-12 text-lumen-ink lg:flex lg:flex-col lg:justify-between">
        <span className="text-lumen-ink">
          <Logo />
        </span>
        <div>
          <p className="max-w-md font-display text-5xl font-bold leading-[1.05]">
            Estude um pouco todo dia. Veja o quanto você{' '}
            <span className="relative inline-block">
              <span className="marker-stroke absolute inset-x-[-4px] bottom-1 top-[45%] -z-0" aria-hidden />
              <span className="relative text-marker-ink">avançou</span>
            </span>
            .
          </p>
          <p className="mt-6 max-w-sm text-lg">Aulas curtas, quizzes com correção na hora, XP, níveis e conquistas.</p>
          <ResultPreview />
        </div>
        <p className="text-sm">Para alunos, professores e escolas.</p>
      </section>

      <section className="flex flex-col px-5 py-8 sm:px-12">
        <div className="flex items-center justify-between lg:justify-end">
          <span className="lg:hidden">
            <Logo />
          </span>
          <ThemeToggle />
        </div>
        <div className="mx-auto my-auto w-full max-w-sm py-10">
          <h1 className="text-3xl font-bold">{signup ? 'Crie sua conta' : 'Entrar'}</h1>
          <p className="mt-2 text-ink-soft">{signup ? 'Contas novas começam como aluno.' : 'Que bom ver você de novo.'}</p>

          <form onSubmit={submit} noValidate className="mt-8 space-y-4">
            {signup && input('name', 'Nome', 'text', 'name')}
            {input('email', 'E-mail', 'email', 'email')}
            {input('password', 'Senha', 'password', signup ? 'new-password' : 'current-password')}
            {!signup && (
              <p className="-mt-2 text-end text-sm">
                <Link to="/esqueci-senha" className="text-lumen underline-offset-4 hover:underline">
                  Esqueci minha senha
                </Link>
              </p>
            )}
            {auth.isError && !(auth.error instanceof ApiError && Object.keys(auth.error.fieldErrors).length) && (
              <p role="alert" className="rounded-xl bg-wrong-soft px-3 py-2 text-wrong">
                {auth.error instanceof ApiError ? auth.error.message : 'Não foi possível falar com o servidor.'}
              </p>
            )}
            <button type="submit" className="btn-primary w-full" disabled={auth.isPending}>
              {auth.isPending ? 'Aguarde…' : signup ? 'Criar conta' : 'Entrar'}
            </button>
          </form>

          <p className="mt-6 text-center text-ink-soft">
            {signup ? 'Já tem conta? ' : 'Ainda não tem conta? '}
            <Link to={signup ? '/entrar' : '/cadastro'} className="font-bold text-lumen underline-offset-4 hover:underline">
              {signup ? 'Entrar' : 'Criar conta'}
            </Link>
          </p>

          {!signup && (
            <div className="mt-10 rounded-2xl border border-dashed border-line p-4">
              <p className="text-sm text-ink-soft">Contas de demonstração (senha demo1234):</p>
              <div className="mt-3 flex flex-wrap gap-2">
                {demos.map((d) => (
                  <button
                    key={d.email}
                    type="button"
                    className="btn-ghost px-3 py-1.5 text-sm"
                    onClick={() => {
                      form.setValue('email', d.email)
                      form.setValue('password', 'demo1234')
                    }}
                  >
                    {d.label}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </section>
    </div>
  )
}
