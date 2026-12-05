import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { fetchAiUsage } from '@/api/aiUsage'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { useLatestRequest } from '@/composables/useLatestRequest'

/**
 * 오늘 AI 사용량 (F-28a AC11~AC13). 분석 요청·다시 분석·면접 답 입력·대시보드가 같은 값을 쓴다.
 * load()는 이미 불러왔거나 불러오는 중이면 다시 부르지 않고(질문 카드 여러 개가 함께 마운트), 받은 값의 resetsAt(다음 날 0시)이
 * 지났으면 다시 부른다. 요청이 202·429로 끝나거나 요청한 일이 FAILED가 되면(실패는 세지 않아 횟수가 돌아온다) refresh()로
 * 다시 불러온다. 로그아웃하면 비운다. 조회가 실패하면 이전 값도 버려 남은 횟수를 모르는 것으로 두고 버튼은 막지 않는다
 * (서버가 최종 판정한다, AC11, Codex P1). 화면을 연 채 resetsAt이 지나면 지난 값을 "다 썼음"으로 보지 않고, 그 시각(+1초)에
 * 스스로 다시 부른다 (Codex P2).
 */

// 서버의 날짜가 확실히 바뀐 뒤에 부르도록 resetsAt보다 조금 늦게 부른다
const RESET_GRACE_MS = 1000
// setTimeout 최대 지연 (약 24.8일)
const MAX_TIMER_MS = 2 ** 31 - 1
export const useAiUsageStore = defineStore('aiUsage', () => {
  const usage = ref(null)
  const loading = ref(false)
  const error = ref('')
  const auth = useAuthStore()
  const latest = useLatestRequest()
  let inflight = null
  let resetTimer = null

  function clearResetTimer() {
    if (resetTimer !== null) clearTimeout(resetTimer)
    resetTimer = null
  }

  function scheduleReset(value) {
    clearResetTimer()
    const resetsAt = Date.parse(value?.resetsAt)
    if (!Number.isFinite(resetsAt)) return
    const delay = Math.min(Math.max(resetsAt - Date.now(), 0) + RESET_GRACE_MS, MAX_TIMER_MS)
    resetTimer = setTimeout(() => {
      resetTimer = null
      refresh()
    }, delay)
  }

  watch(
    () => auth.isLoggedIn,
    (loggedIn) => {
      if (loggedIn) return
      latest.invalidate()
      clearResetTimer()
      inflight = null
      usage.value = null
      loading.value = false
      error.value = ''
    },
  )

  function refresh() {
    const request = latest.begin()
    loading.value = true
    error.value = ''
    const promise = fetchAiUsage({ signal: request.signal })
      .then((result) => {
        if (!request.isCurrent()) return
        usage.value = result
        scheduleReset(result)
      })
      .catch((e) => {
        if (!request.isCurrent()) return
        error.value = errorMessage(e)
        // 이전 값이 "다 썼음"이어도 지금은 모르는 것이므로 막지 않는다 (Codex P1)
        usage.value = null
        clearResetTimer()
      })
      .finally(() => {
        if (request.isCurrent()) {
          loading.value = false
          inflight = null
        }
      })
    inflight = promise
    return promise
  }

  function load() {
    if (inflight) return inflight
    if (usage.value && !expired(usage.value)) return Promise.resolve()
    return refresh()
  }

  function expired(value) {
    const resetsAt = Date.parse(value.resetsAt)
    return Number.isFinite(resetsAt) && Date.now() >= resetsAt
  }

  /** 그 종류의 사용량 항목. 모르면(불러오기 전·실패·없는 종류·resetsAt이 지난 값) null. */
  function item(kind) {
    if (!usage.value || expired(usage.value)) return null
    return usage.value.items?.find((i) => i.kind === kind) ?? null
  }

  /** 오늘 그 종류를 다 썼는지. 모르면 false (막지 않는다). */
  function isExhausted(kind) {
    return item(kind)?.remaining === 0
  }

  /** 서비스가 AI 요청을 잠시 멈췄는지 (WP-2 AC22·AC24: 비상 스위치·서비스 전체 하루 상한). 모르면 false. */
  function isPaused() {
    return Boolean(usage.value && !expired(usage.value) && usage.value.aiAvailable === false)
  }

  /** 요청 버튼을 꺼야 하는지: 그 종류를 다 썼거나 AI를 잠시 멈췄다 (WP-2 AC24). */
  function isBlocked(kind) {
    return isExhausted(kind) || isPaused()
  }

  return { usage, loading, error, load, refresh, item, isExhausted, isPaused, isBlocked }
})
