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
      aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 0 }))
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

  it('로그아웃하면 비운다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    const store = useAiUsageStore()
    await store.load()
    useAuthStore().clear()
    await flushPromises()
    expect(store.usage).toBeNull()
  })
})
