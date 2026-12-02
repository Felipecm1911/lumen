import { z } from 'zod'

/**
 * Espelha a validação do servidor. Múltipla escolha: 2 a 6 alternativas, exatamente uma correta.
 * Lacuna: 1 a 6 respostas aceitas (todas "corretas"). Dica opcional de até 300 caracteres.
 */
export const questionSchema = z
  .object({
    statement: z.string().trim().min(1, 'Informe o enunciado').max(1000),
    difficulty: z.enum(['EASY', 'MEDIUM', 'HARD']),
    kind: z.enum(['CHOICE', 'TEXT']),
    explanation: z.string().max(1000),
    hint: z.string().max(300, 'Dica de até 300 caracteres'),
    options: z
      .array(z.object({ text: z.string().trim().min(1, 'Resposta vazia').max(500), correct: z.boolean() }))
      .min(1, 'Informe pelo menos uma resposta')
      .max(6, 'Use no máximo 6'),
  })
  .superRefine((q, ctx) => {
    if (q.kind === 'TEXT') return
    if (q.options.length < 2) ctx.addIssue({ code: 'custom', message: 'Use pelo menos 2 alternativas', path: ['options'] })
    else if (q.options.filter((o) => o.correct).length !== 1)
      ctx.addIssue({ code: 'custom', message: 'Marque exatamente uma alternativa correta', path: ['options'] })
  })

export type QuestionValues = z.infer<typeof questionSchema>
