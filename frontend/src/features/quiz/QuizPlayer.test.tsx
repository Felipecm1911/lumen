import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { AttemptView } from '@/lib/types'
import { QuizPlayer } from './QuizPlayer'

const attempt: AttemptView = {
  attemptId: 'a1',
  lessonId: 'l1',
  lessonTitle: 'Frações',
  questions: [
    {
      id: 'q1',
      statement: 'Quanto é 1/2 + 1/2?',
      difficulty: 'EASY',
      options: [
        { id: 'o1', text: '1' },
        { id: 'o2', text: '2' },
      ],
    },
    {
      id: 'q2',
      statement: 'Quanto é 2/4?',
      difficulty: 'HARD',
      options: [
        { id: 'o3', text: '1/2' },
        { id: 'o4', text: '1/4' },
      ],
    },
  ],
}

describe('QuizPlayer', () => {
  it('só avança com resposta e envia um mapa questão → alternativa', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()
    render(<QuizPlayer attempt={attempt} onSubmit={onSubmit} submitting={false} />)

    expect(screen.getByText('Questão 1 de 2')).toBeInTheDocument()
    const next = screen.getByRole('button', { name: 'Próxima' })
    expect(next).toBeDisabled()

    await user.click(screen.getByRole('radio', { name: /1$/ }))
    await user.click(next)

    expect(await screen.findByText('Questão 2 de 2')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Responda todas/ })).toBeDisabled()
    await user.click(screen.getByRole('radio', { name: /1\/2/ }))
    await user.click(screen.getByRole('button', { name: 'Enviar respostas' }))

    expect(onSubmit).toHaveBeenCalledWith({ q1: 'o1', q2: 'o3' })
  })

  it('volta para a questão anterior mantendo a escolha', async () => {
    const user = userEvent.setup()
    render(<QuizPlayer attempt={attempt} onSubmit={() => {}} submitting={false} />)
    await user.click(screen.getByRole('radio', { name: /2$/ }))
    await user.click(screen.getByRole('button', { name: 'Próxima' }))
    await user.click(await screen.findByRole('button', { name: 'Anterior' }))
    expect(await screen.findByRole('radio', { name: /2$/ })).toBeChecked()
  })
})
