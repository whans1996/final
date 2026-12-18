import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import MapNodePanel from '@/components/analysis/map/MapNodePanel.vue'
import { fetchFileDigest } from '@/api/analyses'
import { mapFile } from './fixtures'

vi.mock('@/api/analyses')

function digest(over = {}) {
  return {
    fileId: 102,
    kind: 'CODE',
    role: '회원 요청을 받습니다',
    summary: '`UserController`가 가입 요청을 서비스로 넘깁니다.',
    tags: ['API', '인증'],
    symbols: ['UserController'],
    evidence: [
      { startLine: 3, endLine: 9, symbol: 'UserController' },
      { startLine: 12, endLine: 12, symbol: null },
    ],
    grounded: true,
    verifies: null,
    targets: [],
    schemaChange: null,
    testedBy: [],
    previous: null,
    ...over,
  }
}

function mountPanel(file, extra = {}) {
  return mount(MapNodePanel, {
    props: { analysisId: 42, file, ...extra },
    global: { stubs: { RouterLink: RouterLinkStub, FileDiffView: true } },
  })
}

describe('MapNodePanel (AX-1)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('AC20 역할·요약·태그·근거 줄 링크(파일 탭의 그 줄)를 보인다', async () => {
    fetchFileDigest.mockResolvedValue(digest())
    const wrapper = mountPanel(
      mapFile({ fileId: 102, name: 'UserController.java', selected: true }),
    )
    await flushPromises()
    expect(fetchFileDigest).toHaveBeenCalledWith(42, 102)
    expect(wrapper.find('[data-field="role"]').text()).toBe('회원 요청을 받습니다')
    expect(wrapper.find('[data-field="summary"]').text()).toContain('UserController')
    expect(wrapper.text()).toContain('인증')
    const links = wrapper.findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.props('to'))).toEqual([
      { query: { tab: 'files', file: '102', lines: '3-9' } },
      { query: { tab: 'files', file: '102', lines: '12' } },
    ])
    expect(wrapper.text()).not.toContain('간단 해설')
    expect(wrapper.find('[data-message="guess"]').exists()).toBe(false)
  })

  it('AC20 선별 밖이면 "간단 해설", grounded=false면 "추정"과 안내', async () => {
    fetchFileDigest.mockResolvedValue(digest({ grounded: false }))
    const wrapper = mountPanel(mapFile({ fileId: 102, selected: false, summarySource: 'DIGEST' }))
    await flushPromises()
    expect(wrapper.text()).toContain('간단 해설')
    expect(wrapper.text()).toContain('추정')
    expect(wrapper.find('[data-message="guess"]').text()).toBe(
      '코드에서 이름을 확인하지 못한 부분이 있어요.',
    )
  })

  it('AC20 해설이 아직 없으면(ANALYSIS_001) 지도의 역할만, 그것도 없으면 안내', async () => {
    fetchFileDigest.mockRejectedValue({
      response: { data: { code: 'ANALYSIS_001', message: '없음' } },
    })
    const wrapper = mountPanel(mapFile({ role: null, summarySource: null }))
    await flushPromises()
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="no-digest"]').exists()).toBe(true)
  })

  it('AC19 폴링으로 열린 파일의 해설이 생기면 다시 불러온다 (Codex 리뷰)', async () => {
    fetchFileDigest.mockRejectedValueOnce({
      response: { data: { code: 'ANALYSIS_001', message: '없음' } },
    })
    fetchFileDigest.mockResolvedValueOnce(digest())
    const wrapper = mountPanel(mapFile({ fileId: 102, role: null, summarySource: null }))
    await flushPromises()
    expect(wrapper.find('[data-message="no-digest"]').exists()).toBe(true)

    await wrapper.setProps({
      file: mapFile({ fileId: 102, role: '회원 요청을 받습니다', summarySource: 'DIGEST' }),
    })
    await flushPromises()
    expect(fetchFileDigest).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-field="summary"]').exists()).toBe(true)

    // 같은 값으로 다시 오면 부르지 않는다
    await wrapper.setProps({
      file: mapFile({ fileId: 102, role: '회원 요청을 받습니다', summarySource: 'DIGEST' }),
    })
    await flushPromises()
    expect(fetchFileDigest).toHaveBeenCalledTimes(2)
  })

  it('AC20 다른 오류는 문구와 다시 시도를 보인다', async () => {
    fetchFileDigest.mockRejectedValueOnce({
      response: { data: { code: 'COMMON_500', message: '잠시 뒤 다시 시도해 주세요' } },
    })
    fetchFileDigest.mockResolvedValueOnce(digest())
    const wrapper = mountPanel(mapFile())
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toBe('잠시 뒤 다시 시도해 주세요')
    await wrapper.find('[data-action="retry-digest"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-field="summary"]').exists()).toBe(true)
  })

  it('AC26 이 파일을 확인하는 테스트 N개를 보이고 누르면 그 파일을 연다', async () => {
    fetchFileDigest.mockResolvedValue(
      digest({
        testedBy: [
          { fileId: 301, path: 'be/test/TodoServiceTest.java', verifies: '할 일 생성 검증' },
        ],
      }),
    )
    const wrapper = mountPanel(mapFile())
    await flushPromises()
    expect(wrapper.find('[data-field="tested-by-count"]').text()).toBe(
      '이 파일을 확인하는 테스트 1개',
    )
    expect(wrapper.find('[data-section="tested-by"]').text()).toContain('TodoServiceTest.java')
    await wrapper.find('[data-action="open-test"]').trigger('click')
    expect(wrapper.emitted('select-file')).toEqual([[301]])
  })

  it('AC27 마이그레이션이 바꾼 테이블·열을 보인다', async () => {
    fetchFileDigest.mockResolvedValue(
      digest({ kind: 'MIGRATION', schemaChange: ['tags', 'todos.tag_id'] }),
    )
    const wrapper = mountPanel(mapFile({ kind: 'MIGRATION' }))
    await flushPromises()
    expect(wrapper.findAll('[data-section="schema-change"] li').map((l) => l.text())).toEqual([
      'tags',
      'todos.tag_id',
    ])
  })

  it('AC32 바뀐 파일은 이전 요약 → 지금 요약과 줄 비교 보기를 보인다', async () => {
    fetchFileDigest.mockResolvedValue(
      digest({ previous: { summary: '예전 요약입니다', analysisId: 41 } }),
    )
    const wrapper = mountPanel(mapFile({ change: 'MODIFIED' }), { baseId: 41 })
    await flushPromises()
    expect(wrapper.find('[data-badge="change"]').text()).toBe('바뀐 파일')
    expect(wrapper.find('[data-field="previous-summary"]').text()).toContain('예전 요약입니다')
    expect(wrapper.find('[data-field="current-summary"]').text()).toContain('UserController')
    expect(wrapper.findComponent({ name: 'FileDiffView' }).exists()).toBe(false)
    await wrapper.find('[data-action="toggle-diff"]').trigger('click')
    const diff = wrapper.findComponent({ name: 'FileDiffView' })
    expect(diff.exists()).toBe(true)
    expect(diff.props()).toMatchObject({
      analysisId: 42,
      path: 'be/web/TodoController.java',
      base: 41,
    })
  })

  it('AC32 새 파일·기준 없음이면 줄 비교가 없다', async () => {
    fetchFileDigest.mockResolvedValue(digest())
    const added = mountPanel(mapFile({ change: 'ADDED' }), { baseId: 41 })
    await flushPromises()
    expect(added.find('[data-badge="change"]').text()).toBe('새 파일')
    expect(added.find('[data-action="toggle-diff"]').exists()).toBe(false)
    const plain = mountPanel(mapFile({ change: null }))
    await flushPromises()
    expect(plain.find('[data-badge="change"]').exists()).toBe(false)
    expect(plain.find('[data-section="previous"]').exists()).toBe(false)
  })
})
