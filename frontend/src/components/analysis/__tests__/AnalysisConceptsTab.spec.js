import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import AnalysisConceptsTab from '@/components/analysis/AnalysisConceptsTab.vue'
import * as analysesApi from '@/api/analyses'
import * as conceptsApi from '@/api/concepts'
import * as reviewPlansApi from '@/api/reviewPlans'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/concepts')
vi.mock('@/api/reviewPlans')

function item(partial) {
  return {
    concept: {
      id: 12,
      name: '의존성 주입 (DI)',
      category: 'spring',
      difficulty: 'BEGINNER',
      summary: '스프링 컨테이너가 의존 객체를 넣어 줘요.',
      avgRating: 4.5,
      wishCount: 3,
    },
    fileId: 102,
    filePath: 'src/main/java/com/example/todo/TodoService.java',
    lineHint: 'L8-L15',
    contextNote: '생성자로 TodoMapper를 받습니다.',
    ...partial,
  }
}

async function mountTab() {
  const wrapper = mount(AnalysisConceptsTab, {
    props: { analysisId: 42 },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

describe('AnalysisConceptsTab (F-08)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC8 개념 목록을 1회 불러와 카드와 위치·맥락을 보여 준다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        item(),
        item({
          concept: { ...item().concept, id: 40, name: 'JWT 기반 인증' },
          fileId: null,
          filePath: null,
          lineHint: null,
          contextNote: '설정 파일에서 JWT 필터를 등록해요.',
        }),
      ],
      pendingCount: 0,
    })

    const wrapper = await mountTab()

    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledTimes(1)
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledWith(42)
    const items = wrapper.findAll('[data-concept-item]')
    expect(items).toHaveLength(2)
    const links = wrapper.findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.props('to'))).toEqual(['/concepts/12', '/concepts/40'])
    expect(items[0].find('[data-action="open-file"]').text()).toContain(
      'src/main/java/com/example/todo/TodoService.java',
    )
    expect(items[0].find('[data-action="open-file"]').text()).toContain('· L8-L15')
    expect(items[0].find('[data-role="note"]').text()).toBe('생성자로 TodoMapper를 받습니다.')
    // fileId가 없으면 위치 줄을 그리지 않는다
    expect(items[1].find('[data-action="open-file"]').exists()).toBe(false)
    expect(items[1].find('[data-role="note"]').text()).toBe('설정 파일에서 JWT 필터를 등록해요.')
    expect(wrapper.find('[data-message="pending"]').exists()).toBe(false)
  })

  it('UC-8 AC6 개념 탭 맨 위에 학습 경로가 있고, 경로를 못 읽으면 구획만 빠지고 목록은 그대로다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [item()], pendingCount: 0 })
    analysesApi.fetchLearningPath.mockResolvedValue({
      steps: [
        {
          order: 1,
          stage: 1,
          origin: 'CODE',
          concept: item().concept,
          fileId: null,
          filePath: null,
          lineHint: null,
          startLine: null,
          endLine: null,
          prerequisiteIds: [],
          status: 'TODO',
        },
      ],
      nextConceptId: item().concept.id,
      total: 1,
      learned: 0,
    })
    let wrapper = await mountTab()
    expect(analysesApi.fetchLearningPath).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-section="learning-path"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-concept-item]')).toHaveLength(1)

    analysesApi.fetchLearningPath.mockRejectedValue(new Error('boom'))
    wrapper = await mountTab()
    expect(wrapper.find('[data-section="learning-path"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-concept-item]')).toHaveLength(1)
  })

  it('UX18 AC14 학습 경로에서 배운 개념은 표지판이 느낌표, 아직이면 물음표다', async () => {
    const other = { ...item().concept, id: 40, name: 'JWT 기반 인증' }
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item(), item({ concept: other })],
      pendingCount: 0,
    })
    const step = { order: 1, origin: 'CODE', concept: item().concept, status: 'LEARNED' }
    analysesApi.fetchLearningPath.mockResolvedValue({ steps: [step], nextConceptId: null })
    const wrapper = await mountTab()
    const signs = wrapper
      .findAll('[data-concept-item]')
      .map((row) => row.getComponent({ name: 'WaySign' }).props('known'))
    expect(signs).toEqual([true, false])
  })

  it('AC8 위치를 누르면 select-file로 fileId를 알린다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [item()], pendingCount: 0 })

    const wrapper = await mountTab()
    await wrapper.find('[data-action="open-file"]').trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[102, null]])
  })

  it('AC8 줄 위치가 없으면 경로만, 맥락이 없으면 맥락 줄을 건너뛴다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item({ lineHint: null, contextNote: null })],
      pendingCount: 0,
    })

    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="open-file"]').text()).not.toContain('·')
    expect(wrapper.find('[data-role="note"]').exists()).toBe(false)
  })

  it('AC8 pendingCount가 있으면 검수 대기 안내를, 목록이 비면 빈 상태를 보여 준다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [], pendingCount: 2 })

    const wrapper = await mountTab()

    expect(wrapper.find('[data-message="pending"]').text()).toBe(
      '새 개념 2개는 관리자 검수 후 카드로 공개돼요.',
    )
    expect(wrapper.text()).toContain('이 분석에서 연결된 개념 카드가 없어요.')
  })

  it('AC9 로딩 중 문구를 보여 주고, 실패하면 서버 message와 다시 시도 버튼으로 재요청한다', async () => {
    let resolve
    analysesApi.fetchAnalysisConcepts.mockReturnValueOnce(new Promise((r) => (resolve = r)))
    const wrapper = mount(AnalysisConceptsTab, {
      props: { analysisId: 42 },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(wrapper.text()).toContain('개념을 불러오는 중…')
    resolve({ items: [], pendingCount: 0 })
    await flushPromises()
    expect(wrapper.text()).not.toContain('개념을 불러오는 중…')

    analysesApi.fetchAnalysisConcepts.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '잠시 후 다시 시도해 주세요.' }),
    )
    const failed = await mountTab()
    expect(failed.find('[role="alert"]').text()).toBe('잠시 후 다시 시도해 주세요.')

    analysesApi.fetchAnalysisConcepts.mockResolvedValueOnce({ items: [item()], pendingCount: 0 })
    await failed.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(failed.find('[role="alert"]').exists()).toBe(false)
    expect(failed.findAll('[data-concept-item]')).toHaveLength(1)
  })
})

