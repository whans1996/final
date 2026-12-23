// 실패하는 길 (UX-18 AC10): 멈춘 곳 고르기, 돌아오는 길, 지도에서 바꿔 보기
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import CityMap from '../CityMap.vue'
import WayRoad from '../WayRoad.vue'
import { backRoad, cityLayout, cityOf, failStop, stopsOf } from '../cityLayout'
import { roadLayout } from '../road'

const file = (id) => ({ fileId: id, name: `F${id}.java`, path: `a/F${id}.java` })
const layer = (group, id) => ({
  group,
  modules: [{ key: `m${id}@${group}`, name: `m${id}`, files: [file(id)] }],
})
const MAP = {
  layers: [
    layer('SCREEN', 1),
    layer('API', 2),
    layer('SERVICE', 3),
    layer('DATA', 4),
    layer('CONFIG', 9),
  ],
}
const step = (id, sentence = `s${id}`) => ({
  order: id,
  fileId: id,
  path: `a/F${id}.java`,
  sentence,
})
const STEPS = [1, 2, 3, 4].map((id) => step(id))
const FAIL = {
  summary: '401을 돌려줘요.',
  steps: [2, 3, 4].map((id) => step(id)).concat(step(3, '비밀번호가 달라서 멈춰요.'), step(9)),
}

describe('실패하는 길', () => {
  beforeEach(() => localStorage.clear())

  it('UX18 AC22 길 위의 마지막 단계에서 멈추고, 길에 없는 오류 처리 파일은 건너뛴다', () => {
    const city = cityOf(MAP, [{ steps: STEPS }])
    const { stops } = stopsOf(STEPS, city.byFile)
    expect(failStop(FAIL.steps, stops, city.byFile)).toMatchObject({
      index: 2,
      step: { sentence: '비밀번호가 달라서 멈춰요.' },
    })
    expect(failStop([step(9)], stops, city.byFile)).toBeNull()
    for (const width of [1100, 360]) {
      const l = cityLayout(city, { width, stops })
      const road = backRoad(l, 2)
      expect(road.d).toMatch(/^M/)
      expect(road.barrier[0]).toBeGreaterThan(0)
      expect(road.barrier[0]).toBeLessThan(l.width)
      expect(backRoad(l, 0).d).toBeNull()
    }
  })

  it('UX18 AC22 "실패하면"을 누르면 멈춘 곳을 보이고, 돌아가면 화면에 무엇이 보이는지 말하고, 다시 성공하는 길로 바꾼다', async () => {
    vi.stubGlobal('scrollTo', vi.fn())
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:p(.*)*', component: { render: () => null } }],
    })
    const w = mount(CityMap, {
      props: { map: MAP, steps: STEPS, fail: FAIL },
      global: { plugins: [router] },
    })
    await w.get('[data-action="city-fail"]').trigger('click')
    const card = () => w.get('[data-section="city-fail"]')
    expect(w.find('[data-section="city-here"]').exists()).toBe(false)
    expect(card().text()).toContain('멈춘 곳')
    expect(card().get('[data-field="fail-sentence"]').text()).toBe('비밀번호가 달라서 멈춰요.')
    expect(w.find('[data-way="back-road"]').exists()).toBe(true)
    await card().get('[data-action="fail-walk"]').trigger('click')
    await flushPromises()
    expect(card().get('[data-field="fail-file"]').text()).toBe('F1.java')
    expect(card().get('[data-field="fail-sentence"]').text()).toBe('401을 돌려줘요.')
    await card().get('[data-action="fail-close"]').trigger('click')
    expect(w.get('[data-section="city-here"]').attributes('data-stop')).toBe('1')
    expect(w.find('[data-way="back-road"]').exists()).toBe(false)
    // 다른 길로 바꾸면 실패 보기도 닫힌다
    await w.get('[data-action="city-fail"]').trigger('click')
    await w.setProps({ steps: STEPS.slice(0, 2), fail: null })
    expect(w.find('[data-section="city-fail"]').exists()).toBe(false)
    expect(w.find('[data-action="city-fail"]').exists()).toBe(false)
    vi.unstubAllGlobals()
  })

  it('UX18 AC24 틀린 문항 자리의 길이 끊겨 보인다', () => {
    const w = mount(WayRoad, {
      props: {
        stops: [
          { label: '1번', known: true },
          { label: '2번', known: false, broken: true },
        ],
        at: 0,
        complete: true,
      },
    })
    expect(w.findAll('[data-way="gap"]')).toHaveLength(1)
  })

  it('UX18 AC24 세로 길에도 도착 문이 마지막 정류장 아래에 선다', () => {
    const g = roadLayout({ count: 3, width: 340, goal: true, buddy: 92 })
    expect(g.vertical).toBe(true)
    expect(g.end[1] - 140).toBeGreaterThan(g.stops.at(-1)[1] + 30)
    expect(g.end[1]).toBeLessThan(g.height)
  })
})
