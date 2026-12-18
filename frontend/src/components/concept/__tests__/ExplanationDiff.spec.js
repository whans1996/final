import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ExplanationDiff from '@/components/concept/ExplanationDiff.vue'

function item(id, text, requestedAt, counts, grade = 'HARD') {
  const list = (n, p) => Array.from({ length: n }, (_, i) => `${p}${i}`)
  return {
    id,
    conceptId: 57,
    status: 'DONE',
    text,
    requestedAt,
    errorCode: null,
    result: {
      covered: list(counts[0], 'c'),
      missing: list(counts[1], 'm'),
      incorrect: list(counts[2], 'i'),
      suggestedGrade: grade,
      feedback: '좋아요',
    },
  }
}

// 최근 순 (GET /api/concepts/{id}/self-explanations 응답 순서)
const ITEMS = [
  item(
    3,
    '토큰은 비밀키로 서명하고 만료 시간을 둔다',
    '2026-12-16T21:05:00+09:00',
    [3, 1, 0],
    'GOOD',
  ),
  item(2, '토큰은 서명하고 세션을 쓴다', '2026-12-12T09:00:00+09:00', [2, 2, 1]),
  item(1, '토큰은 세션 쿠키가 꼭 필요하다', '2026-12-08T10:30:00+09:00', [1, 3, 1], 'AGAIN'),
]

const mountDiff = (items = ITEMS) => mount(ExplanationDiff, { props: { items } })
const words = (el, sel) => el.findAll(sel).map((w) => w.text())

describe('ExplanationDiff (NU-3 AC34·AC35)', () => {
  it('AC34 기본은 가장 오래된 기록 ↔ 최근 기록이고 두 글을 나란히 보인다', () => {
    const w = mountDiff()

    expect(w.get('select[name="before"]').element.value).toBe('1')
    expect(w.get('select[name="after"]').element.value).toBe('3')
    const options = w.findAll('select[name="before"] option').map((o) => o.text())
    expect(options[0]).toContain('12월 16일 21:05')
    expect(options[2]).toContain('12월 8일 10:30')
    expect(options[2]).toContain('다시')
    const before = w.get('[data-side="before"]')
    const after = w.get('[data-side="after"]')
    expect(before.text().replace(/\s+/g, ' ')).toContain('토큰은')
    expect(after.text().replace(/\s+/g, ' ')).toContain('비밀키로 서명하고')
  })

  it('AC34 지운 말은 옛 글에 취소선(del), 더한 말은 새 글에 밑줄(ins)로 단어 단위로 표시한다', () => {
    const w = mountDiff()

    const before = w.get('[data-side="before"]')
    const after = w.get('[data-side="after"]')
    expect(words(before, 'del [data-words]')).toEqual(['세션 쿠키가 꼭 필요하다'])
    expect(words(after, 'ins [data-words]')).toEqual(['비밀키로 서명하고 만료 시간을 둔다'])
    expect(before.find('ins').exists()).toBe(false)
    expect(after.find('del').exists()).toBe(false)
  })

  it('AC35 색이 아니어도 밑줄·취소선과 화면 읽기용 "더함:"·"지움:"으로 구분한다', () => {
    const w = mountDiff()

    const del = w.get('[data-side="before"] del')
    const ins = w.get('[data-side="after"] ins')
    expect(del.classes()).toContain('line-through')
    expect(ins.classes()).toContain('underline')
    expect(del.get('.sr-only').text()).toBe('지움:')
    expect(ins.get('.sr-only').text()).toBe('더함:')
    // 같은 말에는 표시가 없다
    expect(w.get('[data-side="after"]').text()).toContain('토큰은')
  })

  it('AC34 피드백 결과 수 변화를 "빠진 점 3 → 1"처럼 보인다', () => {
    const w = mountDiff()

    const lines = w.findAll('[data-role="result-change"] li').map((li) => li.text())
    expect(lines).toEqual(['짚은 점 1 → 3', '빠진 점 3 → 1', '틀린 점 1 → 0'])
  })

  it('AC34 비교할 두 기록을 바꿀 수 있다', async () => {
    const w = mountDiff()

    await w.get('select[name="before"]').setValue('2')

    expect(words(w.get('[data-side="before"]'), 'del [data-words]')).toEqual(['세션을 쓴다'])
    const lines = w.findAll('[data-role="result-change"] li').map((li) => li.text())
    expect(lines).toEqual(['짚은 점 2 → 3', '빠진 점 2 → 1', '틀린 점 1 → 0'])
  })

  it('AC34 같은 기록을 두 쪽에 고르면 차이가 없다고 알린다', async () => {
    const w = mountDiff()

    await w.get('select[name="before"]').setValue('3')

    expect(w.find('del').exists()).toBe(false)
    expect(w.find('ins').exists()).toBe(false)
    expect(w.text()).toContain('같은 기록을 골랐어요')
  })
})
