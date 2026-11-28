import { z } from 'zod'

/** Espelha a validação do servidor: 2 a 6 alternativas, exatamente uma correta. */
export const questionSchema = z
  .object({
    statement: z.string().trim().min(1, 'Informe o enunciado').max(1000),
    difficulty: z.enum(['EASY', 'MEDIUM', 'HARD']),
    explanation: z.string().max(1000),
    options: z
      .array(z.object({ text: z.string().trim().min(1, 'Alternativa vazia').max(500), correct: z.boolean() }))
      .min(2, 'Use pelo menos 2 alternativas')
      .max(6, 'Use no máximo 6 alternativas'),
  })
  .refine((q) => q.options.filter((o) => o.correct).length === 1, {
    message: 'Marque exatamente uma alternativa correta',
    path: ['options'],
  })

export type QuestionValues = z.infer<typeof questionSchema>
