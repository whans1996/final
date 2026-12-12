import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import FileDiffView from '@/components/analysis/FileDiffView.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

async function mountDiff(props = {}) {
  const wrapper = mount(FileDiffView, {
    props: { analysisId: 42, path: 'src/OrderService.java', base: 40, ...props },
  })
  await flushPromises()
  return wrapper
}

describe('FileDiffView (WP-11 AC17)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC17 hunk마다 시작 줄과 더한 줄·뺀 줄을 기호(+·−)와 함께 보인다', async () => {
    analysesApi.fetchFileDiff.mockResolvedValue({
      path: 'src/OrderService.java',
      hunks: [
        {
          oldStart: 40,
          newStart: 41,
          lines: [
            { type: 'CONTEXT', text: '  create() {' },
            { type: 'REMOVED', text: '    return save();' },
            { type: 'ADDED', text: '    Order o = save();' },
          ],
        },
      ],
      truncated: false,
    })

    const wrapper = await mountDiff()

    expect(analysesApi.fetchFileDiff).toHaveBeenCalledWith(
      42,
      { path: 'src/OrderService.java', base: 40 },
      { signal: expect.any(AbortSignal) },
    )
    expect(wrapper.find('[data-hunk]').text()).toContain('이전 40줄 · 지금 41줄부터')
    const lines = wrapper.findAll('[data-line-type]')
    expect(lines.map((l) => l.attributes('data-line-type'))).toEqual([
      'CONTEXT',
      'REMOVED',
      'ADDED',
    ])
    expect(lines[1].text()).toContain('−')
    expect(lines[1].text()).toContain('뺀 줄')
    expect(lines[2].text()).toContain('+')
    expect(lines[2].classes()).toContain('bg-success-soft')
    expect(wrapper.find('[data-message="diff-truncated"]').exists()).toBe(false)
  })

  it('AC17 2,000줄을 넘으면 일부만 비교했다고 알리고, 차이가 없으면 그렇게 말한다', async () => {
    analysesApi.fetchFileDiff.mockResolvedValue({
      path: 'src/OrderService.java',
      hunks: [],
      truncated: true,
    })

    const wrapper = await mountDiff()

    expect(wrapper.find('[data-message="diff-truncated"]').text()).toContain('2,000줄')
    expect(wrapper.find('[data-message="no-diff"]').exists()).toBe(true)
  })

  it('AC17 에러면 서버 문구를 보인다', async () => {
    analysesApi.fetchFileDiff.mockRejectedValue(
      apiError(400, { code: 'CHANGES_400', message: '비교할 수 없는 버전입니다.' }),
    )

    const wrapper = await mountDiff()

    expect(wrapper.text()).toContain('비교할 수 없는 버전입니다.')
  })
})
