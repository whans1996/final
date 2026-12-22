// FR-1d AC50 개념 카드 그림 표: 키가 실제 시드 카드 이름이고 상위 10~15장인지 (이슈 #591).
// 시드 카드 원본(data/seed/concepts/*/*.md)의 `name:`을 읽어 대조한다. 카드 이름이 바뀌면 그림이 조용히 사라지므로 여기서 잡는다
import { describe, expect, it } from 'vitest'
import { readdirSync, readFileSync } from 'node:fs'
import { join, resolve } from 'node:path'
import { CONCEPT_PICTOS, conceptPicto } from '../conceptPictos'

// vitest는 frontend 폴더에서 돈다 (jsdom 환경이라 import.meta.url이 file: 주소가 아니다)
const SEED_DIR = resolve('../data/seed/concepts')

function seedNames() {
  const names = new Set()
  for (const category of readdirSync(SEED_DIR, { withFileTypes: true })) {
    if (!category.isDirectory()) continue
    for (const file of readdirSync(join(SEED_DIR, category.name))) {
      if (!file.endsWith('.md')) continue
      const text = readFileSync(join(SEED_DIR, category.name, file), 'utf8')
      const match = text.match(/^name:\s*(.+?)\s*$/m)
      if (match) names.add(match[1])
    }
  }
  return names
}

describe('conceptPictos (FR-1d AC50)', () => {
  it('AC50 그림이 있는 카드는 시드 카드 상위 10~15장이고 이름이 모두 실제 시드 카드 이름이다', () => {
    const names = seedNames()
    expect(names.size).toBeGreaterThan(100)
    const keys = Object.keys(CONCEPT_PICTOS)
    expect(keys.length).toBeGreaterThanOrEqual(10)
    expect(keys.length).toBeLessThanOrEqual(15)
    expect(keys.filter((k) => !names.has(k))).toEqual([])
  })

  it('AC50 그림마다 줄은 한 문장과 칸 1개 이상, 칸 상태는 ok·fail·없음뿐이다', () => {
    const problems = []
    for (const [name, picto] of Object.entries(CONCEPT_PICTOS)) {
      if (!picto.animation?.length) problems.push(`${name}: 줄 없음`)
      for (const row of picto.animation ?? []) {
        if (!row.caption?.trim()) problems.push(`${name}: 문장 없음`)
        if (!row.cells?.length) problems.push(`${name}: 칸 없음`)
        for (const cell of row.cells ?? []) {
          if (!cell.label?.trim()) problems.push(`${name}: 칸 이름 없음`)
          if (![undefined, 'ok', 'fail'].includes(cell.state)) {
            problems.push(`${name}: 상태 ${cell.state}`)
          }
        }
      }
    }
    expect(problems).toEqual([])
  })

  it('AC50 이름으로 그림을 찾고 없으면 null', () => {
    expect(conceptPicto('CORS')).toBe(CONCEPT_PICTOS.CORS)
    expect(conceptPicto('없는 카드')).toBeNull()
    expect(conceptPicto(null)).toBeNull()
    expect(conceptPicto('constructor')).toBeNull()
  })
})
