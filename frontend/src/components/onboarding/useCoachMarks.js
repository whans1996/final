// FR-1b AC21~AC23 말풍선 도움말 상태. 본 기록은 BE(`/users/me/onboarding` coachSeen)에 두어 PC를 바꿔도 같다.
// 한 앱에 하나만 있으면 되므로 모듈 상태로 둔다 (CoachHost·대시보드·메뉴가 함께 쓴다).
import { computed, ref } from 'vue'
import { fetchOnboarding, saveOnboarding } from '@/api/onboarding'
import { CORE_KEYS, OFF_KEY } from './coachMarks'

const state = ref(null) // { welcomeDoneAt, hasProject, coachSeen } | null(아직 안 받음)
let loading = null

function seenSet() {
  return new Set(state.value?.coachSeen ?? [])
}

/** 테스트용: 모듈 상태를 비운다 */
export function resetCoachState() {
  state.value = null
  loading = null
}

export function useCoachMarks() {
  /** 한 번만 받는다. 실패하면 말풍선을 띄우지 않는다 (null로 둔다) */
  function load({ force = false } = {}) {
    if (loading && !force) return loading
    loading = fetchOnboarding()
      .then((data) => {
        state.value = data
        return data
      })
      .catch(() => {
        loading = null
        return null
      })
    return loading
  }

  async function save(patch) {
    const data = await saveOnboarding(patch)
    state.value = data
    loading = Promise.resolve(data)
    return data
  }

  /** 본 것으로 남긴다. 저장이 실패해도 이번 화면에서는 다시 띄우지 않는다 */
  async function markSeen(keys) {
    const list = Array.isArray(keys) ? keys : [keys]
    const next = [...new Set([...(state.value?.coachSeen ?? []), ...list])]
    state.value = { ...(state.value ?? { welcomeDoneAt: null, hasProject: null }), coachSeen: next }
    try {
      await save({ coachSeen: next })
    } catch {
      // 다음에 다시 보일 수 있지만 지금 흐름은 막지 않는다
    }
  }

  /** "그만 보기": 핵심 4개를 본 것으로 하고 더는 띄우지 않는다 */
  function stop() {
    return markSeen([...CORE_KEYS, OFF_KEY])
  }

  /** "도움말 다시 보기" (AC23): 본 기록을 지우고 핵심 4개부터 다시 */
  function restart() {
    return save({ coachSeen: [] })
  }

  const ready = computed(() => state.value != null)
  /** 3질문을 마친(건너뛴) 회원만 말풍선을 본다 (AC21) */
  const active = computed(() => state.value?.welcomeDoneAt != null && !seenSet().has(OFF_KEY))
  const coreDone = computed(() => CORE_KEYS.every((k) => seenSet().has(k)))
  const isSeen = (key) => seenSet().has(key)

  return { state, ready, active, coreDone, isSeen, load, save, markSeen, stop, restart }
}
