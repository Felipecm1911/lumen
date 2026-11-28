import { describe, expect, it } from 'vitest'
import { questionSchema } from './questionSchema'

const base = {
  statement: 'Quanto é 2 + 2?',
  difficulty: 'EASY' as const,
  explanation: '',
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
})
