import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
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
    // UX-18: 정답 칸은 초록, 내가 고른 틀린 답 칸은 빨강. 해설은 보기 바로 아래 칸이고, 맞고 틀림은 위 글자와 보기 칸이 말한다
    expect(wrapper.get('[data-selected]').classes()).toContain('border-danger')
    expect(wrapper.get('[data-answer]').classes()).toContain('bg-success-soft')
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

describe('QuizQuestion 근거 링크 (NU-3 AC4)', () => {
  const EVIDENCE = {
    path: 'src/study/StudyService.java',
    quote: 'studyMapper.insert(study);',
    fileId: 412,
    startLine: 31,
    endLine: 31,
  }
  const CONCEPT = { id: 57, name: 'JWT' }
  const mountWith = (props) =>
    mount(QuizQuestion, {
      props: { question: QUESTION, analysisId: 42, ...props },
      global: {
        stubs: { ConceptCard: true, QuizQuestionReport: true, RouterLink: RouterLinkStub },
      },
    })

  it('AC4 evidence가 있으면 해설 바로 아래에 근거 링크와 인용이 있다', () => {
    const wrapper = mountWith({ result: result({ evidence: EVIDENCE, concept: CONCEPT }) })
    wrappers.push(wrapper)
    const explanation = wrapper.get('[data-part="explanation"]')
    const evidence = wrapper.get('[data-part="evidence"]')
    expect(explanation.element.nextElementSibling).toBe(evidence.element)
    expect(evidence.get('[data-action="open-evidence"]').text()).toContain('StudyService.java:31')
    expect(evidence.attributes('data-source')).toBe('evidence')
    expect(evidence.text()).toContain('studyMapper.insert(study);')
  })

  it('AC4 evidence가 없고 개념이 있으면 부모가 준 개념 등장 위치로 "개념이 나온 줄" 링크를 만든다', () => {
    const wrapper = mountWith({
      result: result({ evidence: null, concept: CONCEPT }),
      conceptLocation: { fileId: 9, filePath: 'src/auth/Jwt.java', startLine: 4, endLine: 8 },
    })
    wrappers.push(wrapper)
    const evidence = wrapper.get('[data-part="evidence"]')
    expect(evidence.attributes('data-source')).toBe('concept')
    expect(evidence.text()).toContain('개념이 나온 줄')
    expect(evidence.get('[data-action="open-evidence"]').text()).toContain('Jwt.java:4–8')
  })

  it('AC4 evidence도 개념 위치도 없으면 링크가 없다', () => {
    const wrapper = mountWith({ result: result({ evidence: null, concept: CONCEPT }) })
    wrappers.push(wrapper)
    expect(wrapper.find('[data-part="evidence"]').exists()).toBe(false)
    const noConcept = mountWith({
      result: result({ evidence: null, concept: null }),
      conceptLocation: { fileId: 9, filePath: 'a.java', startLine: 1, endLine: 1 },
    })
    wrappers.push(noConcept)
    expect(noConcept.find('[data-part="evidence"]').exists()).toBe(false)
  })

  it('AC4 풀이 모드(결과 전)에는 근거 링크가 없다 (답을 보기 전 힌트가 된다)', () => {
    const wrapper = mountWith({})
    wrappers.push(wrapper)
    expect(wrapper.find('[data-part="evidence"]').exists()).toBe(false)
  })
})

describe('QuizQuestion 번호 원 손글씨 장식 (NU-3 AC30)', () => {
  it('AC30 채점 ○·／는 번호를 감싸지 않고 번호 왼쪽 위에서 시작하는 72px 칸에 그린다 (시안 q-pen)', () => {
    const ok = mountQuestion({ result: result() })
    const number = ok.get('[data-role="number"]')
    const box = ok.get('[data-role="grade-pen-box"]')
    // 번호 원은 장식 안에 있지 않다 (형제)
    expect(box.find('[data-role="number"]').exists()).toBe(false)
    expect(number.element.parentElement).toBe(box.element.parentElement)
    expect(box.attributes('aria-hidden')).toBe('true')
    // 번호(40px) 왼쪽 위 16px에서 시작
    expect(box.attributes('data-anchor')).toBe('top-left')
    expect(box.get('[data-role="grade-pen"]').attributes('data-variant')).toBe('circle')

    const bad = mountQuestion({ result: result({ selectedIndex: 2, correct: false }) })
    expect(
      bad.get('[data-role="grade-pen-box"] [data-role="grade-pen"]').attributes('data-variant'),
    ).toBe('slash')
  })
})

