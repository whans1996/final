// FR-1d AC46·AC47 지도 방 "이 코드로 단원 만들기": 파일 1~5개를 담아 선택 단원을 만든다
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import CustomUnitPicker from '../CustomUnitPicker.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

const FILES = [1, 2, 3, 4, 5, 6].map((n) => ({ id: 100 + n, path: `src/F${n}.java` }))

async function mountPicker(props = {}) {
  const wrapper = mount(CustomUnitPicker, { props: { analysisId: 42, fileId: 101, ...props } })
  await flushPromises()
  return wrapper
}

beforeEach(() => {
  vi.resetAllMocks()
  sessionStorage.clear()
  analysesApi.fetchAnalysisFiles.mockResolvedValue(FILES)
})

describe('CustomUnitPicker (FR-1d AC46·AC47)', () => {
  it('AC46 지금 파일을 담고 "이 코드로 단원 만들기"를 누르면 fileIds로 만들고 created를 낸다', async () => {
    analysesApi.createCustomFlowUnit.mockResolvedValue({ unitId: 77, status: 'PENDING' })
    const wrapper = await mountPicker()

    const create = wrapper.get('[data-action="custom-create"]')
    expect(create.attributes('disabled')).toBeDefined()
    await wrapper.get('[data-action="custom-add"]').trigger('click')
    expect(wrapper.get('[data-role="custom-picks"]').text()).toContain('F1.java')
    expect(wrapper.find('[data-action="custom-add"]').exists()).toBe(false)

    await wrapper.setProps({ fileId: 103 })
    await wrapper.get('[data-action="custom-add"]').trigger('click')
    expect(wrapper.get('[data-action="custom-create"]').text()).toContain('2/5')
    await wrapper.get('[data-action="custom-create"]').trigger('click')
    await flushPromises()

    expect(analysesApi.createCustomFlowUnit).toHaveBeenCalledWith(42, { fileIds: [101, 103] })
    expect(wrapper.emitted('created')[0][0]).toEqual({ unitId: 77, status: 'PENDING' })
    expect(wrapper.find('[data-role="custom-picks"] li').exists()).toBe(false)
  })

  it('AC47 다섯 개를 담으면 더 담을 수 없고, 담은 파일은 빼고 다시 고를 수 있다', async () => {
    const wrapper = await mountPicker({ fileId: null })
    for (const f of FILES.slice(0, 5)) {
      await wrapper.setProps({ fileId: f.id })
      await wrapper.get('[data-action="custom-add"]').trigger('click')
    }
    await wrapper.setProps({ fileId: FILES[5].id })
    expect(wrapper.find('[data-action="custom-add"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="custom-full"]').text()).toContain('5개')

    await wrapper.get(`[data-action="custom-remove"][data-file="${FILES[0].id}"]`).trigger('click')
    expect(wrapper.find('[data-action="custom-add"]').exists()).toBe(true)
  })

  it('AC47 하루 3개를 넘기면(429 ANALYSIS_038) 서버 문구를 보이고 담은 파일은 그대로 둔다', async () => {
    analysesApi.createCustomFlowUnit.mockRejectedValue(
      apiError(429, { code: 'ANALYSIS_038', message: '선택 단원은 하루 3개까지 만들 수 있어요.' }),
    )
    const wrapper = await mountPicker()
    await wrapper.get('[data-action="custom-add"]').trigger('click')
    await wrapper.get('[data-action="custom-create"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('선택 단원은 하루 3개까지 만들 수 있어요.')
    expect(wrapper.get('[data-role="custom-picks"]').text()).toContain('F1.java')
    expect(wrapper.emitted('created')).toBeUndefined()
  })

  it('AC46 담은 파일은 방을 옮겨 다시 와도 남는다 (분석별 sessionStorage)', async () => {
    const first = await mountPicker()
    await first.get('[data-action="custom-add"]').trigger('click')
    first.unmount()

    const again = await mountPicker({ fileId: null })
    expect(again.get('[data-role="custom-picks"]').text()).toContain('F1.java')
  })
})
