import { execFileSync } from 'node:child_process'
import { resolve } from 'node:path'
import { expect, type Page } from '@playwright/test'

/** SQL direto no Postgres do docker compose (só para preparar cenários: adiantar um prazo, por exemplo). */
export function sql(statement: string) {
  return execFileSync('docker', ['compose', 'exec', '-T', 'db', 'psql', '-U', 'lumen', '-d', 'lumen', '-tAc', statement], {
    cwd: resolve(import.meta.dirname, '../..'),
    encoding: 'utf8',
  }).trim()
}

export async function signupStudent(page: Page) {
  const email = `e2e-${Date.now()}-${Math.random().toString(36).slice(2, 7)}@teste.com`
  await page.goto('/cadastro')
  await page.getByLabel('Nome').fill('Aluno E2E')
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha').fill('senha-forte-123')
  await page.getByRole('button', { name: 'Criar conta' }).click()
  await expect(page.getByText('Olá, Aluno.')).toBeVisible()
  return email
}

export async function loginAs(page: Page, email: string, password = 'demo1234') {
  await page.goto('/entrar')
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha').fill(password)
  // testes em paralelo entram na mesma conta demo; a trava por conta devolve 429 a quem chega junto
  // espera a resposta de cada clique (nunca um tempo fixo); 429 = outro teste entrando agora, tenta de novo
  for (let i = 0; i < 8; i++) {
    const res = page.waitForResponse((r) => r.url().endsWith('/api/auth/login'))
    await page.getByRole('button', { name: 'Entrar', exact: true }).click()
    if ((await res).status() !== 429) break
    await page.waitForTimeout(300 + Math.random() * 500)
  }
  await expect(page).not.toHaveURL(/entrar/)
}

/** Vai até uma aula pelas telas: Disciplinas → disciplina → aula. */
export async function openLesson(page: Page, subject: RegExp, lesson: RegExp) {
  await page.getByRole('link', { name: 'Disciplinas' }).first().click()
  await page.getByRole('link', { name: subject }).click()
  await page.getByRole('link', { name: lesson }).click()
}

/** Responde o quiz aberto escolhendo sempre a primeira alternativa. */
export async function answerQuiz(page: Page) {
  for (;;) {
    await page.locator('label:has(input[type=radio])').first().click()
    const submit = page.getByRole('button', { name: 'Enviar respostas' })
    if (await submit.isVisible()) {
      await submit.click()
      return
    }
    await page.getByRole('button', { name: 'Próxima' }).click()
  }
}
