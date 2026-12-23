import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import sample from '../sample.json'
import LandingQuiz from '../LandingQuiz.vue'
import { SIGNUP_TO } from '../links'

const stubs = { RouterLink: { props: ['to'], template: '<a :href="to"><slot /></a>' } }
const mountQuiz = () => mount(LandingQuiz, { props: { quiz: sample.quiz }, global: { stubs } })
const gradeButton = (w) => w.get('[data-action="grade"]')
const wrongIndex = sample.quiz.answerIndex === 0 ? 1 : 0

describe('LandingQuiz (LP-1 AC10)', () => {
  it('AC10 문제와 선지를 보이고, 고르기 전에는 "채점하기"가 비활성이다', async () => {
    const w = mountQuiz()

    expect(w.text()).toContain(sample.quiz.question)
    expect(w.findAll('input[type="radio"]')).toHaveLength(sample.quiz.choices.length)
    expect(gradeButton(w).attributes('disabled')).toBeDefined()

    await w.findAll('input[type="radio"]')[0].trigger('change')
    expect(gradeButton(w).attributes('disabled')).toBeUndefined()
  })

  it('AC10 정답을 고르고 채점하면 서버 없이 정답·해설을 보인다', async () => {
    const w = mountQuiz()
    await w.get(`[data-choice="${sample.quiz.answerIndex}"] input`).trigger('change')
    await gradeButton(w).trigger('click')

    expect(w.get('[data-result]').text()).toBe('정답')
    expect(w.get('[data-answer]').attributes('data-choice')).toBe(String(sample.quiz.answerIndex))
    expect(w.get('[data-part="explanation"]').text()).toBe(sample.quiz.explanation)
    expect(w.find('[data-action="grade"]').exists()).toBe(false)
  })

  it('AC10 오답이면 오답과 내 답·정답을 함께 보인다', async () => {
    const w = mountQuiz()
    await w.get(`[data-choice="${wrongIndex}"] input`).trigger('change')
    await gradeButton(w).trigger('click')

    expect(w.get('[data-result]').text()).toBe('오답')
    expect(w.get('[data-selected]').attributes('data-choice')).toBe(String(wrongIndex))
    expect(w.get('[data-answer]').attributes('data-choice')).toBe(String(sample.quiz.answerIndex))
  })

  it('AC10 채점 뒤 "다시 풀기"는 선택을 지우고 "내 코드로 퀴즈 만들기"는 가입 링크다', async () => {
    const w = mountQuiz()
    await w.get(`[data-choice="${wrongIndex}"] input`).trigger('change')
    await gradeButton(w).trigger('click')

    const signup = w.get('[data-action="quiz-signup"]')
    expect(signup.attributes('href')).toBe(SIGNUP_TO)
    expect(signup.text()).toContain('내 코드로 퀴즈 만들기')

    await w.get('[data-action="retry-quiz"]').trigger('click')
    expect(w.find('[data-result]').exists()).toBe(false)
    expect(w.findAll('input[type="radio"]').every((r) => !r.element.checked)).toBe(true)
    expect(gradeButton(w).attributes('disabled')).toBeDefined()
  })
})
