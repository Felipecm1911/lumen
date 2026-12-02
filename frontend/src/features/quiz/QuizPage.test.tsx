import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { ApiError, api } from '@/lib/api'
import type { AttemptView } from '@/lib/types'
import { QuizPage } from './QuizPage'

vi.mock('@/lib/api', async (importOriginal) => ({ ...(await importOriginal<object>()), api: vi.fn() }))

const attempt = (id: string, statement: string): AttemptView => ({
  attemptId: id,
  lessonId: 'l1',
  lessonTitle: 'Frações',
  practice: false,
  questions: [{ id: 'q1', statement, difficulty: 'EASY', kind: 'CHOICE', hasHint: false, options: [{ id: 'o1', text: 'Um' }] }],
})

describe('QuizPage', () => {
  it('quando o professor muda o quiz (409), oferece recomeçar com uma tentativa nova', async () => {
    const starts = [attempt('a1', 'Primeira versão'), attempt('a2', 'Versão nova')]
    vi.mocked(api).mockImplementation(async (url: string) => {
      if (url.endsWith('/submit')) throw new ApiError(409, 'Conflito', 'O quiz foi alterado pelo professor.')
      return starts.shift()
    })
    const router = createMemoryRouter([{ path: '/aulas/:id/quiz', element: <QuizPage /> }], {
      initialEntries: ['/aulas/l1/quiz'],
    })
    const user = userEvent.setup()
    render(
      <QueryClientProvider client={new QueryClient()}>
        <RouterProvider router={router} />
      </QueryClientProvider>,
    )

    await user.click(await screen.findByRole('radio', { name: /Um/ }))
    await user.click(screen.getByRole('button', { name: 'Enviar respostas' }))
    await user.click(await screen.findByRole('button', { name: 'Tentar de novo' }))

    expect(await screen.findByText('Versão nova')).toBeInTheDocument()
    expect(vi.mocked(api).mock.calls.filter(([url]) => url.endsWith('/attempts'))).toHaveLength(2)
  })
})
