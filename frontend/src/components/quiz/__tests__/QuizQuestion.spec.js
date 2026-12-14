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

describe('QuizQuestion 문항 유형 (WP-7 AC18)', () => {
  it('AC18 OX는 맞다·아니다 두 칸을 한 줄에 보이고 고르면 위치를 올린다', async () => {
    const wrapper = mount(QuizQuestion, {
      props: {
        question: {
          id: 30,
          no: 2,
          question: '참일까?',
          choices: ['맞다', '아니다'],
          type: 'OX',
          code: null,
        },
      },
    })

    expect(wrapper.find('[data-ox]').exists()).toBe(true)
    expect(wrapper.findAll('input[name="q-30"]')).toHaveLength(2)
    await wrapper.find('input[name="q-30"][value="1"]').setValue(true)
    expect(wrapper.emitted('update:modelValue')).toEqual([[1]])
    expect(wrapper.find('[data-part="code"]').exists()).toBe(false)
  })

  it('AC18 CODE_BLANK는 질문 아래 코드 상자를 보이고, 결과에도 남는다', () => {
    const question = {
      id: 31,
      no: 3,
      question: '빈칸에 들어갈 것은?',
      choices: ['@Service', '@Mapper', '@Entity', '@Bean'],
      type: 'CODE_BLANK',
      code: '____\nclass TodoService {}',
    }
    const solving = mount(QuizQuestion, { props: { question } })
    expect(solving.find('[data-part="code"]').text()).toContain('class TodoService {}')

    const done = mount(QuizQuestion, {
      props: {
        question,
        result: {
          ...result({ questionId: 31, choices: question.choices }),
          type: 'CODE_BLANK',
          code: question.code,
        },
      },
      global: { stubs: { ConceptCard: true } },
    })
    expect(done.find('[data-part="code"]').text()).toContain('____')
  })
})

describe('QuizQuestion 문항 신고 (UC-2 AC14)', () => {
  it('UC-2 AC14 저장된 문항 결과에는 신고 버튼이 있고, 랜딩 샘플(문자열 id)에는 없다', () => {
    const saved = mountQuestion({ result: result() })
    expect(saved.find('[data-quiz-report="21"]').exists()).toBe(true)

    const landing = mountQuestion({
      question: { ...QUESTION, id: 'landing-sample' },
      result: result({ questionId: undefined }),
    })
    expect(landing.find('[data-quiz-report]').exists()).toBe(false)
  })
})
