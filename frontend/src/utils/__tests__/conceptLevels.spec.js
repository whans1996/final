import { describe, expect, it } from 'vitest'
import { availableLevels, initialLevel, levelContent } from '@/utils/conceptLevels'

const lv = (level, summary = null, body = null) => ({ level, summary, body })
const levels3 = (b, j, s) => [lv('BEGINNER', ...b), lv('JUNIOR', ...j), lv('SENIOR', ...s)]

describe('availableLevels', () => {
  it('AC1 levels가 없거나 배열이 아니면 빈 배열', () => {
    expect(availableLevels(undefined)).toEqual([])
    expect(availableLevels(null)).toEqual([])
    expect(availableLevels({ level: 'BEGINNER', summary: 'x' })).toEqual([])
    expect(availableLevels('BEGINNER')).toEqual([])
  })

  it('AC1 세 수준이 모두 비어 있으면(null·빈 문자열·공백) 빈 배열', () => {
    expect(availableLevels(levels3([null, null], ['', ''], ['  ', null]))).toEqual([])
  })

  it('AC2 글이 있는 수준만 입문·주니어·시니어 순서로 고른다', () => {
    expect(availableLevels(levels3([null, null], ['요약', null], [null, '본문']))).toEqual([
      'JUNIOR',
      'SENIOR',
    ])
    // 응답 순서가 섞여 와도 정해진 순서로
    expect(
      availableLevels([lv('SENIOR', 's'), lv('BEGINNER', 'b'), lv('JUNIOR', null, 'j')]),
    ).toEqual(['BEGINNER', 'JUNIOR', 'SENIOR'])
  })

  it('AC2 모르는 수준·깨진 항목은 무시한다', () => {
    expect(availableLevels([null, lv('EXPERT', 'x'), lv('JUNIOR', 'j')])).toEqual(['JUNIOR'])
  })
})

describe('initialLevel', () => {
  it('AC5 내 수준 글이 있으면 내 수준', () => {
    expect(initialLevel(['BEGINNER', 'JUNIOR'], 'JUNIOR')).toBe('JUNIOR')
    expect(initialLevel(['BEGINNER', 'JUNIOR', 'SENIOR'], 'SENIOR')).toBe('SENIOR')
  })

  it('AC6 입문 회원은 입문 → 주니어 → 시니어', () => {
    expect(initialLevel(['JUNIOR', 'SENIOR'], 'BEGINNER')).toBe('JUNIOR')
    expect(initialLevel(['SENIOR'], 'BEGINNER')).toBe('SENIOR')
  })

  it('AC6 주니어 회원은 주니어 → 입문 → 시니어', () => {
    expect(initialLevel(['BEGINNER', 'SENIOR'], 'JUNIOR')).toBe('BEGINNER')
    expect(initialLevel(['SENIOR'], 'JUNIOR')).toBe('SENIOR')
  })

  it('AC6 시니어 회원은 시니어 → 주니어 → 입문', () => {
    expect(initialLevel(['BEGINNER', 'JUNIOR'], 'SENIOR')).toBe('JUNIOR')
    expect(initialLevel(['BEGINNER'], 'SENIOR')).toBe('BEGINNER')
  })

  it('AC7 비로그인(null)·모르는 수준은 입문 순서', () => {
    expect(initialLevel(['BEGINNER', 'JUNIOR', 'SENIOR'], null)).toBe('BEGINNER')
    expect(initialLevel(['JUNIOR', 'SENIOR'], null)).toBe('JUNIOR')
    expect(initialLevel(['SENIOR'], 'EXPERT')).toBe('SENIOR')
  })

  it('AC1 고를 수준이 없으면 null', () => {
    expect(initialLevel([], 'JUNIOR')).toBeNull()
  })
})

describe('levelContent', () => {
  const levels = levels3(['입문 요약', '입문 본문'], ['주니어 요약', null], [null, '시니어 본문'])

  it('AC3 수준 본문이 있으면 수준 요약 + 수준 본문 (공통 본문은 쓰지 않는다)', () => {
    expect(levelContent(levels, 'BEGINNER', '공통')).toEqual({
      summary: '입문 요약',
      body: '입문 본문',
    })
    expect(levelContent(levels, 'SENIOR', '공통')).toEqual({ summary: null, body: '시니어 본문' })
  })

  it('AC4 수준 본문이 없으면 수준 요약 + 공통 본문', () => {
    expect(levelContent(levels, 'JUNIOR', '공통')).toEqual({ summary: '주니어 요약', body: '공통' })
  })

  it('AC4 공통 본문도 없으면 요약만', () => {
    expect(levelContent(levels, 'JUNIOR', null)).toEqual({ summary: '주니어 요약', body: null })
    expect(levelContent(levels, 'JUNIOR', '')).toEqual({ summary: '주니어 요약', body: null })
  })

  it('AC1 levels가 깨졌거나 수준이 없으면 공통 본문만', () => {
    expect(levelContent(null, 'JUNIOR', '공통')).toEqual({ summary: null, body: '공통' })
  })
})
