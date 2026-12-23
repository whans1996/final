// UX-17 지도 방 노선도: 흐름마다 이름표·네 칸 진행·안 연 "왜?" 수, 역을 누르면 파일, 이름표를 누르면 배우기
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import FlowLineMap from '../FlowLineMap.vue'
import * as analysesApi from '@/api/analyses'

vi.mock('@/api/analyses')

const unit = (id, extra = {}) => ({
  id,
  no: id,
  title: `흐름 ${id}`,
  method: 'POST',
  path: `/api/${id}`,
  source: 'ROUTE',
  nextStage: 'READ',
  progress: { read: false, checked: false, explained: false, interviewAnswered: 0 },
  ...extra,
})
const DONE = {
  nextStage: 'DONE',
  progress: { read: true, checked: true, explained: true, interviewAnswered: 1 },
}
const steps = [
  {
    order: 1,
    fileId: 11,
    layer: 'controller',
    path: 'src/A.java',
    startLine: 3,
    endLine: 9,
    why: '까닭',
  },
  { order: 2, fileId: 12, layer: 'service', path: 'src/B.java', startLine: null, why: '까닭' },
]

async function mountMap(units, props = {}) {
  setActivePinia(createPinia())
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      {
        path: '/analyses/:id/learn/:unitId?',
        name: 'analysis-learn',
        component: { render: () => null },
      },
      { path: '/:p(.*)*', component: { render: () => null } },
    ],
  })
  await router.push('/analyses/7/map')
  const wrapper = mount(FlowLineMap, {
    props: { analysisId: 7, units, mine: true, ...props },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

beforeEach(() => {
  vi.resetAllMocks()
  localStorage.clear()
  analysesApi.fetchFlowUnit.mockImplementation((_, id) => Promise.resolve({ id, steps }))
})

describe('FlowLineMap (UX-17)', () => {
  it('끝낸 흐름·지금 갈 흐름을 구분하고 설명할 수 있는 흐름 수와 이어 가기 버튼을 보인다', async () => {
    const wrapper = await mountMap([unit(1, DONE), unit(2), unit(3)])
    const state = (id) => wrapper.get(`[data-line-flow="${id}"]`).attributes('data-state')
    expect([state(1), state(2), state(3)]).toEqual(['done', 'now', 'todo'])
    expect(wrapper.get('[data-field="line-progress"]').text()).toContain('1/3')
    expect(wrapper.get('[data-action="line-continue"]').text()).toContain('흐름 2')
    // 안 연 왜? 수는 글자로도 읽힌다. 끝낸 흐름에는 없다
    expect(wrapper.get('[data-line-flow="2"]').text()).toContain('왜?를 아직 안 본 파일 2개')
    expect(wrapper.get('[data-line-flow="1"]').text()).not.toContain('왜?를 아직')
  })

  it('역을 누르면 그 파일과 줄을 알린다. 줄이 없으면 파일만', async () => {
    const wrapper = await mountMap([unit(1)])
    await wrapper.get('[data-line-node="11"]').trigger('click')
    await wrapper.get('[data-line-node="12"]').trigger('click')
    expect(wrapper.emitted('select-file')).toEqual([
      [11, '3-9'],
      [12, null],
    ])
  })

  it('흐름 하나를 못 받아도 나머지로 그리고, 내 분석이 아니면 진행을 보이지 않는다', async () => {
    analysesApi.fetchFlowUnit.mockImplementation((_, id) =>
      id === 1 ? Promise.reject(new Error('x')) : Promise.resolve({ id, steps }),
    )
    const wrapper = await mountMap([unit(1), unit(2)], { mine: false })
    expect(wrapper.findAll('[data-line-flow]')).toHaveLength(1)
    expect(wrapper.find('[data-field="line-progress"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="line-continue"]').exists()).toBe(false)
  })
})
