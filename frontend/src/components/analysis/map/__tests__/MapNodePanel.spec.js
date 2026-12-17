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
    ...over,
  }
}

function mountPanel(file) {
  return mount(MapNodePanel, {
    props: { analysisId: 42, file },
    global: { stubs: { RouterLink: RouterLinkStub } },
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
})
