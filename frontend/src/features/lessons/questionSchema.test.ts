import { describe, expect, it } from 'vitest'
import { questionSchema } from './questionSchema'

const base = {
  statement: 'Quanto é 2 + 2?',
  difficulty: 'EASY' as const,
  kind: 'CHOICE' as const,
  explanation: '',
  hint: '',
  options: [
    { text: '3', correct: false },
    { text: '4', correct: true },
  ],
}

describe('questionSchema', () => {
  it('aceita uma questão válida', () => {
    expect(questionSchema.safeParse(base).success).toBe(true)
  })

  it('exige exatamente uma correta', () => {
    const none = { ...base, options: base.options.map((o) => ({ ...o, correct: false })) }
    const two = { ...base, options: base.options.map((o) => ({ ...o, correct: true })) }
    expect(questionSchema.safeParse(none).success).toBe(false)
    expect(questionSchema.safeParse(two).success).toBe(false)
  })

  it('limita de 2 a 6 alternativas e recusa texto vazio', () => {
    expect(questionSchema.safeParse({ ...base, options: [{ text: 'a', correct: true }] }).success).toBe(false)
    const seven = Array.from({ length: 7 }, (_, i) => ({ text: String(i), correct: i === 0 }))
    expect(questionSchema.safeParse({ ...base, options: seven }).success).toBe(false)
    expect(questionSchema.safeParse({ ...base, options: [{ text: ' ', correct: true }, base.options[0]] }).success).toBe(false)
  })

  it('lacuna aceita uma resposta só, sem marcar correta, e recusa nenhuma', () => {
    const text = { ...base, kind: 'TEXT' as const, options: [{ text: 'Brasília', correct: false }] }
    expect(questionSchema.safeParse(text).success).toBe(true)
    expect(questionSchema.safeParse({ ...text, options: [] }).success).toBe(false)
  })

  it('dica até 300 caracteres', () => {
    expect(questionSchema.safeParse({ ...base, hint: 'x'.repeat(301) }).success).toBe(false)
  })
})
