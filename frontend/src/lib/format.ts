import type { Difficulty, Role } from './types'

export const difficultyLabel: Record<Difficulty, string> = { EASY: 'Fácil', MEDIUM: 'Média', HARD: 'Difícil' }
export const roleLabel: Record<Role, string> = { STUDENT: 'Aluno', TEACHER: 'Professor', ADMIN: 'Administrador' }

/** Fração do nível atual já percorrida, de 0 a 1. */
export function levelProgress(xp: number, start: number, next: number): number {
  if (next <= start) return 1
  return Math.min(1, Math.max(0, (xp - start) / (next - start)))
}

const dateFmt = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
export const formatDateTime = (iso: string) => dateFmt.format(new Date(iso))

const dayFmt = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', timeZone: 'UTC' })
/** "2026-11-27" → "27/11" (a data já vem no fuso do servidor; UTC evita deslocar o dia). */
export const formatDay = (isoDate: string) => dayFmt.format(new Date(`${isoDate}T00:00:00Z`))

export const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

/** Markdown mínimo das aulas: ## títulos, listas com "- ", **negrito** e `código`. Sem HTML: tudo vira texto. */
export type Block = { kind: 'h2' | 'p' | 'ul'; parts: Inline[][] }
export type Inline = { kind: 'text' | 'strong' | 'code'; text: string }

export function parseLesson(md: string): Block[] {
  const blocks: Block[] = []
  let list: Inline[][] | null = null
  let para: string[] = []
  const flushPara = () => {
    if (para.length) blocks.push({ kind: 'p', parts: [inline(para.join(' '))] })
    para = []
  }
  for (const raw of md.split('\n')) {
    const line = raw.trim()
    if (line.startsWith('- ')) {
      flushPara()
      if (!list) blocks.push({ kind: 'ul', parts: (list = []) })
      list.push(inline(line.slice(2)))
      continue
    }
    list = null
    if (line.startsWith('## ')) {
      flushPara()
      blocks.push({ kind: 'h2', parts: [inline(line.slice(3))] })
    } else if (line === '') {
      flushPara()
    } else {
      para.push(line)
    }
  }
  flushPara()
  return blocks
}

function inline(text: string): Inline[] {
  const out: Inline[] = []
  const re = /\*\*(.+?)\*\*|`(.+?)`/g
  let last = 0
  for (const m of text.matchAll(re)) {
    if (m.index > last) out.push({ kind: 'text', text: text.slice(last, m.index) })
    out.push(m[1] !== undefined ? { kind: 'strong', text: m[1] } : { kind: 'code', text: m[2] })
    last = m.index + m[0].length
  }
  if (last < text.length) out.push({ kind: 'text', text: text.slice(last) })
  return out
}
