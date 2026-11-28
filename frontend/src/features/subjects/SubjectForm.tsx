import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { FieldError } from '@/components/ui'
import { ApiError } from '@/lib/api'

const schema = z.object({
  name: z.string().trim().min(1, 'Informe o nome').max(120),
  description: z.string().max(500, 'Até 500 caracteres'),
  color: z.string().regex(/^#[0-9a-fA-F]{6}$/, 'Cor inválida'),
  published: z.boolean(),
})

export type SubjectValues = z.infer<typeof schema>

export function SubjectForm({
  initial,
  submitLabel,
  onSubmit,
  onCancel,
  pending,
  error,
}: {
  initial?: SubjectValues
  submitLabel: string
  onSubmit: (v: SubjectValues) => void
  onCancel: () => void
  pending: boolean
  error: unknown
}) {
  const form = useForm<SubjectValues>({
    resolver: zodResolver(schema),
    defaultValues: initial ?? { name: '', description: '', color: '#5b4cf0', published: false },
  })
  const { errors } = form.formState
  return (
    <form onSubmit={form.handleSubmit(onSubmit)} noValidate className="panel space-y-4">
      <div className="grid gap-4 sm:grid-cols-[1fr_auto]">
        <div>
          <label htmlFor="s-name" className="label">
            Nome
          </label>
          <input
            id="s-name"
            className="field"
            aria-invalid={!!errors.name}
            aria-describedby="s-name-erro"
            {...form.register('name')}
          />
          <FieldError id="s-name-erro" message={errors.name?.message} />
        </div>
        <div>
          <label htmlFor="s-color" className="label">
            Cor
          </label>
          <input
            id="s-color"
            type="color"
            className="h-11 w-20 cursor-pointer rounded-xl border border-line bg-surface p-1"
            {...form.register('color')}
          />
        </div>
      </div>
      <div>
        <label htmlFor="s-desc" className="label">
          Descrição
        </label>
        <textarea id="s-desc" rows={2} className="field" aria-invalid={!!errors.description} {...form.register('description')} />
        <FieldError id="s-desc-erro" message={errors.description?.message} />
      </div>
      <label className="flex items-center gap-2">
        <input type="checkbox" className="size-5 accent-[var(--lumen)]" {...form.register('published')} />
        Publicada (visível para os alunos)
      </label>
      {error instanceof ApiError && (
        <p role="alert" className="text-wrong">
          {error.message}
        </p>
      )}
      <div className="flex gap-2">
        <button type="submit" className="btn-primary" disabled={pending}>
          {submitLabel}
        </button>
        <button type="button" className="btn-ghost" onClick={onCancel}>
          Cancelar
        </button>
      </div>
    </form>
  )
}
