import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import JobPicker from '@/components/job/JobPicker.vue'
import { jobs } from './fixtures'

function mountPicker(props = {}) {
  return mount(JobPicker, { props: { jobs: jobs(), modelValue: null, ...props } })
}

describe('JobPicker (WP-8 AC21·AC23)', () => {
  it('AC21 6개 직무 + "정하지 않음"을 라디오 행으로 그리고 행마다 이름·세분류·한 줄 설명을 보인다', () => {
    const wrapper = mountPicker()

    const radios = wrapper.findAll('input[type="radio"]')
    expect(radios).toHaveLength(7)
    const rows = wrapper.findAll('[data-job-option]')
    expect(rows.map((r) => r.attributes('data-job-option'))).toEqual([
      'APP_SW',
      'DB',
      'SECURITY',
      'UI_UX',
      'ARCHITECTURE',
      'TEST',
      '',
    ])
    const db = wrapper.find('[data-job-option="DB"]')
    expect(db.text()).toContain('DB 엔지니어')
    expect(db.text()).toContain('DB엔지니어링')
    expect(db.text()).toContain('DB엔지니어링 한 줄 설명')
    expect(wrapper.find('[data-job-option=""]').text()).toContain('정하지 않음')
  })

  it('AC21 지금 값을 고른 상태로 보이고, 행을 고르면 코드를(정하지 않음은 null을) 내보낸다', async () => {
    const wrapper = mountPicker({ modelValue: 'DB' })

    expect(wrapper.find('[data-job-option="DB"] input').element.checked).toBe(true)
    expect(wrapper.find('[data-job-option=""] input').element.checked).toBe(false)

    await wrapper.find('[data-job-option="UI_UX"] input').setValue(true)
    await wrapper.find('[data-job-option=""] input').setValue(true)

    expect(wrapper.emitted('update:modelValue')).toEqual([['UI_UX'], [null]])
  })

  it('AC23 action 모드는 "정하지 않음" 없이 행 버튼을 그리고 누르면 pick을 내보낸다', async () => {
    const wrapper = mountPicker({ mode: 'action', jobs: jobs().slice(0, 3) })

    expect(wrapper.findAll('input[type="radio"]')).toHaveLength(0)
    const buttons = wrapper.findAll('button[data-job-option]')
    expect(buttons).toHaveLength(3)

    await wrapper.find('button[data-job-option="SECURITY"]').trigger('click')

    expect(wrapper.emitted('pick')).toEqual([['SECURITY']])
  })

  it('AC23 meta 슬롯으로 행마다 덧붙일 내용을 받는다', () => {
    const wrapper = mount(JobPicker, {
      props: { jobs: jobs().slice(0, 2), mode: 'action' },
      slots: {
        meta: '<template #meta="{ job }"><span data-meta>{{ job.code }}-meta</span></template>',
      },
    })

    expect(wrapper.findAll('[data-meta]').map((m) => m.text())).toEqual(['APP_SW-meta', 'DB-meta'])
  })
})
