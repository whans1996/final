import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import AnalysisProgressLog from '@/components/analysis/AnalysisProgressLog.vue'

// WP-4 AC8 진행 기록

describe('AnalysisProgressLog', () => {
  it('AC8 비었으면 "파일을 고르고 있어요"를 보인다', () => {
    const wrapper = mount(AnalysisProgressLog, { props: { files: [] } })
    expect(wrapper.find('[data-message="log-empty"]').exists()).toBe(true)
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
})
