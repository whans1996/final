import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LayerMap from '@/components/analysis/map/LayerMap.vue'
import { sampleMap } from './fixtures'

function mountMap(props = {}) {
  return mount(LayerMap, { props: { layers: sampleMap().layers, ...props } })
}

describe('LayerMap (AX-1)', () => {
  it('AC18 처음에는 층 상자와 한 줄 요약만 보이고 모듈·파일은 닫혀 있다', () => {
    const wrapper = mountMap()
    const layers = wrapper.findAll('[data-layer]')
    expect(layers.map((l) => l.attributes('data-layer'))).toEqual(['API', 'SERVICE'])
    expect(layers[0].text()).toContain('API 입구')
    expect(layers[0].text()).toContain('할 일 요청을 받는 컨트롤러가 있습니다.')
    expect(wrapper.find('[data-module]').exists()).toBe(false)
    expect(wrapper.find('[data-file]').exists()).toBe(false)
    expect(wrapper.find('[data-action="toggle-layer"]').attributes('aria-expanded')).toBe('false')
  })

  it('AC18 층을 누르면 모듈이, 모듈을 누르면 파일이 펼쳐진다', async () => {
    const wrapper = mountMap()
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module="be/web"]').text()).toContain('할 일 API')
    expect(wrapper.find('[data-file]').exists()).toBe(false)

    await wrapper.find('[data-module="be/web"] [data-action="toggle-module"]').trigger('click')
    expect(wrapper.findAll('[data-file]').map((f) => f.attributes('data-file'))).toEqual([
      '101',
      '102',
    ])
    // 다시 누르면 닫힌다
    await wrapper.find('[data-layer="API"] [data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module]').exists()).toBe(false)
  })

  it('AC18 펼치기는 버튼이라 키보드(Enter·Space)로도 된다', () => {
    const wrapper = mountMap()
    for (const b of wrapper.findAll('[data-action="toggle-layer"]')) {
      expect(b.element.tagName).toBe('BUTTON')
      expect(b.attributes('type')).toBe('button')
    }
  })

  it('AC20 선별 밖 간단 해설·추정 파일에 배지가 붙고, 누르면 select-file을 낸다', async () => {
    const wrapper = mountMap()
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    const digestOnly = wrapper.find('[data-file="102"]')
    expect(digestOnly.text()).toContain('간단 해설')
    expect(digestOnly.text()).toContain('추정')
    expect(wrapper.find('[data-file="101"]').text()).not.toContain('간단 해설')

    await digestOnly.find('[data-action="select-file"]').trigger('click')
    expect(wrapper.emitted('select-file')[0][0].fileId).toBe(102)
  })

  it('AC18 정적 간선은 둘 다 펼친 파일 사이에만 적는다', async () => {
    const wrapper = mountMap({
      edges: [
        { from: 101, to: 102 },
        { from: 101, to: 201 },
      ],
    })
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    await wrapper.find('[data-action="toggle-module"]').trigger('click')
    // 서비스 층은 닫혀 있어 TodoService는 적지 않는다
    expect(wrapper.find('[data-file="101"] [data-message="linked"]').text()).toBe(
      '이어진 파일: UserController.java',
    )
  })

  it('AC18 요약이 없는 층·모듈은 이름만, 추정 모듈은 점선 테두리', async () => {
    const wrapper = mountMap()
    expect(wrapper.find('[data-layer="SERVICE"]').text()).not.toContain('추정')
    await wrapper.find('[data-action="toggle-layer"]').trigger('click')
    expect(wrapper.find('[data-module="be/web"]').classes()).toContain('border-dashed')
  })
})