describe('AnalysisConceptsTab 직무 배지 (WP-8 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC24 내 직무와 이어지는 개념 행에만 "내 직무" 배지(체크 원 + 글자)를 붙인다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item(), item({ concept: { ...item().concept, id: 40, name: 'JWT 기반 인증' } })],
      pendingCount: 0,
    })
    const wrapper = mount(AnalysisConceptsTab, {
      props: { analysisId: 42, jobConceptIds: [40] },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    await flushPromises()

    const rows = wrapper.findAll('[data-concept-item]')
    expect(rows[0].find('[data-job-badge]').exists()).toBe(false)
    // AU-1 AC51: 표시는 글자 ■ 대신 체크 원 StateIcon
    expect(rows[1].find('[data-job-badge] [data-state-icon="done"]').exists()).toBe(true)
    expect(rows[1].find('[data-job-badge]').text()).toContain('내 직무')
  })

  it('AC24 job-focus가 없으면(기본값) 배지를 그리지 않는다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [item()], pendingCount: 0 })

    const wrapper = await mountTab()

    expect(wrapper.find('[data-job-badge]').exists()).toBe(false)
  })
})

describe('AnalysisConceptsTab 연결 숨기기·직접 연결 (WP-7b AC28)', () => {
  async function mountOwnerTab(owner = true) {
    const wrapper = mount(AnalysisConceptsTab, {
      props: { analysisId: 42, owner },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    await flushPromises()
    return wrapper
  }

  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('WP-7b AC28 주인이 아니면 숨기기·숨긴 연결·카드 연결이 없다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item({ source: 'AI' })],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    const wrapper = await mountOwnerTab(false)

    expect(wrapper.find('[data-action="hide-concept"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="hidden-concepts"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="link-concept"]').exists()).toBe(false)
  })

  it('UX-7 AC17 주인의 빼기 버튼은 "이 개념 빼기"다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item({ source: 'AI' })],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    const wrapper = await mountOwnerTab()
    expect(wrapper.get('[data-action="hide-concept"]').text()).toBe('이 개념 빼기')
  })

  it('WP-7b AC28 주인이 숨기기를 누르면 PATCH하고 받은 탭으로 바꾸며, 숨긴 연결에서 되살린다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item({ source: 'AI' })],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    analysesApi.hideConceptLink.mockResolvedValueOnce({
      items: [],
      pendingCount: 0,
      hiddenConcepts: [{ conceptId: 12, name: '의존성 주입 (DI)' }],
    })
    analysesApi.hideConceptLink.mockResolvedValueOnce({
      items: [item({ source: 'AI' })],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    const wrapper = await mountOwnerTab()

    await wrapper.find('[data-action="hide-concept"]').trigger('click')
    await flushPromises()

    expect(analysesApi.hideConceptLink).toHaveBeenCalledWith(42, 12, true)
    // 직무 강조(H3)도 연결을 따르므로 부모가 다시 부르게 알린다 (Codex 리뷰)
    expect(wrapper.emitted('links-changed')).toHaveLength(1)
    expect(wrapper.findAll('[data-concept-item]')).toHaveLength(0)
    const hidden = wrapper.find('[data-section="hidden-concepts"]')
    expect(hidden.text()).toContain('숨긴 연결 1개')

    await hidden.find('button[aria-expanded]').trigger('click')
    expect(hidden.text()).toContain('의존성 주입 (DI)')
    await wrapper.find('[data-action="restore-concept"]').trigger('click')
    await flushPromises()

    expect(analysesApi.hideConceptLink).toHaveBeenLastCalledWith(42, 12, false)
    expect(wrapper.findAll('[data-concept-item]')).toHaveLength(1)
    expect(wrapper.find('[data-section="hidden-concepts"]').exists()).toBe(false)
  })

  it('WP-7b AC28 직접 연결한 카드는 "직접 연결" 표시가 붙는다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        item({ source: 'MANUAL' }),
        item({ concept: { ...item().concept, id: 40 }, source: 'AI' }),
      ],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    const wrapper = await mountOwnerTab(false)

    const rows = wrapper.findAll('[data-concept-item]')
    expect(rows[0].find('[data-role="manual-link"]').text()).toBe('직접 연결')
    expect(rows[1].find('[data-role="manual-link"]').exists()).toBe(false)
  })

  it('WP-7b AC28 카드를 검색해 연결하면 POST하고 받은 탭으로 바꾸며, 실패하면 서버 message를 보인다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    conceptsApi.fetchConcepts.mockResolvedValue({
      items: [
        { id: 31, name: 'JWT', category: 'security' },
        { id: 32, name: 'CORS', category: 'security' },
      ],
      page: 0,
      size: 5,
      total: 2,
    })
    analysesApi.linkConcept.mockResolvedValueOnce({
      items: [item({ concept: { ...item().concept, id: 31, name: 'JWT' }, source: 'MANUAL' })],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    analysesApi.linkConcept.mockRejectedValueOnce(
      apiError(409, { code: 'ANALYSIS_023', message: '이미 연결된 카드예요.' }),
    )
    const wrapper = await mountOwnerTab()

    const section = wrapper.find('[data-section="link-concept"]')
    await section.find('button[aria-expanded]').trigger('click')
    await wrapper.find('[data-role="link-search"]').setValue('JWT')
    await wrapper.find('[data-role="link-search-form"]').trigger('submit')
    await flushPromises()

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledWith(
      { keyword: 'JWT', size: 5 },
      expect.objectContaining({ signal: expect.anything() }),
    )
    const candidates = wrapper.findAll('[data-action="link-concept"]')
    expect(candidates).toHaveLength(2)
    await candidates[0].trigger('click')
    await flushPromises()

    expect(analysesApi.linkConcept).toHaveBeenCalledWith(42, { conceptId: 31 })
    expect(wrapper.emitted('links-changed')).toHaveLength(1)
    expect(wrapper.findAll('[data-concept-item]')).toHaveLength(1)
    expect(wrapper.find('[data-message="concept-linked"]').text()).toBe('JWT 카드를 연결했어요.')

    await wrapper.findAll('[data-action="link-concept"]')[1].trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="link-error"]').text()).toBe('이미 연결된 카드예요.')
  })
})

