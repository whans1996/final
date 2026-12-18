import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AnalysisDetailView from '@/views/AnalysisDetailView.vue'
import * as analysesApi from '@/api/analyses'
import * as aiUsageApi from '@/api/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import { useAuthStore } from '@/stores/auth'
import { apiError, mountAt } from './viewTestUtils'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

// WP-4 AC8·AC10·AC11·AC12 진행 화면 (docs/specs/WP-4-analysis-request.md)

vi.mock('@/api/analyses')
vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/interviews')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/jobs')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

function status(partial) {
  return {
    analysisId: 42,
    status: 'EXPLAINING',
    progress: 45,
    errorCode: null,
    errorMessage: null,
    updatedAt: '2026-12-06T10:00:00+09:00',
    overviewReady: false,
    selectedFileCount: 3,
    explainedFileCount: 0,
    queuePosition: null,
    recentFiles: [],
    ...partial,
  }
}

function detail(partial) {
  return {
    id: 42,
    title: 'todo-app',
    memo: null,
    mine: true,
    owner: { id: 1, nickname: '코딩초보' },
    projectName: 'todo-app',
    sourceType: 'URL',
    level: 'JUNIOR',
    status: 'EXPLAINING',
    progress: 45,
    isPublic: false,
    createdAt: '2026-12-06T10:00:00+09:00',
    fileCount: 3,
    explainedFileCount: 0,
    overview: null,
    ...partial,
  }
}

let visibility = 'visible'
function setVisibility(value) {
  visibility = value
  document.dispatchEvent(new Event('visibilitychange'))
}

