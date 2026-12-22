import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewTab from '@/components/interview/InterviewTab.vue'
import * as aiUsageApi from '@/api/aiUsage'
import * as interviewsApi from '@/api/interviews'
import { usage } from '@/components/usage/__tests__/fixtures'
import { answer, interview, question } from './fixtures'

// FR-1f AC67: 자소서 문장에서 만든 질문이 말하기 방 목록에 들어가 답할 수 있다 (FR-1e 화면에 더한 경우만 본다)
vi.mock('@/api/interviews')
vi.mock('@/api/analyses')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

const Blank = { template: '<div />' }

async function mountTab() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: Blank },
      { path: '/concepts/:id', name: 'concept-detail', component: Blank },
      { path: '/:rest(.*)*', component: Blank },
    ],
  })
  await router.push('/analyses/42/talk')
  await router.isReady()
  const wrapper = mount(InterviewTab, {
    props: { analysisId: 42 },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

function coverQuestion(partial = {}) {
  return question({
    id: 501,
    category: 'TECH_CHOICE',
    question: '댓글 기능에서 트랜잭션 범위를 어떻게 정했나요?',
    coverLetterId: 31,
    coverLetterSentenceNo: 1,
    ...partial,
  })
}

beforeEach(() => {
  vi.resetAllMocks()
  setActivePinia(createPinia())
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('InterviewTab 자소서 질문 (FR-1f AC67)', () => {
  it('AC67 면접 묶음을 만든 적 없어도(NONE) 자소서 질문을 "자소서" 표시와 함께 보이고 답할 수 있다', async () => {
    vi.mocked(interviewsApi.fetchInterview).mockResolvedValue(
      interview({ status: 'NONE', questions: [coverQuestion()] }),
    )

    const wrapper = await mountTab()

    // 프로젝트 질문 만들기 안내는 그대로 남는다
    expect(wrapper.find('[data-state="none"] [data-action="create"]').exists()).toBe(true)
    expect(wrapper.get('[data-message="previous-set"]').text()).toContain(
      '자소서 문장에서 만든 질문이에요',
    )
    const card = wrapper.get('[data-previous]')
    expect(card.text()).toContain('댓글 기능에서 트랜잭션 범위를 어떻게 정했나요?')
    expect(card.get('[data-cover-letter-chip="31"]').text()).toBe('자소서 1번 문장')
    expect(card.find('textarea').exists()).toBe(true)
  })

  it('AC67 프로젝트 질문을 다시 만드는 중(PENDING)에도 자소서 질문에는 답할 수 있고 다른 질문은 읽기 전용이다', async () => {
    vi.mocked(interviewsApi.fetchInterview).mockResolvedValue(
      interview({
        status: 'PENDING',
        questions: [
          question({ id: 301, answers: [answer({ id: 901 })] }),
          coverQuestion({ answers: [answer({ id: 902, questionId: 501 })] }),
        ],
        answeredQuestionCount: 2,
      }),
    )

    const wrapper = await mountTab()

    // 질문 카드마다 data-question(번호)가 붙는다: 자소서 표시가 있는 카드만 다시 답하기가 열린다
    const cards = wrapper.findAll('[data-previous] [data-question]')
    const cover = cards.filter((c) => c.find('[data-cover-letter-chip]').exists())
    const plain = cards.filter((c) => !c.find('[data-cover-letter-chip]').exists())
    expect(cover).toHaveLength(1)
    expect(plain).toHaveLength(1)
    expect(cover[0].find('[data-action="answer-again"]').exists()).toBe(true)
    expect(plain[0].find('[data-action="answer-again"]').exists()).toBe(false)
  })
})
