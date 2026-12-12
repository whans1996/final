import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import TeamAnalysisPicker from '@/components/team/TeamAnalysisPicker.vue'
import * as teamsApi from '@/api/teams'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  shareTeamAnalysis: vi.fn(),
}))
vi.mock('@/api/analyses', () => ({ fetchAnalyses: vi.fn() }))

const analysis = (id, partial) => ({
  id,
  title: `분석 ${id}`,
  projectName: `proj-${id}`,
  status: 'DONE',
  hasQuiz: true,
  ...partial,
})

function mountPicker(props = {}) {
  return mount(TeamAnalysisPicker, {
    props: { teamId: 12, sharedIds: [], full: false, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

async function open(wrapper) {
  await wrapper.find('[data-action="open-share"]').trigger('click')
  await flushPromises()
}

describe('TeamAnalysisPicker (F-20b AC11)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC11 내 분석 중 DONE이고 이 팀에 공유하지 않은 것만 고를 수 있다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({
      items: [
        analysis(1),
        analysis(2, { status: 'EXPLAINING' }),
        analysis(3),
        analysis(4, { title: null }),
      ],
      total: 4,
    })
    const wrapper = mountPicker({ sharedIds: [3] })

    await open(wrapper)

    expect(analysesApi.fetchAnalyses).toHaveBeenCalledWith({ page: 1, size: 50 })
    const options = wrapper.findAll('[data-field="analysis"] option[value]:not([value=""])')
    expect(options.map((o) => o.text())).toEqual(['분석 1', 'proj-4'])
  })

  it('AC11 하나를 골라 공유하면 shareTeamAnalysis 후 shared를 알리고 목록을 닫는다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({ items: [analysis(1), analysis(5)], total: 2 })
    teamsApi.shareTeamAnalysis.mockResolvedValue({
      analysisId: 5,
      sharedAt: '2026-11-25T14:20:00+09:00',
    })
    const wrapper = mountPicker()
    await open(wrapper)

    const share = () => wrapper.find('[data-action="share"]')
    expect(share().attributes('disabled')).toBeDefined()
    await wrapper.find('[data-field="analysis"]').setValue('5')
    await share().trigger('click')
    await flushPromises()

    expect(teamsApi.shareTeamAnalysis).toHaveBeenCalledWith(12, 5, { openContent: false })
    expect(wrapper.emitted('shared')).toHaveLength(1)
    expect(wrapper.find('[data-field="analysis"]').exists()).toBe(false)
  })

  it('AC11 고를 것이 없으면 안내와 분석 요청하기 링크를 보여 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({ items: [analysis(1)], total: 1 })
    const wrapper = mountPicker({ sharedIds: [1] })
    await open(wrapper)

    expect(wrapper.text()).toContain('공유할 수 있는 완료된 분석이 없습니다.')
    expect(wrapper.findComponent(RouterLinkStub).props('to')).toBe('/analyses/new')
  })

  it('AC11 공유가 10개면 분석 공유 버튼이 비활성이다', () => {
    const wrapper = mountPicker({ full: true })

    expect(wrapper.find('[data-action="open-share"]').attributes('disabled')).toBeDefined()
  })

  it('AC11 공유 요청 중에는 버튼이 비활성이고, 실패하면 고르기 목록 아래 서버 message를 보여 주며 선택을 유지한다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({ items: [analysis(1)], total: 1 })
    let reject
    teamsApi.shareTeamAnalysis.mockReturnValue(new Promise((_, r) => (reject = r)))
    const wrapper = mountPicker()
    await open(wrapper)
    await wrapper.find('[data-field="analysis"]').setValue('1')

    await wrapper.find('[data-action="share"]').trigger('click')
    expect(wrapper.find('[data-action="share"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-action="open-share"]').attributes('disabled')).toBeDefined()

    reject(
      apiError(409, { code: 'TEAM_008', message: '팀에 공유할 수 있는 분석은 최대 10개입니다.' }),
    )
    await flushPromises()

    expect(wrapper.find('[data-error="share"]').text()).toBe(
      '팀에 공유할 수 있는 분석은 최대 10개입니다.',
    )
    expect(wrapper.find('[data-field="analysis"]').element.value).toBe('1')
    expect(wrapper.emitted('shared')).toBeUndefined()
  })

  it('AC17 퀴즈가 없는 완료 분석은 이유와 함께 고를 수 없다 (#201)', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({
      items: [analysis(1), analysis(2, { hasQuiz: false })],
      total: 2,
    })
    const wrapper = mountPicker()

    await open(wrapper)

    const noQuiz = wrapper.find('[data-field="analysis"] option[value="2"]')
    expect(noQuiz.attributes('disabled')).toBeDefined()
    expect(noQuiz.text()).toBe('분석 2 · 퀴즈가 없어 공유할 수 없어요')
    expect(
      wrapper.find('[data-field="analysis"] option[value="1"]').attributes('disabled'),
    ).toBeUndefined()
  })

  it('AC17 고를 수 있는 것이 모두 퀴즈 없음이고 더 없으면 기존 안내와 요청 링크를 보여 준다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({
      items: [analysis(2, { hasQuiz: false })],
      total: 1,
    })
    const wrapper = mountPicker()

    await open(wrapper)

    expect(wrapper.find('[data-role="no-candidates"]').text()).toContain(
      '공유할 수 있는 완료된 분석이 없습니다.',
    )
    // 왜 고를 수 없는지는 목록의 비활성 항목이 알려 준다
    expect(wrapper.find('[data-no-quiz="true"]').text()).toContain('퀴즈가 없어 공유할 수 없어요')
  })

  it('AC17 더 있으면 더 보기로 다음 50개를 붙이고, 다 불러오면 더 보기가 사라진다 (#201)', async () => {
    const first = Array.from({ length: 50 }, (_, i) => analysis(i + 1, { status: 'EXPLAINING' }))
    analysesApi.fetchAnalyses
      .mockResolvedValueOnce({ items: first, total: 51 })
      .mockResolvedValueOnce({ items: [analysis(51)], total: 51 })
    const wrapper = mountPicker()

    await open(wrapper)
    // 첫 50개에 고를 것이 없어도 더 있으면 "없음" 문구 대신 더 보기를 보여 준다
    expect(wrapper.find('[data-role="no-candidates"]').exists()).toBe(false)
    await wrapper.find('[data-action="load-more"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalyses).toHaveBeenLastCalledWith({ page: 2, size: 50 })
    const options = wrapper.findAll('[data-field="analysis"] option[value]:not([value=""])')
    expect(options.map((o) => o.attributes('value'))).toEqual(['51'])
    expect(wrapper.find('[data-action="load-more"]').exists()).toBe(false)
  })

  it('AC17 쪽 사이에 새 분석이 생겨 겹친 항목이 빠져도 마지막 쪽 뒤에는 더 보기가 사라진다', async () => {
    const first = Array.from({ length: 50 }, (_, i) => analysis(i + 1))
    // 두 번째 쪽을 부르기 전에 새 분석이 하나 생겨 50번이 한 칸 밀려 다시 온다
    analysesApi.fetchAnalyses
      .mockResolvedValueOnce({ items: first, total: 51 })
      .mockResolvedValueOnce({ items: [analysis(50)], total: 51 })
    const wrapper = mountPicker()

    await open(wrapper)
    await wrapper.find('[data-action="load-more"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-action="load-more"]').exists()).toBe(false)
  })

  it('AC23 공유 확인 단계(고르기 상자)에 퀴즈 문항·코드 조각이 팀원에게 보이고 비공개여도 공유된다는 안내가 있다', async () => {
    analysesApi.fetchAnalyses.mockResolvedValue({ items: [analysis(1)], total: 1 })
    const wrapper = mountPicker()

    await open(wrapper)

    expect(wrapper.find('[data-message="share-notice"]').text()).toBe(
      '이 분석의 퀴즈 문항(코드 조각 포함)이 팀원에게 보여요. 비공개 분석이어도 공유돼요.',
    )
  })

  describe('WP-10 AC20 내용 공개 체크', () => {
    it('AC20 분석을 고르면 기본 꺼진 체크와 안내가 나오고 켜서 공유하면 openContent를 보낸다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue({ items: [analysis(5)], total: 1 })
      teamsApi.shareTeamAnalysis.mockResolvedValue({ analysisId: 5, sharedAt: 'x' })
      const wrapper = mountPicker()
      await open(wrapper)

      expect(wrapper.find('[data-field="open-content"]').exists()).toBe(false)
      await wrapper.find('[data-field="analysis"]').setValue('5')
      const box = wrapper.find('[data-field="open-content"]')
      expect(box.element.checked).toBe(false)
      expect(wrapper.text()).toContain('설명·개념·선별 파일도 팀원이 읽게 하기')
      expect(wrapper.find('[data-message="open-content"]').text()).toBe(
        '켜면 비공개 분석이어도 팀원이 읽을 수 있어요',
      )

      await box.setValue(true)
      await wrapper.find('[data-action="share"]').trigger('click')
      await flushPromises()

      expect(teamsApi.shareTeamAnalysis).toHaveBeenCalledWith(12, 5, { openContent: true })
    })

    it('AC20 다시 열면 체크는 꺼진 상태로 돌아온다', async () => {
      analysesApi.fetchAnalyses.mockResolvedValue({ items: [analysis(5)], total: 1 })
      const wrapper = mountPicker()
      await open(wrapper)
      await wrapper.find('[data-field="analysis"]').setValue('5')
      await wrapper.find('[data-field="open-content"]').setValue(true)

      await wrapper.find('[data-action="open-share"]').trigger('click')
      await open(wrapper)
      await wrapper.find('[data-field="analysis"]').setValue('5')

      expect(wrapper.find('[data-field="open-content"]').element.checked).toBe(false)
    })
  })
})
