import AxeBuilder from '@axe-core/playwright'
import { expect, test, type Page } from '@playwright/test'
import { loginAs } from './helpers'

async function noSeriousViolations(page: Page) {
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
  const serious = results.violations.filter((v) => v.impact === 'serious' || v.impact === 'critical')
  expect(serious.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([])
}

for (const theme of ['light', 'dark'] as const) {
  test.describe(`acessibilidade (${theme})`, () => {
    test.use({ colorScheme: theme })

    test('login', async ({ page }) => {
      await page.goto('/entrar')
      await noSeriousViolations(page)
    })

    test('painel, disciplina, quiz e ranking do aluno', async ({ page }) => {
      await loginAs(page, 'aluno@lumen.test')
      await expect(page.getByText('XP no total')).toBeVisible()
      await noSeriousViolations(page)

      await page.goto('/disciplinas')
      await page.getByRole('link', { name: /Biologia/ }).click()
      await expect(page.getByRole('heading', { name: 'Biologia' })).toBeVisible()
      await noSeriousViolations(page)

      await page.getByRole('link', { name: /Organelas/ }).click()
      await page.getByRole('button', { name: /quiz/ }).click()
      await expect(page.getByText('Questão 1 de 3', { exact: true })).toBeVisible()
      await noSeriousViolations(page)

      await page.goto('/ranking')
      await expect(page.getByText('Sua posição')).toBeVisible()
      await noSeriousViolations(page)

      await page.goto('/turmas')
      await expect(page.getByRole('heading', { name: '9º ano A' })).toBeVisible()
      await noSeriousViolations(page)
    })

    test('turmas do professor', async ({ page }) => {
      await loginAs(page, 'professor@lumen.test')
      await page.goto('/turmas')
      await page.getByRole('button', { name: 'Ver alunos' }).first().click()
      await expect(page.getByText('caio@lumen.test')).toBeVisible()
      await noSeriousViolations(page)
    })
  })
}

test('quiz funciona só com teclado', async ({ page, isMobile }) => {
  test.skip(isMobile, 'teclado físico')
  await loginAs(page, 'caio@lumen.test')
  await page.goto('/disciplinas')
  await page.getByRole('link', { name: /História do Brasil/ }).click()
  await page.getByRole('link', { name: /Proclamação da República/ }).click()
  await page.getByRole('button', { name: /quiz/ }).focus()
  await page.keyboard.press('Enter')
  await expect(page.getByText('Questão 1 de 2', { exact: true })).toBeVisible()
  // foco na primeira alternativa e seleção pelo teclado
  await page.locator('input[type=radio]').first().focus()
  await page.keyboard.press('Space')
  await page.getByRole('button', { name: 'Próxima' }).focus()
  await page.keyboard.press('Enter')
  await expect(page.getByText('Questão 2 de 2', { exact: true })).toBeVisible()
  await page.locator('input[type=radio]').first().focus()
  await page.keyboard.press('ArrowDown')
  await page.getByRole('button', { name: 'Enviar respostas' }).focus()
  await page.keyboard.press('Enter')
  await expect(page.getByRole('heading', { name: 'Correção' })).toBeVisible()
})
