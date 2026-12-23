import { describe, expect, it } from 'vitest'
import { shikiLang } from '@/utils/shikiLang'

describe('shikiLang 확장자 → Shiki 언어 (U-1a AC5)', () => {
  it.each([
    ['src/main/java/demo/TodoService.java', 'java'],
    ['mapper/TodoMapper.xml', 'xml'],
    ['src/api/todo.js', 'javascript'],
    ['scripts/run.mjs', 'javascript'],
    ['config.cjs', 'javascript'],
    ['src/s.ts', 'typescript'],
    ['src/App.vue', 'vue'],
    ['src/App.jsx', 'jsx'],
    ['src/App.tsx', 'tsx'],
    ['db/V1__init.sql', 'sql'],
    ['application.yml', 'yaml'],
    ['docker-compose.yaml', 'yaml'],
    ['package.json', 'json'],
    ['SRC/APP.JAVA', 'java'],
  ])('AC5 %s → %s', (path, lang) => {
    expect(shikiLang(path)).toBe(lang)
  })

  it.each([['README.md'], ['Dockerfile'], ['.env.example'], [''], [null]])(
    'AC5 그 밖(%s)은 null (색 없이 평문)',
    (path) => {
      expect(shikiLang(path)).toBeNull()
    },
  )
})
