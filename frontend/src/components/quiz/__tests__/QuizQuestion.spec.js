import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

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

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
  vi.useRealTimers()
})

describe('QuizQuestion 빨간 펜 채점 (NU-1f AC-F4, U-1c AC5 튀기를 대신함)', () => {
  afterEach(() => restoreBrowserMocks())

  const gradePen = (wrapper) => wrapper.get('[data-role="grade-pen"]')
  const gradeStroke = (wrapper) =>
    gradePen(wrapper).get('[data-role="pen-stroke"]').attributes('style')
  // 내 답 줄은 RedPen strike: 선 대신 겉 상자를 왼→오로 잘라 펼친다(vn-wipe). 그리기 전에는 clip-path로 다 가린다
  const strike = (wrapper) =>
    wrapper
      .get('[data-selected] [data-variant="strike"] [data-role="pen-wipe"]')
      .attributes('style') ?? ''

  it('NU1f AC-F4 맞은 문항은 번호 위에 ○(초록)가 그려지고 "○ 정답"·"정답"·"내 답" 글자가 함께 있다', async () => {
    const wrapper = mountQuestion({ result: result(), popDelay: 0 })
    await advance(wrapper, 0)

    expect(gradePen(wrapper).attributes('data-variant')).toBe('circle')
    expect(gradePen(wrapper).get('svg').classes()).toContain('text-ok')
    expect(gradeStroke(wrapper)).toContain('vn-draw')
    expect(wrapper.get('[data-role="grade-text"]').text()).toMatch(/^○\s*정답$/)
    expect(wrapper.get('[data-result]').text()).toBe('정답')
    const mine = wrapper.get('[data-answer]')
    expect(mine.attributes('data-selected')).toBeDefined()
    expect(mine.text()).toContain('정답')
    expect(mine.text()).toContain('내 답')
    // 맞은 문항에는 긋는 줄이 없다
    expect(wrapper.find('[data-variant="strike"]').exists()).toBe(false)
  })

  it('NU1f AC-F4 틀린 문항은 번호 위에 ／(빨강)가 그려지고 내 답 글에 줄이 그어지며 "／ 오답"·"정답"·"내 답"이 있다', async () => {
    const wrapper = mountQuestion({
      result: result({ selectedIndex: 2, correct: false }),
      popDelay: 0,
    })
    await advance(wrapper, 400)

    expect(gradePen(wrapper).attributes('data-variant')).toBe('slash')
    expect(gradePen(wrapper).get('svg').classes()).toContain('text-pen')
    expect(gradeStroke(wrapper)).toContain('vn-draw')
    expect(wrapper.get('[data-role="grade-text"]').text()).toMatch(/^／\s*오답$/)
    expect(wrapper.get('[data-result]').text()).toBe('오답')
    expect(strike(wrapper)).toContain('vn-wipe')
    expect(wrapper.get('[data-selected]').text()).toContain('c')
    expect(wrapper.get('[data-selected]').text()).toContain('내 답')
    expect(wrapper.get('[data-answer]').text()).toContain('정답')
    expect(wrapper.get('[data-part="explanation"]').classes()).toContain('border-pen')
  })

  it('NU1f AC-F4 pop-delay만큼 늦춰 ○·／를, 0.35초 더 뒤에 내 답 줄을 그린다', async () => {
    const wrapper = mountQuestion({
      result: result({ selectedIndex: 2, correct: false }),
      popDelay: 300,
    })
    expect(gradeStroke(wrapper)).toContain('stroke-dashoffset: 1')
    expect(strike(wrapper)).toContain('clip-path')

    await advance(wrapper, 300)
    expect(gradeStroke(wrapper)).toContain('vn-draw')
    expect(strike(wrapper)).not.toContain('vn-wipe')

    await advance(wrapper, 350)
    expect(strike(wrapper)).toContain('vn-wipe')
  })

  it('NU1f AC-F4 pop-delay가 없으면(지난 풀이 상세) 타이머 없이 바로 그린다', () => {
    const wrapper = mountQuestion({ result: result({ selectedIndex: 2, correct: false }) })
    expect(vi.getTimerCount()).toBe(0)
    expect(gradeStroke(wrapper)).toContain('vn-draw')
    expect(strike(wrapper)).toContain('vn-wipe')
  })

  it('NU1f AC-G3 동작 줄이기면 지연 없이 ○·／와 줄이 끝 상태로 보인다', () => {
    mockMatchMedia(REDUCED)
    const wrapper = mountQuestion({
      result: result({ selectedIndex: 2, correct: false }),
      popDelay: 600,
    })
    expect(vi.getTimerCount()).toBe(0)
    expect(gradeStroke(wrapper)).toContain('stroke-dashoffset: 0')
    expect(gradeStroke(wrapper)).not.toContain('animation')
    expect(strike(wrapper)).not.toContain('clip-path')
    expect(strike(wrapper)).not.toContain('animation')
  })

  it('AC5 "복습을 마쳤어요" 줄은 글로 남고 튀지 않는다', async () => {
    const wrapper = mountQuestion({
      result: result({ review: { action: 'COMPLETED', planDate: '2026-11-25' } }),
      popDelay: 80,
    })
    await advance(wrapper, 1000)
    expect(wrapper.find('[data-pop]').exists()).toBe(false)
    expect(wrapper.get('[data-review="COMPLETED"]').classes()).toContain('text-success')
  })

  it('NU1f AC-F4 풀이 모드에는 채점 표시가 없다', () => {
    const wrapper = mountQuestion({})
    expect(wrapper.find('[data-role="grade-pen"]').exists()).toBe(false)
    expect(wrapper.find('[data-result]').exists()).toBe(false)
    expect(wrapper.findAll('label[data-choice]')).toHaveLength(4)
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

describe('QuizQuestion 긴 보기 줄바꿈 (NU-2 AC2)', () => {
  const LONG = 'src/main/resources/mapper/ArticleMapper.xml의insert문이글을저장한다'

  it('NU-2 AC2 풀기 전 보기 글은 공백이 없어도 줄바꿈된다 (390에서 가로 밀림 방지)', () => {
    const wrapper = mountQuestion({ question: { ...QUESTION, choices: [LONG, 'b', 'c', 'd'] } })
    const text = wrapper.findAll('[data-part="choice-text"]')[0]
    expect(text.text()).toBe(LONG)
    expect(text.classes()).toEqual(expect.arrayContaining(['min-w-0', 'wrap-anywhere']))
    expect(wrapper.find('[data-part="question"]').classes()).toContain('wrap-anywhere')
  })

  it('NU-2 AC2 채점 뒤 보기 글(내 오답 빨간 펜 포함)도 줄바꿈된다', () => {
    const choices = [LONG, LONG + '2', 'c', 'd']
    const wrapper = mountQuestion({
      question: { ...QUESTION, choices },
      result: result({ choices, selectedIndex: 1, answerIndex: 0, correct: false }),
    })
    const rows = wrapper.findAll('li[data-choice]')
    expect(rows[0].find('[data-part="choice-text"]').classes()).toContain('wrap-anywhere')
    expect(rows[1].find('.wrap-anywhere').text()).toContain(LONG + '2')
  })
})
