// UX-17 기능별 지도: 기능을 고르면 그 기능의 API가 지나는 길과 설명을 보인다
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import FeatureMap from '../FeatureMap.vue'
import * as analysesApi from '@/api/analyses'

vi.mock('@/api/analyses')

const route = (method, path, name) => ({
  method,
  path,
  grounded: true,
  steps: [
    {
      order: 1,
      layer: 'controller',
      fileId: 1,
      path: `a/${name}Controller.java`,
      symbol: 'go',
      startLine: 3,
      endLine: 9,
      sentence: `${name} 요청을 받아요`,
    },
    {
      order: 2,
      layer: 'service',
      fileId: 2,
      path: `a/${name}Service.java`,
      symbol: 'run',
      startLine: 5,
      endLine: 8,
      sentence: null,
    },
  ],
})

async function mountMap(props = {}) {
  setActivePinia(createPinia())
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { render: () => null } }],
  })
  const wrapper = mount(FeatureMap, {
    props: { analysisId: 7, units: [], mine: true, ...props },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

describe('FeatureMap (UX-17)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('기능을 고르면 그 기능의 API와 지나는 곳마다 하는 일을 보인다', async () => {
    analysesApi.fetchRoutes.mockResolvedValue({
      routes: [
        route('GET', '/api/posts', 'Post'),
        route('POST', '/api/posts', 'Post'),
        route('GET', '/api/teams', 'Team'),
      ],
    })
    const wrapper = await mountMap()
    expect(wrapper.find('[data-feature="posts"]').attributes('aria-pressed')).toBe('true')
    expect(wrapper.text()).toContain('글 목록 보기')

    await wrapper.find('[data-feature="teams"]').trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('팀 목록 보기')
    expect(wrapper.text()).not.toContain('글 목록 보기')
  })

  it('다섯 개씩 넘기고, 목록에서 고른 API로 바로 간다', async () => {
    analysesApi.fetchRoutes.mockResolvedValue({
      routes: Array.from({ length: 7 }, (_, i) => route('GET', `/api/posts/s${i}`, 'Post')),
    })
    const wrapper = await mountMap()
    expect(wrapper.find('[data-field="feature-page"]').text()).toBe('1–5 / 7')
    await wrapper.find('[data-role="feature-jump"]').setValue('GET /api/posts/s6')
    expect(wrapper.find('[data-field="feature-page"]').text()).toBe('6–7 / 7')
    expect(wrapper.text()).toContain('s6 보기')
  })

  it('파일을 읽는 중이면 진행 수를 알리고, 경로를 못 받으면 조용히 숨긴다', async () => {
    analysesApi.fetchRoutes.mockRejectedValue(new Error('x'))
    const run = { phases: [{ phase: 'DIGEST', status: 'RUNNING', done: 80, total: 1990 }] }
    const making = await mountMap({ picking: true, run })
    expect(making.find('[data-state="feature-picking"]').text()).toContain('80/1,990')
    const none = await mountMap()
    expect(none.find('[data-section="feature-map"]').exists()).toBe(false)
  })
})