describe('QuizQuestion 풀기 전 근거·확신 툴팁 (AU-1 AC33)', () => {
  const EVIDENCE = {
    path: 'src/main/java/demo/StudyService.java',
    quote: 'studyMapper.insert(study);',
    fileId: 412,
    startLine: 5,
    endLine: 5,
  }

  it('AC33 근거 인용이 있으면 선지 위에 "이 코드 보기"가 있고 펼치면 파일:줄과 코드가 보인다', async () => {
    const wrapper = mountQuestion({ question: { ...QUESTION, evidence: EVIDENCE } })
    const box = wrapper.get('[data-part="pre-evidence"]')
    expect(box.text()).toContain('이 코드 보기')
    expect(box.find('[data-part="pre-evidence-code"]').exists()).toBe(false)
    await box.get('button').trigger('click')
    expect(box.text()).toContain('StudyService.java:5')
    expect(box.get('[data-part="pre-evidence-code"]').text()).toContain(
      'studyMapper.insert(study);',
    )
    const follows = (a, b) =>
      Boolean(a.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING)
    expect(follows(box.element, wrapper.get('fieldset').element)).toBe(true)
  })

  it('AC33 근거가 없거나 결과 모드면 "이 코드 보기"가 없고, "확신해요"에는 뜻 툴팁이 있다', () => {
    const plain = mountQuestion()
    expect(plain.find('[data-part="pre-evidence"]').exists()).toBe(false)
    expect(plain.get('[data-role="confident-label"]').attributes('title')).toContain(
      '맞혀도 확신 없음이면 복습에 넣어요',
    )
    // UX-7 AC18: 뜻이 한 줄로 늘 보인다
    expect(plain.get('[data-role="confident-hint"]').text()).toBe(
      '확신 없이 맞힌 문항은 더 빨리 다시 나와요.',
    )
    const done = mountQuestion({
      question: { ...QUESTION, evidence: EVIDENCE },
      result: result(),
    })
    expect(done.find('[data-part="pre-evidence"]').exists()).toBe(false)
  })
})

describe('QuizQuestion 흐름 예측 문항 (UX-8 AC35)', () => {
  it('AC35 PREDICT_NEXT는 "흐름 예측" 머리 + 질문 + 코드 칸 + 4지 보기, 결과에도 코드가 남는다', () => {
    const question = {
      id: 903,
      no: 3,
      question: '이 코드 다음에 실행되는 곳은?',
      choices: [
        'TodoMapper.xml · insert',
        'TodoView.vue · addTodo',
        'TodoController.java · create',
        'AuthService.java · login',
      ],
      type: 'PREDICT_NEXT',
      code: 'public TodoResponse create() {\n    todoMapper.insert(todo);\n}',
    }
    const solving = mount(QuizQuestion, { props: { question } })
    // 질문 글이 이미 "이 코드 다음에 실행되는 곳은?"이라 머리는 유형 이름만 (같은 문장을 두 번 보이지 않는다)
    expect(solving.get('[data-part="predict-head"]').text()).toBe('흐름 예측')
    expect(solving.get('[data-part="question"]').text()).toBe('이 코드 다음에 실행되는 곳은?')
    expect(solving.get('[data-part="code"]').text()).toContain('todoMapper.insert(todo);')
    expect(solving.findAll('input[name="q-903"]')).toHaveLength(4)

    const done = mount(QuizQuestion, {
      props: {
        question,
        result: {
          ...result({ questionId: 903, choices: question.choices }),
          type: 'PREDICT_NEXT',
          code: question.code,
        },
      },
      global: { stubs: { ConceptCard: true } },
    })
    expect(done.get('[data-part="code"]').text()).toContain('todoMapper.insert(todo);')
    expect(done.find('[data-part="predict-head"]').exists()).toBe(true)
  })
})
