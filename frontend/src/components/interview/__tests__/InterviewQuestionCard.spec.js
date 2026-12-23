import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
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
      { path: '/analyses/:id/learn/:unitId', component: { template: '<div />' } },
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
      '■코드로 확인TodoController.java:12–30코드 보기',
      '■코드로 확인TodoService.java:7코드 보기',
    ])
    expect(chips[0].attributes('title')).toBe('src/main/java/todo/TodoController.java:12–30')
    expect(chips[0].get('[data-kind="code"]').attributes('data-grade')).toBe('CODE')
    expect(chips[0].attributes('href')).toBe('/analyses/42/map?tab=files&file=101&lines=12-30')
    expect(chips[1].attributes('href')).toBe('/analyses/42/map?tab=files&file=102&lines=7')
  })

  it('AC13 관련 카드는 카드 상세로 가고, 없으면 영역이 없다', async () => {
    const { wrapper } = await mountCard()

    const concept = wrapper.find('[data-concept="12"]')
    expect(concept.text()).toBe('계층형 아키텍처')
    expect(concept.attributes('href')).toBe('/concepts/12')

    const { wrapper: empty } = await mountCard(question({ concepts: [] }))
    expect(empty.text()).not.toContain('관련 카드')
  })

  it('AU-1 AC46 근거는 층 막대 없이 파일 3개까지 이름·줄 범위·"코드 보기"로 보인다', async () => {
    const ev = (fileId, name, startLine) => ({
      fileId,
      path: `src/main/java/todo/${name}`,
      startLine,
      endLine: startLine + 2,
    })
    const { wrapper } = await mountCard(
      question({
        evidence: [
          ev(101, 'A.java', 1),
          ev(102, 'B.java', 5),
          ev(103, 'C.java', 9),
          ev(104, 'D.java', 3),
        ],
      }),
    )
    const chips = wrapper.findAll('[data-evidence]')
    expect(chips).toHaveLength(3)
    expect(chips.map((c) => c.get('[data-role="view-code"]').text())).toEqual([
      '코드 보기',
      '코드 보기',
      '코드 보기',
    ])
    expect(wrapper.find('[data-section="evidence-layers"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="layer-stack"]').exists()).toBe(false)
  })

  it('AU-1 AC42 분류는 유형 라벨이고, 유형이 없는 옛 질문은 범주로 매핑한다', async () => {
    const { wrapper } = await mountCard(question({ type: 'TROUBLESHOOT' }), {
      collapsible: true,
    })
    expect(wrapper.get('[data-role="question-type"]').text()).toBe('문제 해결')
    const { wrapper: old } = await mountCard(question({ category: 'NOT_MINE', type: undefined }), {
      collapsible: true,
    })
    expect(old.get('[data-role="question-type"]').text()).toBe('기초 개념')
  })

  it('NU-3 AC27 접을 수 있는 카드는 접히면 번호·분류·질문 첫 줄·답 상태 모양만 보이고 누르면 펼쳐진다', async () => {
    const { wrapper } = await mountCard(
      question({ question: '첫 줄 질문\n둘째 줄 설명', answers: [] }),
      { collapsible: true, defaultOpen: false, number: 3 },
    )
    const toggle = wrapper.get('[data-action="toggle-question"]')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(toggle.text()).toContain('Q3')
    expect(toggle.text()).toContain('설계 이유')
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
    expect(wrapper.find('[data-section="evidence"]').exists()).toBe(true)
  })
})

describe('InterviewQuestionCard 흐름 칩 (UX-8 AC37)', () => {
  it('AC37 flowUnitId가 있는 질문은 "로그인 흐름" 칩이 붙고 그 분석의 그 흐름(배우기 방 /learn/:unitId, #604)으로 간다', async () => {
    const { wrapper, router } = await mountCard(question({ flowUnitId: 41 }), {
      flowTitles: { 41: '로그인' },
    })

    const chip = wrapper.get('[data-flow-chip="41"]')
    expect(chip.text()).toBe('로그인 흐름 →')
    await chip.trigger('click')
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn/41'))
  })

  it('AC37 흐름 이름을 모르면 "흐름 보기", flowUnitId가 없으면 칩이 없다', async () => {
    const { wrapper } = await mountCard(question({ flowUnitId: 41 }))
    expect(wrapper.get('[data-flow-chip="41"]').text()).toBe('흐름 보기 →')

    const { wrapper: plain } = await mountCard(question({ flowUnitId: null }))
    expect(plain.find('[data-flow-chip]').exists()).toBe(false)
  })

  it('UX18 AC17 한 문제 보기는 캐릭터가 묻고, 근거 코드가 여럿이면 첫 코드만 두고 버튼으로 편다', async () => {
    const evidence = [
      { fileId: 1, path: 'a/A.java', startLine: 1, endLine: 2 },
      { fileId: 2, path: 'b/B.java', startLine: 3, endLine: 4 },
    ]
    const { wrapper } = await mountCard(question({ evidence }), { forceOpen: true })
    await flushPromises()
    expect(wrapper.find('[data-buddy], svg').exists()).toBe(true)
    expect(wrapper.text()).toContain('A.java:1–2')
    expect(wrapper.text()).not.toContain('B.java:3–4')
    await wrapper.get('[data-action="more-evidence"]').trigger('click')
    expect(wrapper.text()).toContain('B.java:3–4')
  })
})
