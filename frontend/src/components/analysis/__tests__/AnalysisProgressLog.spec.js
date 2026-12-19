import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import AnalysisProgressLog from '@/components/analysis/AnalysisProgressLog.vue'

// WP-4 AC8 진행 기록

describe('AnalysisProgressLog', () => {
  it('AC8 비었으면 "파일을 고르고 있어요"를 보인다', () => {
    const wrapper = mount(AnalysisProgressLog, { props: { files: [] } })
    expect(wrapper.find('[data-message="log-empty"]').exists()).toBe(true)
  })

  it('AU-1 AC57 읽은 파일이 층 지도 위에 켜지고 가장 최근 파일이 지금 층·파일이다', async () => {
    const wrapper = mount(AnalysisProgressLog, {
      props: { files: ['src/user/UserController.java'] },
    })
    const map = wrapper.get('[data-role="progress-map"]')
    expect(map.attributes()).toMatchObject({
      'data-current-layer': '컨트롤러',
      'data-current-file': 'UserController.java',
    })
    expect(map.text()).toContain('UserController.java')

    await wrapper.setProps({
      files: ['src/user/UserController.java', 'src/user/UserService.java'],
    })
    expect(wrapper.get('[data-role="progress-map"]').attributes()).toMatchObject({
      'data-current-layer': '서비스',
      'data-current-file': 'UserService.java',
    })
  })

  it('AU-1 AC57 읽은 파일이 없으면 층 지도를 그리지 않는다', () => {
    const wrapper = mount(AnalysisProgressLog, { props: { files: [] } })
    expect(wrapper.find('[data-role="progress-map"]').exists()).toBe(false)
  })

  it('AC8 처음 보는 경로만 순서대로 더하고, 목록에서 빠진 옛 줄은 지우지 않는다', async () => {
    const wrapper = mount(AnalysisProgressLog, { props: { files: ['a.java', 'b.java'] } })
    await wrapper.setProps({ files: ['b.java', 'c.java'] })
    expect(wrapper.findAll('[data-log-line]').map((l) => l.text())).toEqual([
      'a.java',
      'b.java',
      'c.java',
    ])
  })

  it.each([
    ['FETCHING', '코드를 받고 있어요'],
    ['FILTERING', '코드를 받고 있어요'],
    ['SELECTING', '파일을 고르고 있어요'],
    ['EXPLAINING', '개요를 쓰고 있어요'],
  ])('UC-5 AC8 읽은 파일이 없으면 단계(%s)에 맞는 문구를 보인다', (status, text) => {
    const wrapper = mount(AnalysisProgressLog, { props: { files: [], status } })
    expect(wrapper.find('[data-message="log-empty"]').text()).toBe(text)
  })
})
