import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LayerStack, { stackOf } from '@/components/replay/LayerStack.vue'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

const steps = [
  { no: 1, layer: 'config', path: 'src/config/JwtFilter.java' },
  { no: 2, layer: 'controller', path: 'src/web/ArticleController.java' },
  { no: 3, layer: 'service', path: 'src/ArticleService.java' },
  { no: 4, layer: 'domain', path: 'src/Article.java' },
  { no: 5, layer: 'mapper', path: 'src/ArticleMapper.java' },
  { no: 6, layer: null, path: null },
]

describe('LayerStack (NU-1e AC-E4)', () => {
  afterEach(restoreBrowserMocks)

  it('NU1e AC-E4 utils/layers 라벨의 판 4장을 쌓고, 다른 층(도메인 등) 단계에서는 지금 위치가 없다', () => {
    const { layers, current } = stackOf(steps, 1)
    expect(layers.map((l) => l.name)).toEqual(['설정·보안', 'API 입구', '업무 처리', '데이터 접근'])
    expect(stackOf(steps, 3).current).toBeNull()
    expect(layers[1].files).toEqual(['ArticleController.java'])
    expect(current).toEqual({ layer: 1, file: 'ArticleController.java' })
    expect(stackOf(steps, 5).current).toBeNull()
    expect(stackOf([], 0).layers).toHaveLength(4)
  })

  it('NU1e AC-E4 판 전체는 aria-hidden이고 index 단계의 층·파일이 지금 위치다', async () => {
    const wrapper = mount(LayerStack, { props: { steps, index: 2 } })
    expect(wrapper.attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('[data-current="true"]').text()).toBe('ArticleService.java')
    expect(wrapper.find('[data-role="request-dot"]').attributes('data-layer-at')).toBe('업무 처리')
    await wrapper.setProps({ index: 4 })
    expect(wrapper.find('[data-role="request-dot"]').attributes('data-layer-at')).toBe(
      '데이터 접근',
    )
  })

  it('NU1e AC-G3 동작 줄이기면 요청 점이 옮겨 가는 전환 없이 그 층에 있다', () => {
    mockMatchMedia(REDUCED)
    const wrapper = mount(LayerStack, { props: { steps, index: 1 } })
    const style = wrapper.find('[data-role="request-dot"]').attributes('style') ?? ''
    expect(style).not.toContain('transition')
  })
})
