import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import CodeSearchBox from '@/components/analysis/CodeSearchBox.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

async function searchFor(wrapper, q) {
  await wrapper.find('input[name="q"]').setValue(q)
  await wrapper.find('form').trigger('submit')
  await flushPromises()
}

describe('CodeSearchBox (WP-11 AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC14 결과 줄을 누르면 파일 id와 줄 번호를, 경로만 맞은 결과는 줄 없이 알린다', async () => {
    analysesApi.searchAnalysisCode.mockResolvedValue({
      query: 'transaction',
      hits: [
        { fileId: 4120, path: 'src/OrderService.java', line: 42, preview: '    @Transactional' },
        { fileId: 4133, path: 'src/TransactionConfig.java', line: null, preview: null },
      ],
      truncated: true,
    })
    const wrapper = mount(CodeSearchBox, { props: { analysisId: 42 } })

    await searchFor(wrapper, 'transaction')

    const hits = wrapper.findAll('[data-action="open-hit"]')
    expect(hits[0].text()).toContain('42줄')
    expect(hits[0].text()).toContain('@Transactional')
    await hits[0].trigger('click')
    await hits[1].trigger('click')
    expect(wrapper.emitted('select')).toEqual([
      [4120, 42],
      [4133, null],
    ])
    expect(wrapper.find('[data-message="hits-truncated"]').text()).toContain('50곳까지만')
  })

  it('AC14 결과가 없으면 "찾은 곳이 없어요"', async () => {
    analysesApi.searchAnalysisCode.mockResolvedValue({ query: 'zzz', hits: [], truncated: false })
    const wrapper = mount(CodeSearchBox, { props: { analysisId: 42 } })

    await searchFor(wrapper, 'zzz')

    expect(wrapper.find('[data-message="no-hit"]').text()).toBe('찾은 곳이 없어요.')
  })

  it('AC14 두 글자 미만이면 요청하지 않고 안내하며, 서버 오류는 문구를 보인다', async () => {
    const wrapper = mount(CodeSearchBox, { props: { analysisId: 42 } })

    await searchFor(wrapper, ' a ')
    expect(analysesApi.searchAnalysisCode).not.toHaveBeenCalled()
    expect(wrapper.find('[data-error="code-search"]').text()).toContain('2글자 이상')

    analysesApi.searchAnalysisCode.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_031', message: '분석이 끝난 뒤에 쓸 수 있습니다.' }),
    )
    await searchFor(wrapper, 'order')
    expect(wrapper.find('[data-error="code-search"]').text()).toBe(
      '분석이 끝난 뒤에 쓸 수 있습니다.',
    )
  })

  it('AC14 다른 분석으로 바뀌면 이전 결과를 지운다 (리뷰)', async () => {
    analysesApi.searchAnalysisCode.mockResolvedValue({
      query: 'order',
      hits: [{ fileId: 1, path: 'a.java', line: 1, preview: 'order' }],
      truncated: false,
    })
    const wrapper = mount(CodeSearchBox, { props: { analysisId: 42 } })
    await searchFor(wrapper, 'order')
    expect(wrapper.findAll('[data-action="open-hit"]')).toHaveLength(1)

    await wrapper.setProps({ analysisId: 43 })

    expect(wrapper.findAll('[data-action="open-hit"]')).toHaveLength(0)
  })
})
