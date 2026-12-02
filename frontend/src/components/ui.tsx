import {
  CircleAlert,
  Flame,
  Footprints,
  LoaderCircle,
  Medal,
  Star,
  Swords,
  Target,
  Trophy,
  Zap,
  type LucideIcon,
} from 'lucide-react'
import { motion, useReducedMotion } from 'motion/react'
import type { ReactNode } from 'react'
import { ApiError } from '@/lib/api'
import { difficultyLabel, parseLesson } from '@/lib/format'
import type { Difficulty } from '@/lib/types'

export function Loading({ label = 'Carregando' }: { label?: string }) {
  return (
    <div role="status" className="flex items-center gap-2 py-10 text-ink-soft">
      <LoaderCircle className="size-5 animate-spin" aria-hidden />
      {label}…
    </div>
  )
}

export function ErrorState({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const message = error instanceof ApiError ? error.message : 'Não foi possível carregar. Verifique sua conexão.'
  return (
    <div role="alert" className="panel flex flex-wrap items-center gap-3 border-wrong/40">
      <CircleAlert className="size-5 text-wrong" aria-hidden />
      <p className="flex-1">{message}</p>
      {onRetry && (
        <button className="btn-ghost" onClick={onRetry}>
          Tentar de novo
        </button>
      )}
    </div>
  )
}

export function Empty({ children, action }: { children: ReactNode; action?: ReactNode }) {
  return (
    <div className="rounded-2xl border border-dashed border-line p-8 text-center text-ink-soft">
      <p>{children}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}

export function PageTitle({ children, aside }: { children: ReactNode; aside?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-3">
      <h1 className="text-3xl font-bold sm:text-4xl">{children}</h1>
      {aside}
    </div>
  )
}

/** Barra de progresso desenhada como um traço de marca-texto. */
export function MarkerBar({ value, label, animate = true }: { value: number; label: string; animate?: boolean }) {
  const reduce = useReducedMotion()
  const pct = Math.round(value * 100)
  return (
    <div
      role="progressbar"
      aria-label={label}
      aria-valuenow={pct}
      aria-valuemin={0}
      aria-valuemax={100}
      className="relative h-4 w-full overflow-hidden rounded-full bg-sunken"
    >
      <motion.div
        className="marker-stroke absolute inset-y-0 left-0"
        initial={{ width: animate && !reduce ? 0 : `${pct}%` }}
        animate={{ width: `${Math.max(pct, 3)}%` }}
        transition={{ duration: reduce ? 0 : 0.9, ease: [0.22, 1, 0.36, 1] }}
      />
    </div>
  )
}

const difficultyStyle: Record<Difficulty, string> = {
  EASY: 'bg-right-soft',
  MEDIUM: 'bg-lumen-soft',
  HARD: 'bg-wrong-soft',
}

export function DifficultyTag({ value }: { value: Difficulty }) {
  return (
    <span className={`rounded-full px-2.5 py-0.5 text-sm font-bold text-ink ${difficultyStyle[value]}`}>
      {difficultyLabel[value]}
    </span>
  )
}

const icons: Record<string, LucideIcon> = {
  footprints: Footprints,
  target: Target,
  flame: Flame,
  zap: Zap,
  medal: Medal,
  star: Star,
  trophy: Trophy,
  swords: Swords,
}

export function AchievementIcon({ name, className }: { name: string; className?: string }) {
  const Icon = icons[name] ?? Star
  return <Icon className={className} aria-hidden />
}

/** Bolinha com a cor da disciplina. */
export function SubjectDot({ color }: { color: string }) {
  return <span className="inline-block size-3 shrink-0 rounded-full" style={{ background: color }} aria-hidden />
}

export function LessonContent({ markdown }: { markdown: string }) {
  return (
    <div className="prose-lesson">
      {parseLesson(markdown).map((block, i) => {
        const render = (parts: (typeof block.parts)[number]) =>
          parts.map((p, j) =>
            p.kind === 'strong' ? <strong key={j}>{p.text}</strong> : p.kind === 'code' ? <code key={j}>{p.text}</code> : p.text,
          )
        if (block.kind === 'h2') return <h2 key={i}>{render(block.parts[0])}</h2>
        if (block.kind === 'img') {
          const alt = block.parts[0][0]?.text ?? ''
          return (
            <figure key={i} className="my-6">
              <img
                src={block.src}
                alt={alt}
                loading="lazy"
                className="max-h-[28rem] w-full rounded-2xl bg-sunken object-contain"
              />
              {alt && <figcaption className="mt-2 text-sm text-ink-soft">{alt}</figcaption>}
            </figure>
          )
        }
        if (block.kind === 'ul')
          return (
            <ul key={i}>
              {block.parts.map((item, j) => (
                <li key={j}>{render(item)}</li>
              ))}
            </ul>
          )
        return <p key={i}>{render(block.parts[0])}</p>
      })}
    </div>
  )
}

/** Mensagem de erro de campo, ligada ao input por aria-describedby. */
export function FieldError({ id, message }: { id: string; message?: string }) {
  if (!message) return null
  return (
    <p id={id} className="mt-1 text-sm text-wrong">
      {message}
    </p>
  )
}
