// 지도 방 첫 보기 (UX-18): 걸을 길 고르기, 처음 한 번만 뜨는 안내, 못 그릴 때 부모에게 알리기
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import TownMap from '../TownMap.vue'
import CityGuide from '../CityGuide.vue'
import * as analysesApi from '@/api/analyses'

vi.mock('@/api/analyses')

const file = (id) => ({ fileId: id, name: `File${id}.java`, path: `a/File${id}.java` })
const MAP = {
  layers: [
    { group: 'API', modules: [{ key: 'post@API', name: 'post', files: [file(1)] }] },
    { group: 'SERVICE', modules: [{ key: 'post@SERVICE', name: 'post', files: [file(2)] }] },
  ],
}
const route = (method, path) => ({
  method,
  path,
  grounded: true,
  steps: [1, 2].map((id) => ({
    order: id,
    layer: id === 1 ? 'controller' : 'service',
    fileId: id,
    path: `a/File${id}.java`,
    sentence: `${method} ${id}`,
  })),
})

async function mountTown(props = {}) {
  setActivePinia(createPinia())
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { render: () => null } }],
  })
  const wrapper = mount(TownMap, {
    props: { analysisId: 7, mine: true, ...props },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

describe('TownMap (UX-18)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
    analysesApi.fetchAnalysisMap.mockResolvedValue(MAP)
    analysesApi.fetchRoutes.mockResolvedValue({
      routes: [route('GET', '/api/posts'), route('POST', '/api/posts')],
    })
  })

  it('UX18 AC10 요청 경로를 길로 고를 수 있고, 고른 길의 단계가 지도에 얹힌다', async () => {
    const w = await mountTown()
    expect(w.emitted('state').at(-1)).toEqual(['ready'])
    const chips = w.findAll('[data-city-flow]')
    expect(chips).toHaveLength(2)
    expect(chips[0].attributes('aria-pressed')).toBe('true')
    for (const method of ['POST', 'GET']) {
      const chip = w.get(`[data-city-flow^="${method}"]`)
      await chip.trigger('click')
      expect(chip.attributes('aria-pressed')).toBe('true')
      expect(w.get('[data-field="city-sentence"]').text()).toBe(`${method} 1`)
    }
  })

  it('UX18 AC13 안내는 처음 한 번만 뜨고, 건너뛰면 다시 뜨지 않으며, 부르면 다시 연다', async () => {
    const w = await mountTown()
    expect(w.find('[data-section="city-tour"]').exists()).toBe(true)
    await w.get('[data-action="city-tour-skip"]').trigger('click')
    expect(w.find('[data-section="city-tour"]').exists()).toBe(false)

    const again = await mountTown()
    expect(again.find('[data-section="city-tour"]').exists()).toBe(false)
    await again.setProps({ tourTick: 1 })
    await flushPromises()
    expect(again.find('[data-section="city-tour"]').exists()).toBe(true)
  })

  it('UX18 AC9 파일이 없으면 none, 못 받으면 까닭과 다시 시도를 보인다', async () => {
    analysesApi.fetchAnalysisMap.mockResolvedValue({ layers: [] })
    const empty = await mountTown()
    expect(empty.emitted('state').at(-1)).toEqual(['none'])
    expect(empty.find('[data-section="city-map"]').exists()).toBe(false)

    analysesApi.fetchAnalysisMap.mockRejectedValueOnce(new Error('x'))
    const failed = await mountTown()
    expect(failed.find('[role="alert"]').exists()).toBe(true)
    analysesApi.fetchAnalysisMap.mockResolvedValue(MAP)
    await failed.get('[data-action="retry-city"]').trigger('click')
    await flushPromises()
    expect(failed.emitted('state').at(-1)).toEqual(['ready'])
  })
})

describe('CityGuide (UX-18)', () => {
  it('UX18 AC12 표시 일곱 가지를 글로 설명하고, 누르면 그림의 같은 번호를 짚는다', async () => {
    const w = mount(CityGuide)
    const items = w.findAll('[data-guide-item]')
    expect(items).toHaveLength(7)
    await items[6].trigger('click')
    expect(items[6].attributes('aria-pressed')).toBe('true')
    expect(w.findAll('[data-on="true"]').map((m) => m.attributes('data-mark'))).toEqual(['7'])
    await w.get('[data-action="city-tour"]').trigger('click')
    expect(w.emitted('tour')).toHaveLength(1)
  })
})
