import { expect, test } from '@playwright/test'
import { answerQuiz, loginAs, openLesson, signupStudent, sql } from './helpers'

test('professor cria turma, aluno entra pelo código e aparece no ranking da turma', async ({ browser }) => {
  const teacher = await (await browser.newContext()).newPage()
  await loginAs(teacher, 'professor@lumen.test')
  await teacher.goto('/turmas')
  const name = `E2E ${Date.now()}`
  await teacher.getByLabel('Nome da turma').fill(name)
  await teacher.getByRole('button', { name: 'Criar turma' }).click()
  const card = teacher.getByRole('listitem').filter({ has: teacher.getByRole('heading', { name }) })
  const code = (await card.getByRole('button', { name: /Copiar código/ }).getAttribute('aria-label'))!.split(' ').pop()!

  const student = await (await browser.newContext()).newPage()
  await signupStudent(student)
  await student.getByRole('link', { name: 'Turmas' }).first().click()
  await student.getByLabel('Código da turma').fill(code.toLowerCase())
  await student.getByRole('button', { name: 'Entrar na turma' }).click()
  await expect(student.getByRole('heading', { name })).toBeVisible()

  await student.getByRole('link', { name: 'Ranking da turma' }).click()
  await expect(student.getByLabel('Quem comparar')).toHaveValue(/.+/)
  await expect(student.getByText('Sua posição')).toBeVisible()

  // o professor vê o aluno na lista da turma
  await teacher.reload()
  await card.getByRole('button', { name: 'Ver alunos' }).click()
  await expect(card.getByText('Aluno E2E')).toBeVisible()

  // limpa: a turma de teste não fica na conta demo do professor
  teacher.once('dialog', (d) => d.accept())
  await card.getByRole('button', { name: 'Apagar turma' }).click()
  await expect(teacher.getByRole('heading', { name })).toHaveCount(0)
})

test('professor filtra o painel pela turma e baixa a planilha', async ({ page }) => {
  await loginAs(page, 'professor@lumen.test')
  await page.getByRole('link', { name: /Matemática/ }).click()
  await page.getByRole('link', { name: 'Painel da turma' }).click()
  const quizzes = page.locator('dd').nth(1)
  const all = Number(await quizzes.textContent())
  await page.getByLabel('Alunos').selectOption({ label: 'Turma 9º ano A' })
  await expect(page).toHaveURL(/turma=/)
  await expect.poll(async () => Number(await quizzes.textContent())).toBeLessThan(all) // Enzo não está na turma

  const download = page.waitForEvent('download')
  await page.getByRole('link', { name: 'Baixar planilha' }).click()
  const file = await download
  expect(file.suggestedFilename()).toMatch(/^lumen-matematica-\d{4}-\d{2}-\d{2}\.csv$/)
  const text = (await (await file.createReadStream()).toArray()).join('')
  expect(text).toContain('Aluno;E-mail;Módulo;Aula')
  expect(text).toContain('aluno@lumen.test')
  expect(text).not.toContain('enzo@lumen.test')
})

test('revisão do dia: a questão errada volta e abre o quiz de revisão', async ({ page }) => {
  const email = await signupStudent(page)
  await openLesson(page, /Matemática/, /Frações/)
  await page.getByRole('button', { name: /quiz/ }).click()
  await answerQuiz(page) // sempre a 1ª alternativa: erra pelo menos uma
  await expect(page.getByRole('heading', { name: 'Correção' })).toBeVisible()

  // errou hoje, volta amanhã: adianta o prazo no banco para ver o aviso agora
  sql(`update review_item set due_on = current_date where student_id = (select id from app_user where email = '${email}')`)
  await page.goto('/')
  await page.getByRole('link', { name: 'Revisar agora' }).click()
  await expect(page.getByRole('heading', { name: 'Revisão do dia' })).toBeVisible()
  await expect(page.getByText(/^Questão 1 de \d+$/)).toBeVisible()
})

test('professor passa uma aula como tarefa e o aluno vê no painel', async ({ browser, isMobile }) => {
  test.skip(isMobile, 'a mesma tarefa na conta demo: rodar em paralelo no celular daria conflito')
  const teacher = await (await browser.newContext()).newPage()
  await loginAs(teacher, 'professor@lumen.test')
  await openLesson(teacher, /Biologia/, /A célula/)
  await teacher.getByLabel('Turma').selectOption({ label: '9º ano A' })
  await teacher.getByRole('button', { name: 'Passar tarefa' }).click()
  await expect(teacher.getByText('Tarefa passada para a turma')).toBeVisible()

  const student = await (await browser.newContext()).newPage()
  await loginAs(student, 'caio@lumen.test')
  const tasks = student.getByRole('region', { name: 'Tarefas da turma' })
  await expect(tasks.getByText('A célula')).toBeVisible()

  // limpa: tira a tarefa para a conta demo voltar ao normal
  await teacher.goto('/turmas')
  teacher.on('dialog', (d) => d.accept())
  const item = teacher.getByRole('region', { name: 'Tarefas da turma' }).getByRole('listitem').filter({ hasText: 'A célula' })
  await item.getByRole('button', { name: 'Tirar tarefa' }).click()
  await expect(item).toHaveCount(0)
})
