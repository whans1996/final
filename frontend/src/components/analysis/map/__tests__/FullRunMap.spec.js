import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import FullRunMap from '@/components/analysis/map/FullRunMap.vue'
import { fetchAnalysisMap, fetchFileDigest, fetchFullRun, startFullRun } from '@/api/analyses'
import { fullRun, sampleMap } from './fixtures'

vi.mock('@/api/analyses')

function mountMap(props = {}) {
  return mount(FullRunMap, {
    props: { analysisId: 42, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

const running = (done) =>
  fullRun({
    status: 'RUNNING',
    phase: 'DIGEST',
    phases: [
      { phase: 'DIGEST', status: 'RUNNING', done, total: 212, failed: 0 },
      { phase: 'MODULE', status: 'PENDING', done: 0, total: 0, failed: 0 },
    ],
  })

describe('FullRunMap (AX-1)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    fetchFileDigest.mockReturnValue(new Promise(() => {}))
  })
  afterEach(() => vi.useRealTimers())

  it('AC19 RUNNING이면 진행 줄을 보이고 3초마다 /full-run·/map을 다시 받아 그 자리에 채운다', async () => {
    vi.useFakeTimers()
    const before = sampleMap()
    before.layers[0].summary = null
    fetchFullRun.mockResolvedValueOnce(running(148)).mockResolvedValueOnce(fullRun())
    fetchAnalysisMap.mockResolvedValueOnce(before).mockResolvedValueOnce(sampleMap())
    const wrapper = mountMap()
    await flushPromises()
    expect(wrapper.find('[data-message="full-run-progress"]').text()).toBe(
      '모든 파일 해설이 뒤에서 계속돼요 (148/212)',
    )
    expect(wrapper.find('[data-layer="API"]').text()).not.toContain('컨트롤러가 있습니다')
    // 펼쳐 둔 층은 다시 받아도 닫히지 않는다
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')

    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(fetchFullRun).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-layer="API"]').text()).toContain('컨트롤러가 있습니다')
    expect(wrapper.find('[data-module="be/web"]').exists()).toBe(true)
    // DONE이면 멈춘다
    expect(wrapper.find('[data-section="full-run"]').exists()).toBe(false)
    await vi.advanceTimersByTimeAsync(9000)
    expect(fetchFullRun).toHaveBeenCalledTimes(2)
  })

  it('AC19 DONE이면 한 번만 받고 폴링하지 않는다', async () => {
    vi.useFakeTimers()
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    mountMap()
    await flushPromises()
    await vi.advanceTimersByTimeAsync(6000)
    expect(fetchFullRun).toHaveBeenCalledTimes(1)
    expect(fetchAnalysisMap).toHaveBeenCalledTimes(1)
  })

  it('AC42 예전 바뀐 부분 주소의 기준(initialBase)으로 지도를 받는다 (Codex 리뷰)', async () => {
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    mountMap({ initialBase: 3 })
    await flushPromises()
    expect(fetchAnalysisMap).toHaveBeenCalledWith(42, { base: 3 })
  })

  it('AC20 파일을 누르면 패널이 열리고 닫기로 닫힌다', async () => {
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    const wrapper = mountMap()
    await flushPromises()
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    await wrapper.find('[data-file="102"] [data-action="select-file"]').trigger('click')
    expect(wrapper.find('[data-section="map-node-panel"]').text()).toContain('UserController.java')
    expect(fetchFileDigest).toHaveBeenCalledWith(42, 102)
    await wrapper.find('[data-action="close-panel"]').trigger('click')
    expect(wrapper.find('[data-section="map-node-panel"]').exists()).toBe(false)
  })

  it('OFF면 안내와 (주인에게) 켜기 버튼, 누르면 POST 뒤 다시 받는다', async () => {
    vi.useFakeTimers()
    fetchFullRun
      .mockResolvedValueOnce(fullRun({ status: 'OFF', phases: [] }))
      .mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap({ fullRunStatus: 'OFF' }))
    startFullRun.mockResolvedValue(fullRun({ status: 'PENDING' }))
    const wrapper = mountMap({ mine: true })
    await flushPromises()
    expect(wrapper.find('[data-message="full-run-off"]').exists()).toBe(true)
    await wrapper.find('[data-action="full-run-restart"]').trigger('click')
    await flushPromises()
    expect(startFullRun).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="full-run-progress"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(fetchFullRun).toHaveBeenCalledTimes(2)
  })

  it('주인이 아니면 켜기·다시 채우기 버튼이 없다', async () => {
    fetchFullRun.mockResolvedValue(fullRun({ status: 'PARTIAL', errorCode: 'LLM_BUDGET' }))
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    const wrapper = mountMap({ mine: false })
    await flushPromises()
    expect(wrapper.find('[data-message="full-run-partial"]').text()).toBe(
      '오늘 AI 사용량을 다 써서 멈췄어요.',
    )
    expect(wrapper.find('[data-action="full-run-restart"]').exists()).toBe(false)
  })

  it('다시 채우기 실패는 서버 문구를 보인다', async () => {
    fetchFullRun.mockResolvedValue(fullRun({ status: 'FAILED' }))
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    startFullRun.mockRejectedValue({
      response: { data: { code: 'LLM_001', message: '오늘 AI 사용량이 다 찼어요' } },
    })
    const wrapper = mountMap({ mine: true })
    await flushPromises()
    expect(wrapper.find('[data-action="full-run-restart"]').text()).toBe('빠진 것 다시 채우기')
    await wrapper.find('[data-action="full-run-restart"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-section="full-run"] [role="alert"]').text()).toBe(
      '오늘 AI 사용량이 다 찼어요',
    )
  })

  it('처음 불러오기 실패는 문구와 다시 시도', async () => {
    fetchFullRun.mockRejectedValueOnce({
      response: { data: { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요' } },
    })
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    const wrapper = mountMap()
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toBe('분석을 찾을 수 없어요')
    fetchFullRun.mockResolvedValue(fullRun())
    await wrapper.find('[data-action="retry-map"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-section="layer-map"]').exists()).toBe(true)
  })

  it('AC32 기준이 있으면 "바뀐 파일만" 스위치가 보이고 켜면 바뀐 파일만 그린다', async () => {
    const map = sampleMap({ base: { analysisId: 41, versionNumber: 2 }, deletedFiles: [] })
    map.layers[0].modules[0].files[1].change = 'MODIFIED'
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(map)
    const wrapper = mountMap({ mine: true })
    await flushPromises()
    expect(wrapper.find('[data-section="changed-filter"]').text()).toContain('v2')
    await wrapper.find('[data-action="toggle-changed"]').setValue(true)
    expect(wrapper.findAll('[data-layer]').map((l) => l.attributes('data-layer'))).toEqual(['API'])
  })

  it('AC32 기준이 없으면 스위치가 없다', async () => {
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    const wrapper = mountMap()
    await flushPromises()
    expect(wrapper.find('[data-section="changed-filter"]').exists()).toBe(false)
  })

  it('AX1 AC42 예전 바뀐 부분 주소(initialChanged)로 왔어도 기준이 없으면 거르지 않고 모든 층을 그린다 (ui 점검)', async () => {
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    const wrapper = mountMap({ initialChanged: true })
    await flushPromises()
    expect(wrapper.find('[data-section="changed-filter"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-layer]').length).toBeGreaterThan(1)
  })

  it('AX1 AC42 기준이 있으면 initialChanged로 "바뀐 파일만"을 켠 채 연다', async () => {
    const map = sampleMap({ base: { analysisId: 41, versionNumber: 2 }, deletedFiles: [] })
    map.layers[0].modules[0].files[1].change = 'MODIFIED'
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(map)
    const wrapper = mountMap({ mine: true, initialChanged: true })
    await flushPromises()
    expect(wrapper.find('[data-action="toggle-changed"]').element.checked).toBe(true)
    expect(wrapper.findAll('[data-layer]').map((l) => l.attributes('data-layer'))).toEqual(['API'])
  })

  it('AC26 패널에서 테스트를 누르면 그 파일 패널로 바뀐다', async () => {
    fetchFullRun.mockResolvedValue(fullRun())
    fetchAnalysisMap.mockResolvedValue(sampleMap())
    const wrapper = mountMap({ mine: true })
    await flushPromises()
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    await wrapper.find('[data-action="select-file"]').trigger('click')
    wrapper.findComponent({ name: 'MapNodePanel' }).vm.$emit('select-file', 201)
    await flushPromises()
    expect(wrapper.findComponent({ name: 'MapNodePanel' }).props('file').fileId).toBe(201)
  })
})
