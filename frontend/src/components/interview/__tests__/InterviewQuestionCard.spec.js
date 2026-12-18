import { beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewQuestionCard from '@/components/interview/InterviewQuestionCard.vue'
import { question } from './fixtures'
import { createPinia, setActivePinia } from 'pinia'
import * as aiUsageApi from '@/api/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'

async function mountCard(q = question(), props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
    ],
  })
  await router.push('/analyses/42?tab=interview')
  await router.isReady()
  const wrapper = mount(InterviewQuestionCard, {
    props: { question: q, analysisId: 42, ...props },
    global: { plugins: [router] },
  })
  return { wrapper, router }
}

// resetAllMocks 뒤에도 기본 사용량을 돌려주게 구현을 vi.fn에 둔다 (Vitest는 reset 때 원래 구현으로 되돌린다)
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

// F-28a: 남은 AI 횟수 store가 마운트 때 사용량을 부른다
beforeEach(() => {
  setActivePinia(createPinia())
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('InterviewQuestionCard (I-1a AC13)', () => {
  it('AC13 번호와 질문을 보이고 핵심 포인트는 눌러야 펼쳐진다', async () => {
    const { wrapper } = await mountCard()

    expect(wrapper.text()).toContain('Q1.')
    expect(wrapper.text()).toContain('controller·service·mapper로 나눈 이유')
    expect(wrapper.find('[data-points]').exists()).toBe(false)
    const toggle = wrapper.find('[data-action="toggle-points"]')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(toggle.text()).toBe('핵심 포인트 보기')

    await toggle.trigger('click')

    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(wrapper.findAll('[data-points] li').map((l) => l.text())).toEqual([
      '컨트롤러는 요청 검증만 한다',
      '서비스가 트랜잭션을 맡는다',
    ])
    await toggle.trigger('click')
    expect(wrapper.find('[data-points]').exists()).toBe(false)
  })

  it('AC13 NU-3 AC28 근거 칩은 파일이름:a–b로 짧게(전체 경로는 title) 보이고 파일 탭의 그 줄들로 가는 링크다', async () => {
    const { wrapper } = await mountCard()

    const chips = wrapper.findAll('[data-evidence]')
    // NU-1g AC-T2: 칩 앞에 `■ 코드로 확인` 표시가 붙는다
    expect(chips.map((c) => c.text())).toEqual([
      '■코드로 확인TodoController.java:12–30',
      '■코드로 확인TodoService.java:7',
    ])
    expect(chips[0].attributes('title')).toBe('src/main/java/todo/TodoController.java:12–30')
    expect(chips[0].get('[data-kind="code"]').attributes('data-grade')).toBe('CODE')
    expect(chips[0].attributes('href')).toBe('/analyses/42?tab=files&file=101&lines=12-30')
    expect(chips[1].attributes('href')).toBe('/analyses/42?tab=files&file=102&lines=7')
  })

  it('AC13 관련 카드는 카드 상세로 가고, 없으면 영역이 없다', async () => {
    const { wrapper } = await mountCard()

    const concept = wrapper.find('[data-concept="12"]')
    expect(concept.text()).toBe('계층형 아키텍처')
    expect(concept.attributes('href')).toBe('/concepts/12')

    const { wrapper: empty } = await mountCard(question({ concepts: [] }))
    expect(empty.text()).not.toContain('관련 카드')
  })

  it('NU-3 AC28 근거 층 막대(LayerStack)에 근거 파일이 있는 층만 파일이 놓이고 범례 한 줄이 있다', async () => {
    const { wrapper } = await mountCard(
      question({
        evidence: [
          { fileId: 102, path: 'src/main/java/todo/TodoService.java', startLine: 7, endLine: 7 },
          {
            fileId: 103,
            path: 'src/main/java/todo/TodoServiceImpl.java',
            startLine: 1,
            endLine: 9,
          },
        ],
      }),
    )
    const section = wrapper.get('[data-section="evidence-layers"]')
    expect(section.find('[data-role="layer-stack"]').exists()).toBe(true)
    expect(section.get('[data-role="layer-legend"]').text()).toBe(
      '근거 2곳 모두 서비스 층에 있어요',
    )

    const { wrapper: mixed } = await mountCard()
    expect(mixed.get('[data-role="layer-legend"]').text()).toBe('근거 2곳: 컨트롤러 1 · 서비스 1')
  })

  it('NU-3 AC28 근거가 없으면 층 막대와 범례가 없다', async () => {
    const { wrapper } = await mountCard(question({ evidence: [] }))
    expect(wrapper.find('[data-section="evidence-layers"]').exists()).toBe(false)
  })

  it('NU-3 AC27 접을 수 있는 카드는 접히면 번호·분류·질문 첫 줄·답 상태 모양만 보이고 누르면 펼쳐진다', async () => {
    const { wrapper } = await mountCard(
      question({ question: '첫 줄 질문\n둘째 줄 설명', answers: [] }),
      { collapsible: true, defaultOpen: false, number: 3 },
    )
    const toggle = wrapper.get('[data-action="toggle-question"]')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(toggle.text()).toContain('Q3')
    expect(toggle.text()).toContain('구조')
    expect(toggle.text()).toContain('첫 줄 질문')
    expect(toggle.text()).not.toContain('둘째 줄 설명')
    expect(wrapper.get('[data-answer-state]').attributes('data-answer-state')).toBe('NONE')
    expect(wrapper.get('[data-answer-state]').text()).toBe('–답 없음')
    expect(wrapper.get('[data-part="question-body"]').attributes('style')).toContain(
      'display: none',
    )

    await toggle.trigger('click')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(wrapper.get('[data-part="question-body"]').attributes('style') ?? '').not.toContain(
      'display: none',
    )
    expect(wrapper.find('[data-section="evidence-layers"]').exists()).toBe(true)
  })
})
