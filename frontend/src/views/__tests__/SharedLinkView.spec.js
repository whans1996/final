import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SharedLinkView from '@/views/SharedLinkView.vue'
import * as analysesApi from '@/api/analyses'
import { pendingShareToken, shareTokenOf } from '@/api/shareToken'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

const TOKEN = 'q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz'

describe('SharedLinkView (WP-1 AC19)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear()
  })

  afterEach(() => {
    vi.restoreAllMocks()
    sessionStorage.clear()
  })

  it('AC19 조각에서 토큰을 읽어 주소에서 지우고, 분석 id를 받아 토큰을 두고 분석 화면으로 옮긴다', async () => {
    let routeWhenResolving = null
    const ctx = {}
    analysesApi.resolveShareLink.mockImplementation(async () => {
      routeWhenResolving = ctx.router.currentRoute.value.fullPath
      return { analysisId: 42, expiresAt: '2026-12-12T14:00:00+09:00' }
    })
    const { router } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    ctx.router = router
    await flushPromises()

    // 주소창뿐 아니라 router 상태(fullPath·방문 기록 state)에서도 토큰을 지운 뒤에 부른다 (PR② reviewer)
    expect(routeWhenResolving).toBe('/shared')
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
    expect(router.currentRoute.value.fullPath).toBe('/shared')
  })

  it('AC19 응답 전에 화면을 떠나면 늦은 응답으로 분석 화면에 끌고 가지 않는다', async () => {
    let resolve
    analysesApi.resolveShareLink.mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper, router } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    await flushPromises()

    await router.push('/')
    wrapper.unmount()
    resolve({ analysisId: 42, expiresAt: '2026-12-12T14:00:00+09:00' })
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/')
    expect(shareTokenOf(42)).toBeNull()
  })

  it('AC19 조각이 깨진 % 인코딩이어도 멈추지 않고 만료 안내를 보여 준다', async () => {
    const { wrapper, router } = await mountAt(SharedLinkView, '/shared#%E0%A4%A')
    await flushPromises()

    expect(analysesApi.resolveShareLink).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('링크가 만료되었거나 취소되었어요')
    expect(pendingShareToken()).toBeNull()
    expect(router.currentRoute.value.fullPath).toBe('/shared')
  })

  it('AC19 토큰 없이 열면 부르지 않고 안내를 보여 준다', async () => {
    const { wrapper } = await mountAt(SharedLinkView, '/shared')
    await flushPromises()

    expect(analysesApi.resolveShareLink).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('링크가 만료되었거나 취소되었어요')
  })
})
