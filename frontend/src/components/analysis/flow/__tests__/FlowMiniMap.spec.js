// FR-1d AC52 스텝퍼 작은 지도 (이슈 #591, docs/specs/FR-1-ui.md 4.8절)
import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import FlowMiniMap from '../FlowMiniMap.vue'
import { setMotionPreference } from '@/composables/useReducedMotion'

const STEPS = [
  { order: 1, layer: 'vue' },
  { order: 2, layer: 'controller' },
  { order: 3, layer: 'service' },
  { order: 4, layer: 'mapper' },
]

function states(wrapper) {
  return Object.fromEntries(
    wrapper
      .findAll('[data-mini-layer]')
      .map((li) => [li.attributes('data-mini-layer'), li.attributes('data-state')]),
  )
}

afterEach(() => {
  setMotionPreference(null)
  localStorage.clear()
})

describe('FlowMiniMap (FR-1d AC52)', () => {
  it('AC52 층 네 줄에서 지금 단계의 층을 짚고 지나온 층·남은 층을 글자로 구분한다', () => {
    const wrapper = mount(FlowMiniMap, { props: { steps: STEPS, index: 2 } })

    expect(states(wrapper)).toEqual({
      fe: 'passed',
      controller: 'passed',
      service: 'now',
      db: 'todo',
    })
    const now = wrapper.get('[data-mini-layer="service"]')
    expect(now.attributes('aria-current')).toBe('step')
    expect(now.text()).toContain('지금')
    expect(wrapper.get('[data-mini-layer="fe"]').text()).toContain('지나옴')
    expect(wrapper.get('[data-mini-layer="db"]').attributes('aria-current')).toBeUndefined()
  })

  it('AC52 단계를 넘기면 지금 층과 요청 점이 따라간다', async () => {
    const wrapper = mount(FlowMiniMap, { props: { steps: STEPS, index: 0 } })
    expect(states(wrapper).fe).toBe('now')
    expect(wrapper.get('[data-role="mini-map-dot"]').attributes('style')).toContain('top: 12.5%')

    await wrapper.setProps({ index: 3 })
    expect(states(wrapper).db).toBe('now')
    expect(wrapper.get('[data-role="mini-map-dot"]').attributes('style')).toContain('top: 87.5%')
  })

  it('AC52 설정·파일 등 다른 layer도 네 줄 중 하나에 놓는다 (config → Controller, 모르는 것 → Service)', () => {
    const wrapper = mount(FlowMiniMap, {
      props: {
        steps: [
          { order: 1, layer: 'config' },
          { order: 2, layer: 'domain' },
        ],
        index: 1,
      },
    })
    expect(states(wrapper)).toEqual({
      fe: 'todo',
      controller: 'passed',
      service: 'now',
      db: 'todo',
    })
  })

  it('AC52·AC43 요청 점은 한 번 옮겨 가고(0.42s), 모션 끄기면 옮겨 가는 움직임 없이 그 자리다', () => {
    const moving = mount(FlowMiniMap, { props: { steps: STEPS, index: 1 } })
    expect(moving.get('[data-role="mini-map-dot"]').attributes('style')).toContain(
      'transition: top var(--vn-dur-draw) var(--vn-ease)',
    )

    setMotionPreference('off')
    const still = mount(FlowMiniMap, { props: { steps: STEPS, index: 1 } })
    expect(still.get('[data-role="mini-map-dot"]').attributes('style')).toContain(
      'transition: none',
    )
  })

  it('AC52 단계 layer가 비어 있으면 어느 층도 지금으로 짚지 않는다 (거짓 위치 없음)', () => {
    const wrapper = mount(FlowMiniMap, {
      props: { steps: [{ order: 1, layer: null }], index: 0 },
    })
    expect(Object.values(states(wrapper))).toEqual(['todo', 'todo', 'todo', 'todo'])
    expect(wrapper.find('[data-role="mini-map-dot"]').exists()).toBe(false)
  })

  it('AC52 단계가 없으면 짚을 층도 요청 점도 없다', () => {
    const wrapper = mount(FlowMiniMap, { props: { steps: [], index: 0 } })
    expect(Object.values(states(wrapper))).toEqual(['todo', 'todo', 'todo', 'todo'])
    expect(wrapper.find('[data-role="mini-map-dot"]').exists()).toBe(false)
  })
})
