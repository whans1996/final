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
 * 다시 불러온다. 로그아웃하면 비운다. 조회가 실패하면 남은 횟수를 모르는 것으로 두고 버튼은 막지 않는다
 * (서버가 최종 판정한다, AC11).
 */
export const useAiUsageStore = defineStore('aiUsage', () => {
  const usage = ref(null)
  const loading = ref(false)
  const error = ref('')
  const auth = useAuthStore()
  const latest = useLatestRequest()
  let inflight = null

  watch(
    () => auth.isLoggedIn,
    (loggedIn) => {
      if (loggedIn) return
      latest.invalidate()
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
        if (request.isCurrent()) usage.value = result
      })
      .catch((e) => {
        if (request.isCurrent()) error.value = errorMessage(e)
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

  /** 그 종류의 사용량 항목. 모르면(불러오기 전·실패·없는 종류) null. */
  function item(kind) {
    return usage.value?.items?.find((i) => i.kind === kind) ?? null
  }

  /** 오늘 그 종류를 다 썼는지. 모르면 false (막지 않는다). */
  function isExhausted(kind) {
    return item(kind)?.remaining === 0
  }

  return { usage, loading, error, load, refresh, item, isExhausted }
})
