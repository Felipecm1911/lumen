// Grava o fluxo principal (aluno novo faz um quiz e vê o XP) em vídeo; depois converte para GIF com ffmpeg no Docker:
//   node scripts/demo-gif.mjs && docker run --rm -v "<pasta>/docs/img:/w" jrottenberg/ffmpeg:7.1-alpine ...
// (o comando completo está no README, seção Capturas)
import { mkdirSync, readdirSync, renameSync, rmSync } from 'node:fs'
import { resolve } from 'node:path'
import { chromium } from '@playwright/test'

const base = process.env.BASE_URL ?? 'http://localhost:5183'
const dir = resolve('../docs/img/.video')
rmSync(dir, { recursive: true, force: true })
mkdirSync(dir, { recursive: true })

const browser = await chromium.launch()
const ctx = await browser.newContext({
  viewport: { width: 1100, height: 700 },
  recordVideo: { dir, size: { width: 1100, height: 700 } },
})
const p = await ctx.newPage()
const pause = (ms) => p.waitForTimeout(ms)

await p.goto(`${base}/cadastro`)
await p.getByLabel('Nome').fill('Ana Lima')
await p.getByLabel('E-mail').fill(`demo-${Date.now()}@teste.com`)
await p.getByLabel('Senha').fill('senha-forte-123')
await p.getByRole('button', { name: 'Criar conta' }).click()
await p.getByText('Olá, Ana.').waitFor()
await pause(900)
await p.getByRole('link', { name: 'Disciplinas' }).first().click()
await p.waitForURL('**/disciplinas')
await p
  .getByRole('main')
  .getByRole('link', { name: /Biologia/ })
  .first()
  .click()
await pause(500)
await p.getByRole('link', { name: /Organelas/ }).click()
await pause(900)
await p.getByRole('button', { name: /quiz/ }).click()
// gabarito por enunciado (a ordem das questões muda a cada tentativa): o GIF mostra um gabarito completo
const answers = [
  ['ribossomos', 'Síntese de proteínas'],
  ['energia', 'Mitocôndria'],
  ['plantas', 'Cloroplasto'],
]
for (let i = 0; i < 3; i++) {
  await p.getByText(`Questão ${i + 1} de 3`, { exact: true }).waitFor()
  await pause(600)
  const statement = await p.locator('legend').innerText()
  const [, text] = answers.find(([key]) => statement.includes(key))
  await p.locator('label', { hasText: new RegExp(`^[A-F]?${text}$`) }).click()
  await pause(500)
  const next = p.getByRole('button', { name: i < 2 ? 'Próxima' : 'Enviar respostas' })
  await next.click()
}
await p.getByRole('heading', { name: 'Correção' }).waitFor()
await pause(2600)
await ctx.close()
await browser.close()

const file = readdirSync(dir).find((f) => f.endsWith('.webm'))
renameSync(resolve(dir, file), resolve('../docs/img/demo.webm'))
rmSync(dir, { recursive: true, force: true })
console.log('vídeo em docs/img/demo.webm')
