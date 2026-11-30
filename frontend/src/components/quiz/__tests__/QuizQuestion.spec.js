import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import { POP_MS } from '@/utils/reward'

const QUESTION = { id: 21, no: 1, question: '질문', choices: ['a', 'b', 'c', 'd'] }

function result(partial) {
  return {
    questionId: 21,
    no: 1,
    question: '질문',
    choices: QUESTION.choices,
    selectedIndex: 0,
    answerIndex: 0,
    correct: true,
    explanation: '해설',
    concept: null,
    review: null,
    ...partial,
  }
}

const wrappers = []
function mountQuestion(props) {
  const wrapper = mount(QuizQuestion, {
    props: { question: QUESTION, ...props },
    global: { stubs: { ConceptCard: true } },
  })
  wrappers.push(wrapper)
  return wrapper
}

async function advance(wrapper, ms) {
  vi.advanceTimersByTime(ms)
  await wrapper.vm.$nextTick()
}

const popOf = (wrapper, selector) =>
  wrapper.get(selector).element.closest('[data-pop]')?.getAttribute('data-pop') ?? null

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
  vi.useRealTimers()
})

describe('QuizQuestion 결과 튀기 (U-1c AC5)', () => {
  it('AC5 pop-delay를 주면 정답 배지와 "복습을 마쳤어요" 줄이 그 지연 뒤 한 번 튄다', async () => {
    const wrapper = mountQuestion({
      result: result({ review: { action: 'COMPLETED', planDate: '2026-11-25' } }),
      popDelay: 80,
    })
    expect(popOf(wrapper, '[data-result]')).toBeNull()

    await advance(wrapper, 80)
    expect(popOf(wrapper, '[data-result]')).toBe('on')
    expect(popOf(wrapper, '[data-review="COMPLETED"]')).toBe('on')

    await advance(wrapper, POP_MS)
    expect(popOf(wrapper, '[data-result]')).toBeNull()
  })

  it('AC5 pop-delay가 없으면(지난 풀이 상세) 튀지 않는다', async () => {
    const wrapper = mountQuestion({
      result: result({ review: { action: 'COMPLETED', planDate: '2026-11-25' } }),
    })
    await advance(wrapper, POP_MS * 3)
    expect(wrapper.find('[data-pop]').exists()).toBe(false)
    expect(vi.getTimerCount()).toBe(0)
  })

  it('AC5 오답 배지는 pop-delay를 받아도 움직이지 않는다', async () => {
    const wrapper = mountQuestion({
      result: result({ selectedIndex: 2, correct: false }),
      popDelay: 0,
    })
    await advance(wrapper, POP_MS)
    expect(wrapper.get('[data-result]').text()).toBe('오답')
    expect(wrapper.find('[data-pop]').exists()).toBe(false)
  })
})
