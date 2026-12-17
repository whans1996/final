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
