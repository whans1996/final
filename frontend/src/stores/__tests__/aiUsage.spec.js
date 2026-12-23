import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { flushPromises } from '@vue/test-utils'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { usage } from '@/components/usage/__tests__/fixtures'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/aiUsage')

describe('aiUsage store (F-28a AC11~AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    useAuthStore().setSession({
      accessToken: 'a',
      user: { id: 1, nickname: 'n', level: 'JUNIOR', role: 'USER' },
    })
  })

  it('load는 불러오는 중·불러온 뒤에는 다시 부르지 않고 refresh는 늘 부른다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    const store = useAiUsageStore()
    store.load()
    store.load()
    await flushPromises()
    store.load()
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(1)
    expect(store.item('ANALYSIS')).toMatchObject({ remaining: 2, limit: 5 })

    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 0 }))
    await store.refresh()
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
    expect(store.isExhausted('ANALYSIS')).toBe(true)
    expect(store.isExhausted('INTERVIEW_FEEDBACK')).toBe(false)
  })

  it('실패하면 모르는 것으로 두어 막지 않고 에러 문구를 남긴다', async () => {
    aiUsageApi.fetchAiUsage.mockRejectedValue(apiError(500, { message: '서버 오류' }))
    const store = useAiUsageStore()
    await store.load()
    expect(store.item('ANALYSIS')).toBeNull()
    expect(store.isExhausted('ANALYSIS')).toBe(false)
    expect(store.error).toBe('서버 오류')
  })

  it('리뷰 반영: 받은 사용량의 resetsAt(다음 날 0시)이 지났으면 load가 다시 부른다', async () => {
    vi.useFakeTimers({ toFake: ['Date'] })
    try {
      vi.setSystemTime(new Date('2026-12-04T23:59:00+09:00'))
      aiUsageApi.fetchAiUsage.mockResolvedValue(
        usage({ analysis: 0, resetsAt: '2026-12-05T00:00:00+09:00' }),
      )
      const store = useAiUsageStore()
      await store.load()
      await store.load()
      expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(1)

      vi.setSystemTime(new Date('2026-12-05T00:00:01+09:00'))
      aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 5 }))
      await store.load()
      expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
      expect(store.isExhausted('ANALYSIS')).toBe(false)
    } finally {
      vi.useRealTimers()
    }
  })

  it('Codex P1: 다시 불러오기가 실패하면 이전의 "다 썼음" 값을 버려 막지 않는다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 0 }))
    const store = useAiUsageStore()
    await store.load()
    expect(store.isExhausted('ANALYSIS')).toBe(true)

    aiUsageApi.fetchAiUsage.mockRejectedValue(apiError(500, { message: '서버 오류' }))
    await store.refresh()
    expect(store.item('ANALYSIS')).toBeNull()
    expect(store.isExhausted('ANALYSIS')).toBe(false)
    expect(store.error).toBe('서버 오류')
  })

  it('Codex P2: 화면을 연 채 resetsAt(자정)이 지나면 "다 썼음"을 풀고 다시 불러온다', async () => {
    vi.useFakeTimers({ toFake: ['Date', 'setTimeout', 'clearTimeout'] })
    try {
      vi.setSystemTime(new Date('2026-12-04T23:59:00+09:00'))
      aiUsageApi.fetchAiUsage.mockResolvedValue(
        usage({ analysis: 0, resetsAt: '2026-12-05T00:00:00+09:00' }),
      )
      const store = useAiUsageStore()
      await store.load()
      expect(store.isExhausted('ANALYSIS')).toBe(true)

      aiUsageApi.fetchAiUsage.mockResolvedValue(
        usage({ analysis: 5, resetsAt: '2026-12-06T00:00:00+09:00' }),
      )
      await vi.advanceTimersByTimeAsync(61 * 1000)
      await flushPromises()

      expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
      expect(store.item('ANALYSIS')).toMatchObject({ remaining: 5 })
    } finally {
      vi.useRealTimers()
    }
  })

  it('Codex P2: 다시 불러오기 전이라도 resetsAt이 지난 값은 "다 썼음"으로 보지 않는다', async () => {
    vi.useFakeTimers({ toFake: ['Date'] })
    try {
      vi.setSystemTime(new Date('2026-12-04T23:59:00+09:00'))
      aiUsageApi.fetchAiUsage.mockResolvedValue(
        usage({ analysis: 0, resetsAt: '2026-12-05T00:00:00+09:00' }),
      )
      const store = useAiUsageStore()
      await store.load()
      vi.setSystemTime(new Date('2026-12-05T00:00:01+09:00'))
      expect(store.isExhausted('ANALYSIS')).toBe(false)
    } finally {
      vi.useRealTimers()
    }
  })

  it('로그아웃하면 비운다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    const store = useAiUsageStore()
    await store.load()
    useAuthStore().clear()
    await flushPromises()
    expect(store.usage).toBeNull()
  })
})

describe('aiUsage store AI 잠시 멈춤 (WP-2 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC24 aiAvailable=false면 남은 횟수가 있어도 isBlocked이고, 모르면 막지 않는다', async () => {
    const store = useAiUsageStore()
    expect(store.isPaused()).toBe(false)
    expect(store.isBlocked('ANALYSIS')).toBe(false)

    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    await store.refresh()
    expect(store.isExhausted('ANALYSIS')).toBe(false)
    expect(store.isPaused()).toBe(true)
    expect(store.isBlocked('ANALYSIS')).toBe(true)

    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 0 }))
    await store.refresh()
    expect(store.isPaused()).toBe(false)
    expect(store.isBlocked('ANALYSIS')).toBe(true)
    expect(store.isBlocked('FILE_EXPLANATION')).toBe(false)
  })
})