async function mountDetail() {
  const mounted = await mountAt(AnalysisDetailView, '/analyses/42', {
    beforeNavigate: login,
    attachTo: document.body,
  })
  await flushPromises()
  return mounted
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

const dialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

describe('AnalysisDetailView 진행 화면 (WP-4)', () => {
  let notifications
  let wrapper

  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    visibility = 'visible'
    vi.spyOn(document, 'visibilityState', 'get').mockImplementation(() => visibility)
    notifications = []
    class FakeNotification {
      static permission = 'default'
      static requestPermission = vi.fn(async () => {
        FakeNotification.permission = 'granted'
        return 'granted'
      })
      constructor(title, options) {
        this.title = title
        this.body = options?.body
        notifications.push(this)
      }
      close() {}
    }
    vi.stubGlobal('Notification', FakeNotification)
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = null
    document.body.innerHTML = ''
    vi.useRealTimers()
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('AC8 QUEUED면 "대기 중 · 앞에 n개"를 보이고 진행 기록은 보이지 않는다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'QUEUED', progress: 0, queuePosition: 3 }),
    )
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-message="queued"]').text()).toMatch(/대기 중\s*· 앞에 2개/)
    expect(wrapper.text()).toContain('대기 중')
    expect(wrapper.find('[data-section="progress-log"]').exists()).toBe(false)
    expect(document.title).toBe('대기 중 · todo-app · 왜이코드')
  })

  it('AC8 처음 보는 recentFiles만 한 줄씩 아래에 더하고, 비었으면 "파일을 고르고 있어요"', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status({ status: 'SELECTING', recentFiles: [] }))
      .mockResolvedValueOnce(status({ recentFiles: ['src/A.java'] }))
      .mockResolvedValue(status({ recentFiles: ['src/A.java', 'src/B.java'] }))
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-message="log-empty"]').text()).toBe('파일을 고르고 있어요')
    await advance(2000)
    await advance(2000)
    const lines = wrapper.findAll('[data-log-line]').map((l) => l.text())
    expect(lines).toEqual(['src/A.java', 'src/B.java'])
    expect(wrapper.find('[data-section="progress-log"] [aria-live]').attributes('aria-live')).toBe(
      'polite',
    )
  })

  it('AC11 탭 제목에 진행률을 넣고, 진행 중이던 화면이 끝나면 ✓를 붙인다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status({ progress: 45 }))
      .mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue([])
    ;({ wrapper } = await mountDetail())

    expect(document.title).toBe('[45%] 분석 진행 · todo-app · 왜이코드')
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'DONE', progress: 100 }))
    await advance(2000)
    expect(document.title).toBe('✓ 분석 완료 · todo-app · 왜이코드')
  })

  it('AC11 FAILED면 ✕ 분석 실패를 탭 제목에 쓴다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(
      status({ status: 'FAILED', progress: 15, errorCode: 'ANALYSIS_413', errorMessage: '큼' }),
    )
    ;({ wrapper } = await mountDetail())
    expect(document.title).toBe('✕ 분석 실패 · todo-app · 왜이코드')
  })

  it('AC11·AC12 알림을 켜면 숨긴 탭에서도 10초마다 확인해 끝날 때 알림을 한 번 띄운다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status())
      .mockResolvedValueOnce(status({ progress: 60 }))
      .mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue([])
    ;({ wrapper } = await mountDetail())

    await wrapper.find('[data-action="enable-notify"]').trigger('click')
    await flushPromises()
    expect(Notification.requestPermission).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-message="notify-on"]').exists()).toBe(true)

    setVisibility('hidden')
    await advance(9999)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    await advance(1)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
    expect(notifications).toHaveLength(0)
    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(3)
    expect(notifications).toHaveLength(1)
    expect(notifications[0].title).toBe('분석이 끝났어요')
    expect(notifications[0].body).toBe('todo-app')
  })

  it('AC12 알림을 켜지 않았으면 숨긴 탭에서 멈추고, 다시 보이면 바로 확인한다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status())
    ;({ wrapper } = await mountDetail())

    setVisibility('hidden')
    await advance(2000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    await advance(60000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(1)
    setVisibility('visible')
    await flushPromises()
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
  })

  it('AC11 알림 권한이 denied면 버튼 대신 "브라우저 알림이 꺼져 있어요"를 보인다', async () => {
    Notification.permission = 'denied'
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status())
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-action="enable-notify"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="notify-off"]').text()).toContain(
      '브라우저 알림이 꺼져 있어요',
    )
    // AU-1 AC62: 켜는 방법은 도움말 FAQ로 간다
    expect(wrapper.get('[data-action="notify-help"]').attributes('href')).toBe('/help#faq-notify-b')
  })

  it('AC10 분석 취소는 확인(첫 포커스 "계속 분석") 뒤 API를 부르고 "분석을 취소했어요"를 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status())
    analysesApi.cancelAnalysis.mockResolvedValue(
      status({
        status: 'FAILED',
        errorCode: 'ANALYSIS_021',
        errorMessage: '분석을 취소했습니다.',
      }),
    )
    ;({ wrapper } = await mountDetail())

    // AU-1 AC62: 되돌릴 수 없는 버튼은 빨간 외곽선
    expect(wrapper.get('[data-action="cancel-analysis"]').classes()).toContain('border-danger')
    await wrapper.find('[data-action="cancel-analysis"]').trigger('click')
    await flushPromises()
    expect(dialog().textContent).toContain('취소하면 되돌릴 수 없어요')
    expect(document.activeElement?.textContent.trim()).toBe('계속 분석')
    expect(analysesApi.cancelAnalysis).not.toHaveBeenCalled()

    analysesApi.fetchAnalysis.mockResolvedValue(detail({ status: 'FAILED' }))
    dialogButton('분석 취소').click()
    await flushPromises()
    expect(analysesApi.cancelAnalysis).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-message="cancelled"]').text()).toBe('분석을 취소했어요')
    expect(wrapper.find('[data-action="rerun"]').exists()).toBe(true)
    const calls = analysesApi.fetchAnalysisStatus.mock.calls.length
    await advance(10000)
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(calls)
    expect(notifications).toHaveLength(0)
  })

  it('AC10 이미 끝나 409 ANALYSIS_020이면 최신 상태를 다시 불러온다', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(status())
      .mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysisFiles.mockResolvedValue([])
    analysesApi.cancelAnalysis.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_020', message: '진행 중인 분석만 취소할 수 있어요.' }),
    )
    ;({ wrapper } = await mountDetail())

    await wrapper.find('[data-action="cancel-analysis"]').trigger('click')
    await flushPromises()
    dialogButton('분석 취소').click()
    await flushPromises()
    expect(analysesApi.fetchAnalysisStatus).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-message="done"]').exists()).toBe(true)
  })

  it('AU-1 AC17 진행 중이면 파일 수·모든 파일 해설 여부로 예상 시간 범위를 보인다 (고정 "1분 안에" 대신)', async () => {
    analysesApi.fetchAnalysisStatus
      .mockResolvedValueOnce(
        status({ indexedFileCount: null, selectedFileCount: 3, fullAnalysis: false }),
      )
      .mockResolvedValue(
        status({ indexedFileCount: 1450, fullAnalysis: true, estimatedSecondsLeft: 40 }),
      )
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-message="eta"]').text()).toBe('약 2~4분 걸려요')
    await advance(2000)
    expect(wrapper.find('[data-message="eta"]').text()).toBe(
      '약 17~36분 걸려요 (모든 파일 해설 포함)',
    )
    expect(wrapper.text()).not.toContain('1분 안에 끝나요')
  })

  it('AU-1 AC17 끝난 분석에는 예상 시간이 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'FAILED', progress: 45 }))
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-message="eta"]').exists()).toBe(false)
  })

  it('AC20 같은 커밋·같은 수준의 이전 분석이 있으면 진행 화면에 안내와 그 분석 링크를 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ sameCommitAnalysisId: 41 }))
    ;({ wrapper } = await mountDetail())

    const note = wrapper.find('[data-message="same-commit"]')
    expect(note.text()).toContain(
      '이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 설명은 재사용했어요',
    )
    expect(note.find('a').attributes('href')).toBe('/analyses/41')
  })

  it('AC20 같은 커밋 분석이 없으면 안내가 없다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ sameCommitAnalysisId: null }))
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-message="same-commit"]').exists()).toBe(false)
  })

  it('AC20 결과 화면(DONE)에도 같은 안내를 보인다', async () => {
    analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ status: 'DONE', progress: 100 }))
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ status: 'DONE', progress: 100, overview: null, sameCommitAnalysisId: 41 }),
    )
    ;({ wrapper } = await mountDetail())

    expect(wrapper.find('[data-message="same-commit"] a').attributes('href')).toBe('/analyses/41')
  })
  describe('NU-1e AC-E6 진행 7단계 길', () => {
    afterEach(restoreBrowserMocks)

    it('NU1e AC-E6 7단계를 번호 역의 길로 잇고, 지나온 파란 선이 지금 단계까지 한 번 그려진다', async () => {
      analysesApi.fetchAnalysisStatus.mockResolvedValue(status({ overviewReady: true }))
      ;({ wrapper } = await mountDetail())

      const path = wrapper.get('[data-role="progress-path"]')
      const steps = path.findAll('[data-section="progress-steps"] li[data-step][data-state]')
      expect(steps.map((li) => li.attributes('data-state'))).toEqual([
        'done',
        'done',
        'done',
        'done',
        'current',
        'pending',
        'pending',
      ])
      const current = steps[4]
      expect(current.attributes('data-step')).toBe('files')
      expect(current.attributes('aria-current')).toBe('step')
      // 상태는 색이 아니라 글자로도 보인다
      expect(current.get('[data-role="step-state"]').text()).toBe('진행 중')
      expect(steps[0].get('[data-role="step-state"]').text()).toBe('완료')
      expect(steps[6].get('[data-role="step-state"]').text()).toBe('대기')
      const trail = path.get('[data-role="progress-trail"]')
      expect(trail.attributes('aria-hidden')).toBe('true')
      const style = trail.attributes('style')
      // 첫 역 가운데부터 4번째 뒤 역 가운데까지 = 4/7 (jsdom이 calc(100% * 4 / 7)을 줄여 쓴다)
      expect(style).toContain('calc(57.1429%)')
      expect(style).toContain('vn-rail-fill')
      expect(style).not.toContain('infinite')
    })

    it('NU1e AC-E6 동작 줄이기면 지나온 선이 그리기 없이 끝 상태로 보인다', async () => {
      mockMatchMedia(REDUCED)
      analysesApi.fetchAnalysisStatus.mockResolvedValue(status())
      ;({ wrapper } = await mountDetail())

      const style = wrapper.get('[data-role="progress-trail"]').attributes('style')
      expect(style).toContain('calc(42.8571%)') // 3/7
      expect(style).not.toContain('vn-rail-fill')
    })
  })
})
