import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import AnalysisConceptsTab from '@/components/analysis/AnalysisConceptsTab.vue'
import * as analysesApi from '@/api/analyses'
import * as conceptsApi from '@/api/concepts'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/concepts')

function item(partial) {
  return {
    concept: {
      id: 12,
      name: '의존성 주입 (DI)',
      category: 'spring',
      difficulty: 'BEGINNER',
      summary: '스프링 컨테이너가 의존 객체를 넣어 줍니다.',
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
          contextNote: '설정 파일에서 JWT 필터를 등록합니다.',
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
    expect(items[1].find('[data-role="note"]').text()).toBe('설정 파일에서 JWT 필터를 등록합니다.')
    expect(wrapper.find('[data-message="pending"]').exists()).toBe(false)
  })

  it('AC8 위치를 누르면 select-file로 fileId를 알린다', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [item()], pendingCount: 0 })

    const wrapper = await mountTab()
    await wrapper.find('[data-action="open-file"]').trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[102]])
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
      '새 개념 2개는 관리자 검수 후 카드로 공개됩니다.',
    )
    expect(wrapper.text()).toContain('이 분석에서 연결된 개념 카드가 없습니다.')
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

  it('AC24 내 직무와 이어지는 개념 행에만 "내 직무" 배지(■ + 글자)를 붙인다', async () => {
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
    expect(rows[1].find('[data-job-badge]').text()).toContain('■')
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
      apiError(409, { code: 'ANALYSIS_022', message: '이미 연결된 카드입니다.' }),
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
    expect(wrapper.findAll('[data-concept-item]')).toHaveLength(1)
    expect(wrapper.find('[data-message="concept-linked"]').text()).toBe('JWT 카드를 연결했어요.')

    await wrapper.findAll('[data-action="link-concept"]')[1].trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="link-error"]').text()).toBe('이미 연결된 카드입니다.')
  })
})