describe('AnalysisConceptsTab 여러 장 복습에 담기 (WP-7b AC29)', () => {
  async function mountPlanTab(canAddReview = true) {
    const wrapper = mount(AnalysisConceptsTab, {
      props: { analysisId: 42, canAddReview },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    await flushPromises()
    return wrapper
  }

  const three = {
    items: [
      item(),
      item({ concept: { ...item().concept, id: 40, name: 'JWT' } }),
      item({ concept: { ...item().concept, id: 41, name: 'CORS' } }),
    ],
    pendingCount: 0,
    hiddenConcepts: [],
  }

  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('WP-7b AC29 비로그인이면 고르기 상자가 없다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue(three)
    const wrapper = await mountPlanTab(false)

    expect(wrapper.find('input[type="checkbox"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="bulk-review"]').exists()).toBe(false)
  })

  it('WP-7b AC29 고른 카드를 한 번에 담고 결과를 한 줄로 알린다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue(three)
    reviewPlansApi.bulkAddReviewPlans.mockResolvedValue({
      results: [
        { conceptId: 12, action: 'ADDED', planDate: '2026-12-08' },
        { conceptId: 40, action: 'ALREADY_PLANNED', planDate: '2026-12-10' },
        { conceptId: 41, action: 'ADDED', planDate: '2026-12-08' },
      ],
    })
    const wrapper = await mountPlanTab()

    expect(wrapper.find('[data-action="bulk-review"]').exists()).toBe(false)
    const boxes = wrapper.findAll('input[type="checkbox"]')
    expect(boxes).toHaveLength(3)
    expect(boxes[1].attributes('aria-label')).toBe('JWT 고르기')
    for (const box of boxes) await box.setValue(true)

    const button = wrapper.find('[data-action="bulk-review"]')
    expect(button.text()).toBe('3장 복습에 담기')
    await button.trigger('click')
    await flushPromises()

    expect(reviewPlansApi.bulkAddReviewPlans).toHaveBeenCalledWith([12, 40, 41])
    expect(wrapper.find('[data-message="bulk-review"]').text()).toBe(
      '2개 담았어요 · 1개는 이미 복습에 있어요',
    )
    expect(wrapper.find('[data-action="bulk-review"]').exists()).toBe(false)
    expect(wrapper.findAll('input[type="checkbox"]:checked')).toHaveLength(0)
  })

  it('WP-7b AC29 실패하면 서버 message를 보이고 고른 것을 남긴다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue(three)
    reviewPlansApi.bulkAddReviewPlans.mockRejectedValue(
      apiError(400, { code: 'COMMON_400', message: '입력값이 올바르지 않아요.' }),
    )
    const wrapper = await mountPlanTab()

    await wrapper.findAll('input[type="checkbox"]')[0].setValue(true)
    await wrapper.find('[data-action="bulk-review"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="bulk-review-error"]').text()).toBe(
      '입력값이 올바르지 않아요.',
    )
    expect(wrapper.find('[data-action="bulk-review"]').text()).toBe('1장 복습에 담기')
  })

  it('WP5_AC10 코드로 확인한 줄(startLine)이 있으면 그 줄 범위와 함께 select-file을 낸다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item({ startLine: 8, endLine: 15, grade: 'CODE' })],
      pendingCount: 0,
    })

    const wrapper = await mountTab()
    await wrapper.find('[data-action="open-file"]').trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[102, '8-15']])
  })
})

