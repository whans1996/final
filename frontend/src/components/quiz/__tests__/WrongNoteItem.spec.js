import { afterEach, describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import WrongNoteItem from '@/components/quiz/WrongNoteItem.vue'

// NU-2 AC2: 공백 없는 긴 경로 보기가 390에서 페이지를 가로로 밀지 않게 줄바꿈한다
const LONG = 'src/main/resources/mapper/ArticleMapper.xml의insert문이글을저장한다'

const wrappers = []
afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
})

function mountItem(partial) {
  const wrapper = mount(WrongNoteItem, {
    props: {
      item: {
        questionId: 22,
        quizId: 3,
        analysisId: 7,
        analysisTitle: 'JWT 기반 인증',
        question: LONG,
        choices: [LONG, LONG + '2', 'c', 'd'],
        selectedIndex: 1,
        answerIndex: 0,
        explanation: LONG,
        wrongCount: 2,
        lastAnsweredAt: '2026-11-30T21:14:03+09:00',
        type: 'MCQ',
        code: null,
        ...partial,
      },
    },
    global: { stubs: { RouterLink: RouterLinkStub, QuizQuestionReport: true } },
  })
  wrappers.push(wrapper)
  return wrapper
}

describe('WrongNoteItem 긴 보기 줄바꿈 (NU-2 AC2)', () => {
  it('NU-2 AC2 질문·보기(내 오답 포함)·해설이 공백 없이 길어도 줄바꿈된다', () => {
    const wrapper = mountItem()
    expect(wrapper.find('[data-part="question"]').classes()).toContain('wrap-anywhere')
    const rows = wrapper.findAll('li[data-choice]')
    expect(rows[0].find('[data-part="choice-text"]').classes()).toContain('wrap-anywhere')
    expect(rows[1].find('.wrap-anywhere').text()).toContain(LONG + '2')
  })
})

describe('WrongNoteItem 근거 링크·틀린 횟수 (NU-3 AC5)', () => {
  const EVIDENCE = {
    path: 'src/study/StudyService.java',
    quote: 'studyMapper.insert(study);',
    fileId: 412,
    startLine: 31,
    endLine: 32,
  }

  it('AC5 evidence가 있으면 해설 아래에 근거 링크가, 문항 위에 "이 문항 다시 풀기"가 있다 (UX-17)', () => {
    const wrapper = mountItem({ evidence: EVIDENCE })
    const actions = wrapper.get('[data-role="wrong-actions"]')
    expect(wrapper.find('[data-action="retry-quiz"]').exists()).toBe(true)
    const link = actions.get('[data-action="open-evidence"]')
    expect(link.text()).toContain('StudyService.java:31–32')
    const to = wrapper
      .findAllComponents(RouterLinkStub)
      .find((c) => c.attributes('data-action') === 'open-evidence')
      .props('to')
    expect(to).toBe('/analyses/7/map?tab=files&file=412&lines=31-32')
  })

  it('AC5 evidence가 없으면 근거 링크가 없다', () => {
    const wrapper = mountItem({ evidence: null })
    expect(wrapper.find('[data-action="open-evidence"]').exists()).toBe(false)
  })

  it('AC5 틀린 횟수는 빨간 글자가 아니라 회색 보조 글자 "틀린 횟수 n"이다', () => {
    const wrapper = mountItem({ wrongCount: 3 })
    const count = wrapper.get('[data-part="wrong-count"]')
    expect(count.text()).toBe('틀린 횟수 3')
    expect(count.classes()).not.toContain('text-pen')
    expect(count.classes()).not.toContain('font-bold')
    expect(count.classes()).toContain('text-text-muted')
  })
})

describe('WrongNoteItem 흐름 예측 문항 (UX-8 AC35)', () => {
  it('AC35 오답 노트의 PREDICT_NEXT 문항도 머리 한 줄과 코드 칸을 보인다', () => {
    const wrapper = mountItem({
      type: 'PREDICT_NEXT',
      question: '이 코드 다음에 실행되는 곳은?',
      code: 'todoMapper.insert(todo);',
    })

    expect(wrapper.get('[data-part="predict-head"]').text()).toBe('흐름 예측')
    expect(wrapper.get('[data-part="question"]').text()).toBe('이 코드 다음에 실행되는 곳은?')
    expect(wrapper.get('[data-part="code"]').text()).toContain('todoMapper.insert(todo);')
  })
})
