// FR-1d AC41·AC48 배우기 방 흐름 목록: 추천 순서 + "다음 추천" 하나 크게, 잠금 없음, 내가 고른 코드 표시
import { describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import FlowUnitHome from '../FlowUnitHome.vue'
import { flowList } from './fixtures'

vi.mock('@/api/analyses')

function list(units) {
  return flowList({ units })
}

function unit(id, no, nextStage, extra = {}) {
  return {
    id,
    no,
    title: `흐름 ${no}`,
    oneLine: `흐름 ${no} 한 줄`,
    method: 'GET',
    path: `/api/${no}`,
    stepCount: 4,
    grounded: true,
    progress: {
      read: nextStage !== 'READ',
      checked: false,
      explained: nextStage === 'DONE',
      interviewAnswered: 0,
    },
    nextStage,
    source: 'ROUTE',
    ...extra,
  }
}

function mountHome(units, props = {}) {
  return mount(FlowUnitHome, {
    props: { analysis: { id: 7, status: 'DONE' }, list: list(units), mine: true, ...props },
    global: { stubs: { FlowGlance: true, FlowToolsBar: true } },
  })
}

describe('FlowUnitHome (FR-1d AC41·AC48)', () => {
  it('AC41 추천 순서(목록 순서)에서 아직 안 끝난 첫 흐름이 "다음 추천"으로 크게 보이고 누르면 연다', async () => {
    const units = [unit(1, 1, 'DONE'), unit(2, 2, 'CHECK'), unit(3, 3, 'READ')]
    const wrapper = mountHome(units)

    const next = wrapper.get('[data-role="next-recommended"]')
    expect(next.get('[data-field="flow-title"]').text()).toBe('흐름 2')
    expect(next.text()).toContain('다음 추천')
    await next.get('[data-action="open-flow-unit"]').trigger('click')
    expect(wrapper.emitted('open')[0][0].id).toBe(2)
  })

  it('AC41 나머지도 잠그지 않고 순서대로 누를 수 있다 (끝난 흐름·뒤 흐름 모두)', async () => {
    const units = [unit(1, 1, 'DONE'), unit(2, 2, 'CHECK'), unit(3, 3, 'READ')]
    const wrapper = mountHome(units)

    const rows = wrapper.findAll('[data-role="flow-unit-list"] [data-flow-unit]')
    expect(rows.map((r) => r.attributes('data-flow-unit'))).toEqual(['1', '2', '3'])
    for (const row of rows) {
      const button = row.get('[data-action="open-flow-unit"]')
      expect(button.attributes('disabled')).toBeUndefined()
      expect(button.attributes('aria-disabled')).toBeUndefined()
    }
    await rows[2].get('[data-action="open-flow-unit"]').trigger('click')
    expect(wrapper.emitted('open')[0][0].id).toBe(3)
  })

  it('AC41 모두 끝났거나 내 분석이 아니면 "다음 추천" 카드가 없다', () => {
    expect(
      mountHome([unit(1, 1, 'DONE')])
        .find('[data-role="next-recommended"]')
        .exists(),
    ).toBe(false)
    expect(
      mountHome([unit(1, 1, 'READ')], { mine: false })
        .find('[data-role="next-recommended"]')
        .exists(),
    ).toBe(false)
  })

  it('AC48 내가 고른 코드로 만든 단원(source CUSTOM)은 자동 흐름과 구분해 "내가 고른 코드"를 단다', () => {
    const wrapper = mountHome([
      unit(1, 1, 'READ'),
      unit(9, 2, 'READ', { source: 'CUSTOM', method: 'CUSTOM', path: 'src/a/A.java' }),
    ])
    const rows = wrapper.findAll('[data-role="flow-unit-list"] [data-flow-unit]')
    expect(rows[0].find('[data-badge="custom"]').exists()).toBe(false)
    expect(rows[1].get('[data-badge="custom"]').text()).toBe('내가 고른 코드')
    // 선택 단원은 METHOD 경로 대신 고른 코드 경로만 작게
    expect(rows[1].get('[data-field="flow-route"]').text()).toBe('src/a/A.java')
  })

  it('AC46 만드는 중인 선택 단원은 "만드는 중" 이름표를 달고 다음 추천에서 빠진다', () => {
    const wrapper = mountHome([
      unit(9, 101, 'READ', { source: 'CUSTOM', status: 'PENDING' }),
      unit(2, 2, 'READ'),
    ])
    expect(wrapper.get('[data-flow-unit="9"] [data-badge="building"]').text()).toBe('만드는 중')
    expect(wrapper.get('[data-role="next-recommended"] [data-field="flow-title"]').text()).toBe(
      '흐름 2',
    )
  })

  it('UX-17 AC28 대표 흐름 밖의 기능은 지도에서 볼 수 있다고 알리고, 누르면 지도로 보낸다', async () => {
    const wrapper = mountHome([unit(1, 1, 'READ')])
    await wrapper.get('[data-action="more-flows"]').trigger('click')
    expect(wrapper.emitted('tool')).toEqual([['features']])
    expect(mountHome([]).find('[data-section="more-flows"]').exists()).toBe(false)
  })

  it('UX18 AC14 흐름이 큰 길의 정류장으로 서고, 많으면 지금 흐름 둘레 5개만 세운다', () => {
    const explained = (id, no) => {
      const u = unit(id, no, 'INTERVIEW')
      return { ...u, progress: { ...u.progress, explained: true } }
    }
    const many = [1, 2, 3, 4].map((n) => explained(n, n))
    many.push(...[5, 6, 7, 8].map((n) => unit(n, n, 'READ')))
    many.forEach((u) => u.id < 5 && (u.nextStage = 'DONE'))
    const road = mountHome(many).getComponent({ name: 'WayRoad' })
    expect(road.props('stops').map((s) => s.label)).toEqual([3, 4, 5, 6, 7].map((n) => `흐름 ${n}`))
    expect(road.props('stops').map((s) => s.known)).toEqual([true, true, false, false, false])
    expect(road.props('at')).toBe(2)
  })
})
