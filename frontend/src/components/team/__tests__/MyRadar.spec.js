import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import MyRadar from '@/components/team/MyRadar.vue'

const axis = (area, label, mine, required) => ({
  area,
  label,
  mine,
  required,
  understood: mine === null ? 0 : 1,
  total: mine === null ? 0 : 2,
})

describe('MyRadar FR-1h AC90', () => {
  it('AC90 내 값(실선)과 요구선(점선)을 그림과 표로 보이고 요구선보다 낮은 영역을 적는다', () => {
    const wrapper = mount(MyRadar, {
      props: {
        radar: {
          jobRole: 'BACKEND',
          jobRoleLabel: '백엔드',
          participating: true,
          axes: [
            axis('FE', '프론트엔드', 50, 30),
            axis('BE', '백엔드', 50, 80),
            axis('NETWORK', '통신·네트워크', null, 60),
            axis('CS', 'CS', 100, 60),
            axis('DB', '데이터베이스', 0, 70),
          ],
        },
      },
    })
    expect(wrapper.text()).toContain('백엔드')
    expect(wrapper.find('[data-role="required-line"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="mine-line"]').exists()).toBe(true)
    expect(wrapper.find('[data-axis="BE"]').text()).toContain('50%')
    expect(wrapper.find('[data-axis="BE"]').text()).toContain('80%')
    expect(wrapper.find('[data-axis="NETWORK"]').text()).toContain('아직 없음')
    expect(wrapper.find('[data-role="radar-below"]').text()).toBe(
      '요구선보다 낮은 영역: 백엔드 · 데이터베이스',
    )
    expect(wrapper.find('[data-role="radar-not-connected"]').exists()).toBe(false)
  })

  it('AC90 연결하지 않았으면 안내를 보이고 내 선을 그리지 않는다', () => {
    const wrapper = mount(MyRadar, {
      props: {
        radar: {
          jobRole: 'UNDECIDED',
          jobRoleLabel: '아직 모름',
          participating: false,
          axes: [axis('FE', '프론트엔드', null, 50), axis('BE', '백엔드', null, 50)],
        },
      },
    })
    expect(wrapper.find('[data-role="radar-not-connected"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="mine-line"]').exists()).toBe(false)
  })
})
