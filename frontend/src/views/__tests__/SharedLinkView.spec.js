import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SharedLinkView from '@/views/SharedLinkView.vue'
import * as analysesApi from '@/api/analyses'
import { pendingShareToken, shareTokenOf } from '@/api/shareToken'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

const TOKEN = 'q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz'

describe('SharedLinkView (WP-1 AC19)', () => {
  let replaceState

  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear()
    replaceState = vi.spyOn(window.history, 'replaceState')
  })

  afterEach(() => {
    vi.restoreAllMocks()
    sessionStorage.clear()
  })

  it('AC19 조각에서 토큰을 읽어 주소에서 지우고, 분석 id를 받아 토큰을 두고 분석 화면으로 옮긴다', async () => {
    analysesApi.resolveShareLink.mockResolvedValue({
      analysisId: 42,
      expiresAt: '2026-12-12T14:00:00+09:00',
    })
    const { router } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    await flushPromises()

    expect(replaceState).toHaveBeenCalled()
    const [, , url] = replaceState.mock.calls[0]
    expect(url).toBe('/shared')
    expect(analysesApi.resolveShareLink).toHaveBeenCalledWith(TOKEN)
    expect(shareTokenOf(42)).toBe(TOKEN)
    expect(pendingShareToken()).toBeNull()
    // 분석 화면 route는 lazy import라 이동이 한 박자 늦게 끝난다
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/analyses/42'))
  })

  it('AC19 만료·취소된 링크(404)면 안내를 보여 주고 토큰을 남기지 않는다', async () => {
    analysesApi.resolveShareLink.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없습니다.' }),
    )
    const { wrapper, router } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    await flushPromises()

    expect(wrapper.text()).toContain('링크가 만료되었거나 취소되었어요')
    expect(shareTokenOf(42)).toBeNull()
    expect(pendingShareToken()).toBeNull()
    expect(router.currentRoute.value.path).toBe('/shared')
  })

  it('AC19 토큰 없이 열면 부르지 않고 안내를 보여 준다', async () => {
    const { wrapper } = await mountAt(SharedLinkView, '/shared')
    await flushPromises()

    expect(analysesApi.resolveShareLink).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('링크가 만료되었거나 취소되었어요')
  })
})
