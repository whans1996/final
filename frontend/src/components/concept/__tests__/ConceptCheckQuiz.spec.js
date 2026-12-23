import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import ConceptCheckQuiz from '@/components/concept/ConceptCheckQuiz.vue'
import * as conceptsApi from '@/api/concepts'
import * as reviewPlansApi from '@/api/reviewPlans'
import { useAuthStore } from '@/stores/auth'

vi.mock('@/api/concepts')
vi.mock('@/api/reviewPlans')

const CHECK = {
  conceptId: 12,
  question: "다음 중 'Base64 인코딩'을 설명한 것은?",
  choices: [
    { conceptId: 31, name: '해시 함수', text: '○○는 고정 길이 값으로 바꾼다.' },
    { conceptId: 12, name: 'Base64 인코딩', text: '○○는 바이너리를 64개 문자로 바꾼다.' },
    { conceptId: 40, name: 'UTF-8', text: '○○은 1~4바이트로 바꾼다.' },
  ],
}

function apiError(status, data) {
  return Object.assign(new Error('request failed'), { response: { status, data } })
}

async function mountQuiz({ loggedIn = false } = {}) {
  setActivePinia(createPinia())
  if (loggedIn) {
    useAuthStore().setSession({
      accessToken: 'a',
      user: { id: 1, nickname: 'n', level: 'JUNIOR', role: 'USER' },
    })
  }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<div />' } }],
  })
  const wrapper = mount(ConceptCheckQuiz, {
    props: { conceptId: 12, summary: 'Base64는 바이너리를 64개 문자로 바꾼다.' },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

const radio = (wrapper, id) => wrapper.find(`[data-choice="${id}"] input[type="radio"]`)

describe('ConceptCheckQuiz (WP-13a AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    conceptsApi.fetchConceptCheck.mockResolvedValue(CHECK)
  })

  it('AC14 질문과 보기 글을 라디오 묶음으로 보이고 답하기 전에는 카드 이름을 숨긴다', async () => {
    const wrapper = await mountQuiz()

    expect(conceptsApi.fetchConceptCheck).toHaveBeenCalledWith(12)
    expect(wrapper.find('legend').text()).toBe(CHECK.question)
    expect(wrapper.findAll('input[type="radio"]')).toHaveLength(3)
    expect(wrapper.text()).not.toContain('해시 함수')
    expect(wrapper.find('[data-field="choice-name"]').exists()).toBe(false)
  })

  it('AC14 정답을 고르면 정답을 알리고 보기마다 이름·링크, 정답 보기는 가리지 않은 요약', async () => {
    const wrapper = await mountQuiz()

    await radio(wrapper, 12).setValue()
    await flushPromises()

    const live = wrapper.find('[data-message="check-result"]')
    expect(live.attributes('aria-live')).toBe('polite')
    expect(live.text()).toBe('정답이에요.')
    expect(wrapper.find('[data-choice="31"] a').attributes('href')).toBe('/concepts/31')
    expect(wrapper.find('[data-choice="31"] [data-field="choice-name"]').text()).toContain(
      '해시 함수',
    )
    expect(wrapper.find('[data-choice="12"] [data-field="choice-text"]').text()).toBe(
      'Base64는 바이너리를 64개 문자로 바꾼다.',
    )
    expect(wrapper.find('[data-action="check-add-review"]').exists()).toBe(false)
  })

  it('UX-7 AC23 답하기 전에는 ○○가 이름을 가린 자리라는 한 줄 뜻이 보인다', async () => {
    conceptsApi.fetchConceptCheck.mockResolvedValue(CHECK)
    const wrapper = await mountQuiz()
    expect(wrapper.get('[data-role="mask-hint"]').text()).toContain('이름을 가린 자리')
  })

  it('ST-1 보기 글·가리지 않은 요약의 백틱은 코드로 보인다', async () => {
    conceptsApi.fetchConceptCheck.mockResolvedValue({
      ...CHECK,
      choices: CHECK.choices.map((c) =>
        c.conceptId === 31 ? { ...c, text: '`○○`는 고정 길이 값으로 바꾼다.' } : c,
      ),
    })
    const wrapper = await mountQuiz()
    expect(wrapper.find('[data-choice="31"] [data-field="choice-text"] code').text()).toBe('○○')

    await wrapper.setProps({ summary: '`Base64`는 바이너리를 64개 문자로 바꾼다.' })
    await radio(wrapper, 12).setValue()
    await flushPromises()
    const text = wrapper.find('[data-choice="12"] [data-field="choice-text"]')
    expect(text.find('code').text()).toBe('Base64')
    expect(text.text()).not.toContain('`')
  })

  it('AC14 틀리면 정답을 알리고 다시 풀기로 처음 상태로 돌린다', async () => {
    const wrapper = await mountQuiz()

    await radio(wrapper, 31).setValue()
    expect(wrapper.find('[data-message="check-result"]').text()).toBe(
      "아쉬워요. 정답은 'Base64 인코딩'예요.",
    )
    expect(wrapper.find('[data-choice="31"]').attributes('data-result')).toBe('picked')
    expect(wrapper.find('[data-choice="12"]').attributes('data-result')).toBe('answer')
    // 비회원에게는 복습에 담기가 없다
    expect(wrapper.find('[data-action="check-add-review"]').exists()).toBe(false)

    await wrapper.find('[data-action="retry-quiz"]').trigger('click')
    expect(wrapper.find('[data-message="check-result"]').text()).toBe('')
    expect(radio(wrapper, 31).element.checked).toBe(false)
    expect(radio(wrapper, 31).attributes('disabled')).toBeUndefined()
  })

  it('AC14 회원이 틀리면 "복습에 담기"가 복습 계획을 만든다', async () => {
    reviewPlansApi.addReviewPlan.mockResolvedValue({ id: 1, planDate: '2026-12-08' })
    const wrapper = await mountQuiz({ loggedIn: true })

    await radio(wrapper, 40).setValue()
    await wrapper.find('[data-action="check-add-review"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.addReviewPlan).toHaveBeenCalledWith({ conceptId: 12 })
    expect(wrapper.find('[data-message="check-review-added"]').text()).toContain('12월 8일')
  })

  it('AC14 이미 담긴 카드면 서버 오류 문구를 그대로 보인다', async () => {
    reviewPlansApi.addReviewPlan.mockRejectedValue(
      apiError(409, { code: 'REVIEW_409', message: '이미 그날 복습 계획에 있는 카드예요.' }),
    )
    const wrapper = await mountQuiz({ loggedIn: true })

    await radio(wrapper, 40).setValue()
    await wrapper.find('[data-action="check-add-review"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('이미 그날 복습 계획에 있는 카드예요.')
  })

  it('AC14 보기가 2개보다 적으면 절이 없다', async () => {
    conceptsApi.fetchConceptCheck.mockResolvedValue({ ...CHECK, choices: [CHECK.choices[1]] })
    const wrapper = await mountQuiz()

    expect(wrapper.find('[data-section="check"]').exists()).toBe(false)
  })

  it('AC14 불러오지 못하면 절 안에 오류와 다시 시도 버튼만 보인다', async () => {
    conceptsApi.fetchConceptCheck
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류입니다.' }))
      .mockResolvedValueOnce(CHECK)
    const wrapper = await mountQuiz()

    expect(wrapper.find('[data-section="check"] [role="alert"]').text()).toBe('서버 오류입니다.')
    expect(wrapper.find('input[type="radio"]').exists()).toBe(false)
    await wrapper.find('[data-action="retry-check"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('input[type="radio"]')).toHaveLength(3)
  })
})
