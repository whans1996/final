import { beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import AnswerMatch from '@/components/interview/AnswerMatch.vue'
import InterviewQuestionCard from '@/components/interview/InterviewQuestionCard.vue'
import { question } from './fixtures'

// FR-1f가 말하기 방 부품(FR-1e)에 더한 두 가지: 질문 카드의 "자소서" 표시(AC67), 대조 결과의 자소서 일치 한 줄(AC68)
vi.mock('@/api/reviewPlans', () => ({ bulkAddReviewPlans: vi.fn() }))
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

const Blank = { template: '<div />' }

async function mountWith(component, props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: Blank },
      { path: '/concepts/:id', name: 'concept-detail', component: Blank },
      { path: '/:rest(.*)*', component: Blank },
    ],
  })
  await router.push('/analyses/42')
  await router.isReady()
  return mount(component, { props, global: { plugins: [router] } })
}

function rubric(consistency) {
  return { evidence: 3, why: 3, tradeoff: 2, delivery: null, total: 62, consistency }
}

beforeEach(() => {
  setActivePinia(createPinia())
})

describe('자소서 면접 질문 표시 (FR-1f AC67·AC68)', () => {
  it('AC67 자소서 문장에서 만든 질문은 "자소서 n번 문장" 표시가 붙고 일반 질문에는 없다', async () => {
    const cover = await mountWith(InterviewQuestionCard, {
      question: question({ coverLetterId: 31, coverLetterSentenceNo: 2 }),
      analysisId: 42,
    })
    expect(cover.get('[data-cover-letter-chip="31"]').text()).toBe('자소서 2번 문장')

    const plain = await mountWith(InterviewQuestionCard, {
      question: question({ coverLetterId: null, coverLetterSentenceNo: null }),
      analysisId: 42,
    })
    expect(plain.find('[data-cover-letter-chip]').exists()).toBe(false)
  })

  it.each([
    ['SAME', '자소서와 같은 이야기'],
    ['PARTIAL', '자소서와 일부만 같은 이야기'],
    ['DIFFERENT', '자소서와 다른 이야기'],
  ])('AC68 대조 결과에 자소서 일치 %s를 글자로 보인다', async (value, label) => {
    const wrapper = await mountWith(AnswerMatch, {
      answer: { id: 901, status: 'DONE', claims: [], rubric: rubric(value) },
      question: question({ coverLetterId: 31, coverLetterSentenceNo: 1 }),
      analysisId: 42,
    })

    const line = wrapper.get('[data-role="consistency"]')
    expect(line.attributes('data-consistency')).toBe(value)
    expect(line.text()).toContain(label)
  })

  it('AC68 자소서 질문이 아니면(consistency 없음) 일치 줄을 그리지 않는다', async () => {
    const wrapper = await mountWith(AnswerMatch, {
      answer: { id: 901, status: 'DONE', claims: [], rubric: rubric(null) },
      question: question(),
      analysisId: 42,
    })

    expect(wrapper.find('[data-section="rubric"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="consistency"]').exists()).toBe(false)
  })
})
