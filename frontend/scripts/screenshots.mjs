// Capturas das telas principais contra o docker compose (contas demo).
// Uso: npm run screenshots -- [pasta de saída]   (padrão: ../docs/img)
// BASE_URL muda o endereço (padrão http://localhost:5183).
import { mkdirSync } from 'node:fs'
import { resolve } from 'node:path'
import { chromium } from '@playwright/test'

const out = resolve(process.argv[2] ?? '../docs/img')
const base = process.env.BASE_URL ?? 'http://localhost:5183'
mkdirSync(out, { recursive: true })

const browser = await chromium.launch()

async function session(email, { mobile = false, dark = false } = {}) {
  const ctx = await browser.newContext({
    viewport: mobile ? { width: 390, height: 844 } : { width: 1440, height: 900 },
    deviceScaleFactor: mobile ? 2 : 1,
    colorScheme: dark ? 'dark' : 'light',
    reducedMotion: 'reduce', // capturas estáveis: sem animação no meio
  })
  const page = await ctx.newPage()
  if (email) {
    await page.goto(`${base}/entrar`)
    await page.getByLabel('E-mail').fill(email)
    await page.getByLabel('Senha').fill('demo1234')
    for (let i = 0; i < 5 && page.url().includes('/entrar'); i++) {
      await page.getByRole('button', { name: 'Entrar' }).click()
      await page.waitForURL((u) => !u.pathname.includes('entrar'), { timeout: 2000 }).catch(() => {})
    }
  }
  return page
}

const shot = (page, name, full = false) => page.screenshot({ path: `${out}/${name}.png`, fullPage: full })

// login
for (const dark of [false, true]) {
  const p = await session(null, { dark })
  await p.goto(`${base}/entrar`)
  await shot(p, `login-${dark ? 'escuro' : 'claro'}`)
}

// aluno: painel, quiz, resultado, ranking, conquistas
for (const [mobile, dark] of [
  [false, false],
  [true, true],
]) {
  const tag = `${mobile ? 'celular' : 'desktop'}-${dark ? 'escuro' : 'claro'}`
  const p = await session('aluno@lumen.test', { mobile, dark })
  await p.getByText('XP nos últimos 30 dias').waitFor() // o gráfico carrega à parte
  await p.waitForTimeout(300)
  await shot(p, `aluno-painel-${tag}`, !mobile)
  await p.goto(`${base}/ranking`)
  await p.getByText('Sua posição').waitFor()
  await shot(p, `aluno-ranking-${tag}`)
  await p.context().close()
}

// quiz e resultado com uma conta nova: não mexe no histórico da conta demo e mostra a 1ª conquista
for (const [mobile, dark] of [
  [false, false],
  [true, true],
]) {
  const tag = `${mobile ? 'celular' : 'desktop'}-${dark ? 'escuro' : 'claro'}`
  const p = await session(null, { mobile, dark })
  await p.goto(`${base}/cadastro`)
  await p.getByLabel('Nome').fill('Ana Lima')
  await p.getByLabel('E-mail').fill(`captura-${Date.now()}@teste.com`)
  await p.getByLabel('Senha').fill('senha-forte-123')
  await p.getByRole('button', { name: 'Criar conta' }).click()
  await p.getByText('Olá, Ana.').waitFor()
  await p.goto(`${base}/disciplinas`)
  await p.getByRole('link', { name: /Biologia/ }).click()
  await p.getByRole('link', { name: /Organelas/ }).click()
  await p.getByRole('button', { name: /quiz/ }).click()
  await p.getByText('Questão 1 de 3', { exact: true }).waitFor()
  await p.locator('label:has(input[type=radio])').nth(1).click()
  await shot(p, `aluno-quiz-${tag}`)
  for (;;) {
    const send = p.getByRole('button', { name: 'Enviar respostas' })
    if (await send.isVisible()) {
      await send.click()
      break
    }
    await p.getByRole('button', { name: 'Próxima' }).click()
    await p.locator('label:has(input[type=radio])').first().click()
  }
  await p.getByRole('heading', { name: 'Correção' }).waitFor()
  await shot(p, `aluno-resultado-${tag}`, !mobile)
}

// professor: turmas, painel da disciplina, banco de questões
{
  const p = await session('professor@lumen.test')
  await p.goto(`${base}/turmas`)
  await p.getByRole('button', { name: 'Ver alunos' }).first().click()
  await p.getByText('caio@lumen.test').waitFor()
  await shot(p, 'professor-turmas-desktop-claro', true)
  await p.goto(`${base}/disciplinas`)
  await p.getByRole('link', { name: /Matemática/ }).click()
  await p.getByRole('link', { name: 'Painel da turma' }).click()
  await p.getByText('de acerto médio').waitFor()
  await shot(p, 'professor-painel-desktop-claro', true)
}

await browser.close()
console.log(`capturas em ${out}`)
