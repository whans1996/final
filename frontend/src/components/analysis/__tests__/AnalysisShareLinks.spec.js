import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import AnalysisShareLinks from '@/components/analysis/AnalysisShareLinks.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

const TOKEN = 'q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz'

const link = (partial) => ({
  id: 12,
  createdAt: '2026-12-05T14:00:00+09:00',
  expiresAt: '2026-12-12T14:00:00+09:00',
  status: 'ACTIVE',
  ...partial,
})

async function mountLinks() {
  const wrapper = mount(AnalysisShareLinks, { props: { analysisId: 42 } })
  await flushPromises()
  return wrapper
}

describe('AnalysisShareLinks (WP-1 AC20)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC20 목록은 링크별 만료일·상태를 보여 주고 활성 링크만 취소할 수 있다. 활성 수를 change로 보낸다', async () => {
    analysesApi.fetchShareLinks.mockResolvedValue([
      link({ id: 3 }),
      link({ id: 2, status: 'EXPIRED' }),
      link({ id: 1, status: 'REVOKED' }),
    ])
    const wrapper = await mountLinks()

    expect(analysesApi.fetchShareLinks).toHaveBeenCalledWith(42)
    const rows = wrapper.findAll('[data-share-link]')
    expect(rows).toHaveLength(3)
    expect(rows[0].text()).toContain('열림')
    expect(rows[0].text()).toContain('2026.12.12 14:00까지')
    expect(rows[1].text()).toContain('만료')
    expect(rows[2].text()).toContain('취소함')
    expect(wrapper.findAll('[data-action="revoke-share-link"]')).toHaveLength(1)
    expect(wrapper.emitted('change')[0]).toEqual([1])
  })

  it('AC20 링크가 없으면 안내를, 목록을 못 받으면 서버 message를 보여 준다', async () => {
    analysesApi.fetchShareLinks.mockResolvedValue([])
    expect((await mountLinks()).find('[data-message="no-share-links"]').exists()).toBe(true)

    analysesApi.fetchShareLinks.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )
    const failed = await mountLinks()
    expect(failed.find('[data-error="share-links"]').text()).toBe('분석을 찾을 수 없어요.')

    // 점검12 다시 시도로 다시 받는다
    analysesApi.fetchShareLinks.mockResolvedValue([link()])
    await failed.get('[data-action="retry-share-links"]').trigger('click')
    await flushPromises()
    expect(failed.findAll('[data-share-link]')).toHaveLength(1)
  })

  it('AC20 기본 7일로 만들고, 링크를 한 번만 보여 주며 복사할 수 있다. 닫으면 다시 볼 수 없다', async () => {
    analysesApi.fetchShareLinks.mockResolvedValueOnce([]).mockResolvedValue([link()])
    analysesApi.createShareLink.mockResolvedValue({
      id: 12,
      token: TOKEN,
      expiresAt: '2026-12-12T14:00:00+09:00',
    })
    const writeText = vi.fn().mockResolvedValue(undefined)
    vi.stubGlobal('navigator', { clipboard: { writeText } })
    const wrapper = await mountLinks()

    expect(wrapper.find('[data-field="share-days"]').element.value).toBe('7')
    await wrapper.find('[data-action="create-share-link"]').trigger('click')
    await flushPromises()

    expect(analysesApi.createShareLink).toHaveBeenCalledWith(42, 7)
    const url = `${window.location.origin}/shared#${TOKEN}`
    expect(wrapper.find('[data-field="created-link"]').element.value).toBe(url)
    expect(wrapper.find('[data-section="created-link"]').text()).toContain(
      '창을 닫으면 다시 볼 수 없어요',
    )
    expect(wrapper.emitted('change').at(-1)).toEqual([1])

    await wrapper.find('[data-action="copy-share-link"]').trigger('click')
    await flushPromises()
    expect(writeText).toHaveBeenCalledWith(url)
    expect(wrapper.find('[data-action="copy-share-link"]').text()).toBe('복사했어요')

    await wrapper.find('[data-action="close-created"]').trigger('click')
    expect(wrapper.find('[data-section="created-link"]').exists()).toBe(false)
    expect(wrapper.html()).not.toContain(TOKEN)
    vi.unstubAllGlobals()
  })

  it('AC20 기간을 골라 만들고, 5개 한도(409)면 서버 message를 보여 준다', async () => {
    const message = '비밀 링크는 분석당 5개까지 만들 수 있어요. 쓰지 않는 링크를 취소해 주세요.'
    analysesApi.fetchShareLinks.mockResolvedValue([])
    analysesApi.createShareLink.mockRejectedValue(apiError(409, { code: 'ANALYSIS_012', message }))
    const wrapper = await mountLinks()

    await wrapper.find('[data-field="share-days"]').setValue('30')
    await wrapper.find('[data-action="create-share-link"]').trigger('click')
    await flushPromises()

    expect(analysesApi.createShareLink).toHaveBeenCalledWith(42, 30)
    expect(wrapper.find('[data-error="create-share-link"]').text()).toBe(message)
    expect(wrapper.find('[data-section="created-link"]').exists()).toBe(false)
  })

  it('AC20 취소를 누르면 revokeShareLink를 부르고 목록을 다시 받는다', async () => {
    analysesApi.fetchShareLinks
      .mockResolvedValueOnce([link()])
      .mockResolvedValue([link({ status: 'REVOKED' })])
    analysesApi.revokeShareLink.mockResolvedValue(undefined)
    const wrapper = await mountLinks()

    await wrapper.find('[data-action="revoke-share-link"]').trigger('click')
    await flushPromises()

    expect(analysesApi.revokeShareLink).toHaveBeenCalledWith(42, 12)
    expect(wrapper.find('[data-share-link="12"]').text()).toContain('취소함')
    expect(wrapper.emitted('change').at(-1)).toEqual([0])
  })
})
