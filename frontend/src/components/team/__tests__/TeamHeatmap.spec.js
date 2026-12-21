import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import TeamHeatmap from '@/components/team/TeamHeatmap.vue'

const AREAS = ['FE', 'BE', 'NETWORK', 'CS', 'DB']

describe('TeamHeatmap FR-1h AC88', () => {
  it('AC88 모듈 행 × 영역 열에 비율과 이해한 수/전체 수를 글자로 보이고 빈 칸은 –', () => {
    const wrapper = mount(TeamHeatmap, {
      props: {
        heatmap: {
          areas: AREAS,
          cells: [
            { module: 'backend/src/main/java/com/demo/auth', area: 'BE', understood: 3, total: 4 },
            { module: 'frontend/src/views', area: 'FE', understood: 1, total: 3 },
          ],
          contributorCount: 3,
          hidden: false,
        },
      },
    })
    const rows = wrapper.findAll('[data-heatmap-module]')
    expect(rows).toHaveLength(2)
    expect(rows[0].find('th').text()).toBe('…/demo/auth')
    expect(rows[0].find('th').attributes('title')).toBe('backend/src/main/java/com/demo/auth')
    const be = wrapper.find('[data-cell="backend/src/main/java/com/demo/auth|BE"]')
    expect(be.text()).toContain('75%')
    expect(be.text()).toContain('3/4')
    expect(wrapper.find('[data-cell="frontend/src/views|FE"]').text()).toContain('33%')
    expect(wrapper.find('[data-cell="frontend/src/views|DB"]').text()).toBe('–자료 없음')
    expect(wrapper.findAll('th[data-area]').map((th) => th.text())).toEqual([
      '프론트엔드',
      '백엔드',
      '통신·네트워크',
      'CS',
      '데이터베이스',
    ])
    expect(wrapper.find('[data-role="heatmap-note"]').text()).toContain('3명')
  })

  it('AC88 합계를 숨겼으면 이유를, 칸이 없으면 안내를 보인다', () => {
    const hidden = mount(TeamHeatmap, {
      props: { heatmap: { areas: AREAS, cells: [], contributorCount: 2, hidden: true } },
    })
    expect(hidden.find('[data-role="heatmap-hidden"]').exists()).toBe(true)
    expect(hidden.find('[data-role="heatmap-note"]').exists()).toBe(false)

    const empty = mount(TeamHeatmap, {
      props: { heatmap: { areas: AREAS, cells: [], contributorCount: 0, hidden: false } },
    })
    expect(empty.find('[data-role="heatmap-empty"]').exists()).toBe(true)
  })
})
