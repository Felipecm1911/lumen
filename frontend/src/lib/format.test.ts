import { describe, expect, it } from 'vitest'
import { levelProgress, parseLesson } from './format'

describe('levelProgress', () => {
  it('mede o quanto do nível atual já foi percorrido', () => {
    expect(levelProgress(100, 100, 300)).toBe(0)
    expect(levelProgress(200, 100, 300)).toBe(0.5)
    expect(levelProgress(400, 100, 300)).toBe(1)
    expect(levelProgress(50, 100, 300)).toBe(0)
  })
})

describe('parseLesson', () => {
  it('reconhece títulos, parágrafos, listas, negrito e código', () => {
    const blocks = parseLesson('## Título\n\nUma linha\ncontinua **forte** e `x = 1`.\n\n- um\n- dois')
    expect(blocks.map((b) => b.kind)).toEqual(['h2', 'p', 'ul'])
    expect(blocks[1].parts[0]).toEqual([
      { kind: 'text', text: 'Uma linha continua ' },
      { kind: 'strong', text: 'forte' },
      { kind: 'text', text: ' e ' },
      { kind: 'code', text: 'x = 1' },
      { kind: 'text', text: '.' },
    ])
    expect(blocks[2].parts).toHaveLength(2)
  })

  it('trata HTML como texto puro', () => {
    const [p] = parseLesson('<img src=x onerror=alert(1)>')
    expect(p.parts[0]).toEqual([{ kind: 'text', text: '<img src=x onerror=alert(1)>' }])
  })
})