describe('AnalysisConceptsTab 순서·담기 (AU-1 AC36·AC37)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC36 줄 근거(CODE)가 있는 개념이 먼저, 근거 없는 개념은 뒤 "코드 위치를 확인하지 못한 개념" 묶음이다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        item({ concept: { ...item().concept, id: 1, name: '트랜잭션' }, grade: 'AI' }),
        item({ concept: { ...item().concept, id: 2, name: 'DI' }, grade: 'CODE' }),
      ],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    const wrapper = await mountTab()
    const sections = wrapper.findAll('[data-concept-section]')
    expect(sections.map((s) => s.attributes('data-concept-section'))).toEqual(['code', 'prereq'])
    expect(sections[0].text()).toContain('DI')
    expect(sections[1].get('h3').text()).toContain('코드 위치를 확인하지 못한 개념')
    expect(sections[1].text()).toContain('트랜잭션')
  })

  it('AC37 하나 이상 고르면 목록 위에 "N장 복습에 담기"가 나오고, 숨기기는 작은 글자 버튼이다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [item({ grade: 'CODE' })],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    const wrapper = mount(AnalysisConceptsTab, {
      props: { analysisId: 42, canAddReview: true, owner: true },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    await flushPromises()
    expect(wrapper.find('[data-role="bulk-review-bar"]').exists()).toBe(false)
    await wrapper.get('input[type="checkbox"]').setValue(true)
    const bar = wrapper.get('[data-role="bulk-review-bar"]')
    expect(bar.get('[data-action="bulk-review"]').text()).toBe('1장 복습에 담기')
    const follows = (a, b) =>
      Boolean(a.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING)
    expect(follows(bar.element, wrapper.get('[data-concept-item]').element)).toBe(true)
    const hide = wrapper.get('[data-action="hide-concept"]')
    expect(hide.element.tagName).toBe('BUTTON')
    expect(hide.classes()).toContain('text-sm') // UX-17: 폰에서 읽히는 크기
  })
})
