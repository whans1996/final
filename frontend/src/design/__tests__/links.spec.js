import { readFileSync, readdirSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'
import router from '@/router'
import { L } from '../links'

const root = resolve(import.meta.dirname, '..')
const vueFiles = readdirSync(root, { recursive: true }).filter((f) => f.endsWith('.vue'))

describe('새 화면의 링크', () => {
  it.each(Object.entries(L))('AC26 %s는 있는 화면으로 간다', (_, path) => {
    expect(router.resolve(path).name).not.toBe('not-found')
  })

  it('AC26 화면이 쓰는 링크 이름은 모두 목록에 있다', () => {
    const missing = vueFiles.flatMap((file) => {
      const source = readFileSync(resolve(root, file), 'utf8')
      const used = [...source.matchAll(/\bL(?:\['(\w+)'\]|\.([A-Z]\w*))/g)]
      return used
        .map((m) => m[1] ?? m[2])
        .filter((key) => !(key in L))
        .map((key) => `${file}: ${key}`)
    })
    expect(missing).toEqual([])
  })

  it('AC26 화면에 직접 적은 주소도 있는 화면으로 간다', () => {
    const broken = vueFiles.flatMap((file) => {
      const source = readFileSync(resolve(root, file), 'utf8')
      return [...source.matchAll(/\sto="(\/[^"]*)"/g)]
        .filter((m) => router.resolve(m[1]).name === 'not-found')
        .map((m) => `${file}: ${m[1]}`)
    })
    expect(broken).toEqual([])
  })
})
