import { beforeEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'

vi.mock('@/api/analyses', () => ({
  fetchJourney: vi.fn(),
  markJourneyFile: vi.fn(),
  completeJourneyTour: vi.fn(),
}))
import { completeJourneyTour, fetchJourney, markJourneyFile } from '@/api/analyses'
import { loadJourney, resetJourneys, useJourney } from '../useJourney'

const base = (over = {}) => ({
  read: { tourDone: false, readFiles: 0, totalFiles: 3, goal: 3, readFileIds: [], done: false },
  organize: { checked: 0, goal: 2, linked: 2, done: false },
  solve: { answered: 0, total: 0, submitted: false, done: true },
  speak: { answered: 0, goal: 3, questions: 0, available: true, done: false },
  next: { kind: 'TOUR', targetId: null, name: null },
  ...over,
})

describe('useJourney (UX-7 AC49·AC50)', () => {
  beforeEach(() => {
    resetJourneys()
    vi.clearAllMocks()
  })

  it('AC49 같은 분석을 여러 곳이 불러도 요청은 한 번이고 값을 함께 본다', async () => {
    fetchJourney.mockResolvedValue(base())
    const a = useJourney(7)
    const b = useJourney(() => 7)
    await Promise.all([a.load(), b.load(), loadJourney(7)])
    expect(fetchJourney).toHaveBeenCalledTimes(1)
    expect(b.journey.value.next.kind).toBe('TOUR')
  })

  it('AC50 읽음을 남기면 모든 사용처의 읽음 표시가 바뀐다', async () => {
    fetchJourney.mockResolvedValue(base())
    markJourneyFile.mockResolvedValue(
      base({ read: { ...base().read, readFiles: 1, readFileIds: [11] } }),
    )
    const a = useJourney(7)
    const b = useJourney(7)
    await a.load()
    expect(b.isRead(11)).toBe(false)
    await a.setRead(11, true)
    await nextTick()
    expect(markJourneyFile).toHaveBeenCalledWith(7, 11, true)
    expect(b.isRead(11)).toBe(true)
  })

  it('AC50 투어 완료를 남긴다, 실패하면 값을 그대로 둔다', async () => {
    fetchJourney.mockResolvedValue(base())
    completeJourneyTour.mockRejectedValueOnce(new Error('x'))
    const a = useJourney(7)
    await a.load()
    expect(await a.finishTour()).toBe(false)
    expect(a.journey.value.read.tourDone).toBe(false)
  })

  it('불러오기에 실패하면 null이다 (막대를 그리지 않는다)', async () => {
    fetchJourney.mockRejectedValue(new Error('401'))
    const a = useJourney(9)
    await a.load()
    expect(a.journey.value).toBeNull()
  })

  it('AC51 진행은 회원마다 따로 두고, 로그아웃하면 이전 회원 진행을 보이지도 묻지도 않는다 (PR #561 Codex)', async () => {
    setActivePinia(createPinia())
    const auth = useAuthStore()
    try {
      auth.setSession({
        accessToken: 'a',
        user: { id: 1, nickname: 'a', level: 'BEGINNER', role: 'USER' },
      })
      fetchJourney.mockResolvedValueOnce(base({ read: { ...base().read, readFileIds: [5] } }))
      const j = useJourney(7)
      await loadJourney(7)
      expect(j.isRead(5)).toBe(true)

      auth.clear()
      await nextTick()
      expect(j.journey.value).toBeNull()
      expect(await loadJourney(7)).toBeNull()
      expect(fetchJourney).toHaveBeenCalledTimes(1)

      auth.setSession({
        accessToken: 'b',
        user: { id: 2, nickname: 'b', level: 'BEGINNER', role: 'USER' },
      })
      fetchJourney.mockResolvedValueOnce(base())
      expect(j.journey.value).toBeNull()
      await loadJourney(7)
      expect(j.isRead(5)).toBe(false)
      expect(fetchJourney).toHaveBeenCalledTimes(2)
    } finally {
      setActivePinia(undefined)
    }
  })
})
