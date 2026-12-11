import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { flushPromises } from '@vue/test-utils'
import * as api from '@/api/analysisExplanations'
import { POLL_INTERVAL_MS, useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { apiError } from '@/views/__tests__/viewTestUtils'
import {
  explanationsResponse,
  fileExplanation,
  levelEntry,
  levelsResponse,
} from '@/components/analysis/__tests__/levelFixtures'

vi.mock('@/api/analysisExplanations')

describe('analysisExplanations store (WP-6 AC13·AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers()
    setActivePinia(createPinia())
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC13 만든 수준을 고르면 그 수준 설명을 한 번만 불러온다 (원래 수준은 PR② 문단용으로 따로 한 번)', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse({ statuses: { SENIOR: ['DONE', {}] } }))
    api.fetchExplanations.mockResolvedValue(
      explanationsResponse('SENIOR', { files: [fileExplanation(12, 'SENIOR')] }),
    )
    const store = useAnalysisExplanationsStore()
    await store.open(7)

    store.setCurrent('JUNIOR')
    expect(api.fetchExplanations).toHaveBeenCalledWith(7, 'JUNIOR')
    expect(store.fileView(7, 12).state).toBe('original')

    store.setCurrent('SENIOR')
    await flushPromises()
    store.setCurrent('JUNIOR')
    store.setCurrent('SENIOR')
    await flushPromises()
    expect(api.fetchExplanations.mock.calls.filter((c) => c[1] === 'SENIOR')).toHaveLength(1)
    expect(api.fetchExplanations.mock.calls.filter((c) => c[1] === 'JUNIOR')).toHaveLength(1)
    expect(store.fileView(7, 12)).toMatchObject({ state: 'level' })
    expect(store.fileView(7, 12).item.summary.text).toBe('SENIOR 파일 12 요약')
    // 다른 분석 id로 물으면 원래 글
    expect(store.fileView(8, 12).state).toBe('original')
  })

  it('PR② 요청한 파일 설명·흐름이 끝나면 refreshOriginal이 원래 수준 설명을 다시 읽는다 (Codex)', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse())
    api.fetchExplanations.mockResolvedValue(explanationsResponse('JUNIOR'))
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    store.setCurrent('JUNIOR')
    await flushPromises()
    const before = api.fetchExplanations.mock.calls.length

    api.fetchExplanations.mockResolvedValue(
      explanationsResponse('JUNIOR', { files: [fileExplanation(31, 'JUNIOR')] }),
    )
    await store.refreshOriginal(7)
    await flushPromises()

    expect(api.fetchExplanations.mock.calls.length).toBe(before + 1)
    expect(api.fetchExplanations.mock.calls.at(-1)).toEqual([7, 'JUNIOR'])
    expect(
      store.paragraph(7, { targetType: 'FILE', targetId: 31, field: 'summary' }),
    ).not.toBeNull()
    // 다른 분석이면 읽지 않는다
    await store.refreshOriginal(8)
    expect(api.fetchExplanations.mock.calls.length).toBe(before + 1)
  })

  it('#465 refreshOriginal은 수준 목록도 다시 읽어 새로 생긴 단위 수를 반영한다 (PR #469 Codex)', async () => {
    api.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 2, totalUnits: 2 }] } }),
    )
    api.fetchExplanations.mockResolvedValue(explanationsResponse('JUNIOR'))
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    await flushPromises()

    api.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 2, totalUnits: 3 }] } }),
    )
    // 원래 수준 설명을 아직 읽지 않았어도 수준 목록은 다시 읽는다
    await store.refreshOriginal(7)
    await flushPromises()

    expect(store.entry('SENIOR').totalUnits).toBe(3)
    const calls = api.fetchLevels.mock.calls.length
    await store.refreshOriginal(8)
    expect(api.fetchLevels.mock.calls.length).toBe(calls)
  })

  it('AC14 끝난 수준에 빠진 파일은 missing, 만드는 중이면 pending', async () => {
    api.fetchLevels.mockResolvedValue(
      levelsResponse({
        statuses: {
          SENIOR: ['DONE', { doneUnits: 2, failedUnits: 1 }],
          BEGINNER: ['RUNNING', { doneUnits: 1, totalUnits: 4 }],
        },
      }),
    )
    api.fetchExplanations.mockImplementation((id, level) =>
      Promise.resolve(explanationsResponse(level, { files: [fileExplanation(12, level)] })),
    )
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    store.setCurrent('SENIOR')
    await flushPromises()
    expect(store.fileView(7, 99).state).toBe('missing')

    store.setCurrent('BEGINNER')
    expect(store.fileView(7, 12).state).toBe('pending') // 아직 불러오는 중
    await flushPromises()
    expect(store.fileView(7, 12).state).toBe('level')
    expect(store.fileView(7, 99).state).toBe('pending')
    store.leave()
  })

  it('AC13 요청하면 지금 파일을 focusFileId로 보내고, 진행 중이면 3초마다 상태와 보는 수준 설명을 다시 읽고 끝나면 justMade', async () => {
    api.fetchLevels.mockResolvedValueOnce(levelsResponse())
    api.requestLevel.mockResolvedValue(
      levelEntry('SENIOR', 'PENDING', { totalUnits: 4, requestedAt: '2026-12-05T10:00:00+09:00' }),
    )
    api.fetchExplanations.mockResolvedValue(explanationsResponse('SENIOR', { status: 'PENDING' }))
    const store = useAnalysisExplanationsStore()
    await store.open(7)

    const ok = await store.request('SENIOR', { focusFileId: 12 })
    expect(ok).toBe(true)
    expect(api.requestLevel).toHaveBeenCalledWith(7, 'SENIOR', { focusFileId: 12 })
    expect(store.entry('SENIOR').status).toBe('PENDING')
    store.setCurrent('SENIOR')
    await flushPromises()

    api.fetchLevels.mockResolvedValueOnce(
      levelsResponse({ statuses: { SENIOR: ['RUNNING', { doneUnits: 2, totalUnits: 4 }] } }),
    )
    api.fetchExplanations.mockResolvedValue(
      explanationsResponse('SENIOR', { status: 'RUNNING', files: [fileExplanation(12, 'SENIOR')] }),
    )
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)
    expect(store.entry('SENIOR').doneUnits).toBe(2)
    expect(store.fileView(7, 12).state).toBe('level')

    api.fetchLevels.mockResolvedValueOnce(
      levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 4, totalUnits: 4 }] } }),
    )
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)
    expect(store.justMade).toBe('SENIOR')
    const calls = api.fetchLevels.mock.calls.length

    // 진행 중인 수준이 없으면 더 부르지 않는다
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS * 3)
    expect(api.fetchLevels).toHaveBeenCalledTimes(calls)
  })

  it('AC13 지금 파일이 설명 없는 파일이라 400이면 focus 없이 한 번 더 요청한다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse())
    api.requestLevel
      .mockRejectedValueOnce(apiError(400, { code: 'COMMON_400', message: '잘못된 요청' }))
      .mockResolvedValueOnce(levelEntry('SENIOR', 'PENDING'))
    api.fetchExplanations.mockResolvedValue(explanationsResponse('SENIOR', { status: 'PENDING' }))
    const store = useAnalysisExplanationsStore()
    await store.open(7)

    expect(await store.request('SENIOR', { focusFileId: 99 })).toBe(true)
    expect(api.requestLevel).toHaveBeenLastCalledWith(7, 'SENIOR')
    expect(store.actionError).toBe('')
    store.leave()
  })

  it('AC13 400 뒤 다시 요청하기 전에 다른 분석으로 옮겼으면 다시 요청하지 않는다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse())
    let rejectLate
    api.requestLevel.mockReturnValueOnce(new Promise((_, reject) => (rejectLate = reject)))
    const store = useAnalysisExplanationsStore()
    await store.open(7)

    const pending = store.request('SENIOR', { focusFileId: 99 })
    await store.open(8)
    rejectLate(apiError(400, { code: 'COMMON_400', message: '잘못된 요청' }))

    expect(await pending).toBe(false)
    expect(api.requestLevel).toHaveBeenCalledTimes(1)
    expect(api.requestLevel).toHaveBeenCalledWith(7, 'SENIOR', { focusFileId: 99 })
    expect(store.actionError).toBe('')
  })

  it('AC13 만드는 중에 읽은 수준 설명은 그 작업이 끝나면 다시 읽는다 (다른 수준을 보다 돌아와도)', async () => {
    api.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['RUNNING', { doneUnits: 1, totalUnits: 4 }] } }),
    )
    api.fetchExplanations.mockResolvedValueOnce(
      explanationsResponse('SENIOR', { status: 'RUNNING', files: [] }),
    )
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    store.setCurrent('SENIOR')
    await flushPromises()
    store.setCurrent('JUNIOR')

    api.fetchLevels.mockResolvedValue(levelsResponse({ statuses: { SENIOR: ['DONE', {}] } }))
    api.fetchExplanations.mockResolvedValue(
      explanationsResponse('SENIOR', { files: [fileExplanation(12, 'SENIOR')] }),
    )
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)
    store.setCurrent('SENIOR')
    await flushPromises()

    expect(api.fetchExplanations.mock.calls.filter((c) => c[1] === 'SENIOR')).toHaveLength(2)
    expect(store.fileView(7, 12)).toMatchObject({ state: 'level' })
  })

  it('AC14 요청이 거절되면 메시지를 남기고 상태를 다시 읽는다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse())
    api.requestLevel.mockRejectedValue(
      apiError(429, { code: 'ANALYSIS_429', message: '오늘 분석 횟수를 모두 썼어요' }),
    )
    const store = useAnalysisExplanationsStore()
    await store.open(7)

    expect(await store.request('SENIOR')).toBe(false)
    expect(store.actionError).toBe('오늘 분석 횟수를 모두 썼어요')
    expect(api.fetchLevels).toHaveBeenCalledTimes(2)
  })

  it('AC13 화면을 떠나면 폴링을 멈추고 늦은 응답을 버린다', async () => {
    api.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['RUNNING', { totalUnits: 4 }] } }),
    )
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    let resolveLate
    api.fetchLevels.mockReturnValueOnce(new Promise((resolve) => (resolveLate = resolve)))
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS)
    store.leave()
    resolveLate(levelsResponse({ statuses: { SENIOR: ['DONE', {}] } }))
    await flushPromises()
    expect(store.levels.levels.find((l) => l.level === 'SENIOR').status).toBe('RUNNING')
    const calls = api.fetchLevels.mock.calls.length
    await vi.advanceTimersByTimeAsync(POLL_INTERVAL_MS * 3)
    expect(api.fetchLevels).toHaveBeenCalledTimes(calls)
  })

  it('AC8 화면을 떠난 뒤 취소가 실패하면 오류를 남기지 않고 상태도 다시 읽지 않는다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse())
    let rejectLate
    api.cancelLevel.mockReturnValueOnce(new Promise((_, reject) => (rejectLate = reject)))
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    const pending = store.cancel('SENIOR')
    store.leave()
    rejectLate(new Error('늦은 실패'))
    await pending
    expect(store.actionError).toBe('')
    expect(api.fetchLevels).toHaveBeenCalledTimes(1)
  })

  it('AC8 취소하면 DELETE 뒤 상태를 다시 읽는다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse())
    api.cancelLevel.mockResolvedValue(undefined)
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    await store.cancel('SENIOR')
    expect(api.cancelLevel).toHaveBeenCalledWith(7, 'SENIOR')
    expect(api.fetchLevels).toHaveBeenCalledTimes(2)
  })
  it('#379 보는 수준 설명을 불러오지 못하면 error 상태이고 다시 시도로 읽는다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse({ statuses: { SENIOR: ['DONE', {}] } }))
    api.fetchExplanations.mockImplementation(async (_, level) => {
      if (level === 'SENIOR') throw apiError(500, { code: 'COMMON_500', message: '잠시 뒤 다시' })
      return explanationsResponse(level, { status: 'ORIGINAL' })
    })
    const store = useAnalysisExplanationsStore()
    await store.open(7)
    store.setCurrent('SENIOR')
    await flushPromises()

    expect(store.fileView(7, 12).state).toBe('error')
    expect(store.explainErrors.SENIOR).toBe('잠시 뒤 다시')

    api.fetchExplanations.mockResolvedValue(
      explanationsResponse('SENIOR', { files: [fileExplanation(12, 'SENIOR')] }),
    )
    await store.retryExplanations('SENIOR')

    expect(store.fileView(7, 12).state).toBe('level')
    expect(store.explainErrors.SENIOR).toBeUndefined()
  })

  it('PR② 고치기·신고 결과로 지금 보이는 수준의 그 문단만 바꾼다', async () => {
    api.fetchLevels.mockResolvedValue(levelsResponse({ statuses: { SENIOR: ['DONE', {}] } }))
    api.fetchExplanations.mockImplementation(async (_, level) =>
      explanationsResponse(level, {
        files: [
          fileExplanation(12, level, {
            summary: {
              text: `${level} 원문`,
              edited: false,
              aiText: null,
              memo: null,
              myReport: null,
            },
          }),
        ],
      }),
    )
    api.saveExplanationNote.mockResolvedValue({
      text: '고침',
      edited: true,
      aiText: 'SENIOR 원문',
      memo: null,
      myReport: null,
    })
    api.reportExplanation.mockResolvedValue({ reason: 'CODE_MISMATCH' })
    const store = useAnalysisExplanationsStore()
    await store.open(7, { mine: true, loggedIn: true })
    store.setCurrent('JUNIOR')
    store.setCurrent('SENIOR')
    await flushPromises()
    const target = { targetType: 'FILE', targetId: 12, field: 'summary' }

    await store.saveNote(target, { text: '고침' })
    await store.report(target, 'CODE_MISMATCH')

    expect(api.saveExplanationNote).toHaveBeenCalledWith(7, {
      level: 'SENIOR',
      ...target,
      text: '고침',
      memo: null,
    })
    expect(store.paragraph(7, target)).toMatchObject({ text: '고침', myReport: 'CODE_MISMATCH' })
    store.setCurrent('JUNIOR')
    expect(store.paragraph(7, target)).toMatchObject({ text: 'JUNIOR 원문', myReport: null })
    expect(store.paragraph(8, target)).toBeNull()
  })
})
