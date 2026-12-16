import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import SharedLinkView from '@/views/SharedLinkView.vue'
import * as analysesApi from '@/api/analyses'
import { pendingShareToken, shareTokenOf } from '@/api/shareToken'
import { apiError, mountAt } from '@/views/__tests__/viewTestUtils'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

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
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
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

describe('SharedLinkView 물음길 (NU-1e AC-E6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear()
    // 여는 중 화면을 보려고 응답하지 않는다
    analysesApi.resolveShareLink.mockReturnValue(new Promise(() => {}))
  })

  afterEach(() => {
    restoreBrowserMocks()
    sessionStorage.clear()
  })

  it('NU1e AC-E6 여는 중에는 "?"가 끝점까지 길로 한 번 그려지고(QPath, 반복 없음) 문장으로 상태를 알린다', async () => {
    const { wrapper } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    await flushPromises()

    const opening = wrapper.get('[data-role="shared-opening"]')
    const line = opening.get('[data-role="path-line"]')
    expect(line.element.closest('svg').getAttribute('aria-hidden')).toBe('true')
    expect(line.attributes('style')).toContain('vn-draw 1600ms')
    expect(opening.find('[data-role="glow-dot"]').exists()).toBe(false)
    expect(opening.findAll('svg').every((svg) => svg.attributes('aria-hidden') === 'true')).toBe(
      true,
    )
    expect(wrapper.get('[role="status"]').text()).toBe('공유된 분석을 여는 중…')
  })

  it('NU1e AC-E6 동작 줄이기면 길이 다 그려진 채로 보인다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    await flushPromises()

    const style = wrapper.get('[data-role="path-line"]').attributes('style')
    expect(style).not.toContain('vn-draw')
    expect(style).toContain('stroke-dashoffset: 0')
  })

  it('NU1e AC-E6 만료면 길이 끊긴 "?" 그림(aria-hidden)과 data-message=shared-error 문장을 보인다', async () => {
    analysesApi.resolveShareLink.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )
    const { wrapper } = await mountAt(SharedLinkView, `/shared#${TOKEN}`)
    await flushPromises()

    expect(wrapper.get('[data-role="shared-broken"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('[data-role="shared-opening"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="shared-error"]').text()).toBe(
      '링크를 보낸 사람에게 새 링크를 받아 주세요.',
    )
  })
})
