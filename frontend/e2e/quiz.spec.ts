import { expect, test } from '@playwright/test'
import { answerQuiz, loginAs, openLesson, signupStudent } from './helpers'

test('aluno novo estuda, faz o quiz, recebe correção e XP calculado no servidor', async ({ page }) => {
  await signupStudent(page)
  await expect(page.getByText('0 XP no total')).toBeVisible()

  await openLesson(page, /Matemática/, /Frações/)
  await expect(page.getByRole('heading', { name: 'Frações', level: 1 })).toBeVisible()
  await page.getByRole('button', { name: 'Começar quiz' }).click()

  await expect(page.getByText('Questão 1 de 4', { exact: true })).toBeVisible()
  await answerQuiz(page)

  await expect(page.getByRole('heading', { name: 'Correção' })).toBeVisible()
  await expect(page.getByText(/de 4 certas/)).toBeVisible()
  // Primeiro passo sempre desbloqueia no primeiro envio
  await expect(page.getByText('Primeiro passo')).toBeVisible()
  await expect(page.getByText('Você errou').or(page.getByText('Você acertou')).first()).toBeVisible()

  // o painel reflete o XP do servidor e o histórico
  await page.getByRole('link', { name: 'Início' }).first().click()
  await expect(page.getByText('0 XP no total')).toHaveCount(0)
  await page.getByRole('link', { name: 'Conquistas' }).first().click()
  await expect(page.getByRole('cell', { name: /Frações/ })).toBeVisible()
})

test('refazer o quiz não paga de novo questões já acertadas', async ({ page }) => {
  await signupStudent(page)
  await openLesson(page, /Matemática/, /Frações/)
  await page.getByRole('button', { name: 'Começar quiz' }).click()
  await answerQuiz(page)
  await page.getByRole('button', { name: 'Refazer quiz' }).click()
  await expect(page.getByText('Questão 1 de 4', { exact: true })).toBeVisible()
  await answerQuiz(page)
  // mesmas respostas, mesmas questões: só pode vir 0 XP
  await expect(page.getByText(/\+0 XP/)).toBeVisible({ timeout: 5000 })
  await expect(page.getByText(/já tinha acertado antes/)).toBeVisible()
})

test('ranking respeita a privacidade', async ({ page }) => {
  await loginAs(page, 'aluno@lumen.test')
  await page.getByRole('link', { name: 'Ranking' }).first().click()
  await page.getByRole('tab', { name: 'Geral' }).click()
  // exact: o painel da liga também mostra "Bruno Souza (você), na zona…"
  await expect(page.getByText('Bruno Souza (você)', { exact: true })).toBeVisible()
  // Duda é anônima e Fernanda oculta nos dados demo
  await expect(page.getByText('Estudante anônimo', { exact: true })).toBeVisible()
  await expect(page.getByText('Duda Martins')).toHaveCount(0)
  await expect(page.getByText('Fernanda Alves')).toHaveCount(0)
})

test('aluno não acessa área de admin nem de professor', async ({ page }) => {
  await signupStudent(page)
  await page.goto('/usuarios')
  await expect(page).toHaveURL(/disciplinas/)
  await expect(page.getByRole('button', { name: 'Nova disciplina' })).toHaveCount(0)
})

test('professor valida e cria questão no banco', async ({ page }) => {
  await loginAs(page, 'professor@lumen.test')
  await page.getByRole('link', { name: /Lógica de Programação/ }).click()
  await page.getByRole('link', { name: /Variáveis/ }).click()
  await page.getByRole('link', { name: /Banco de questões/ }).click()
  await page.getByRole('button', { name: 'Nova questão' }).click()
  await page.getByRole('button', { name: 'Salvar questão' }).click()
  await expect(page.getByText('Informe o enunciado')).toBeVisible()

  const statement = `Quanto vale 2 * 3? (${Date.now()})`
  await page.getByLabel('Enunciado').fill(statement)
  await page.getByLabel('Texto da alternativa 1').fill('6')
  await page.getByLabel('Texto da alternativa 2').fill('5')
  await page.getByLabel('Texto da alternativa 3').fill('23')
  await page.getByRole('button', { name: 'Salvar questão' }).click()
  await expect(page.getByText(statement)).toBeVisible()
})
