// FR-1b AC21~AC23 말풍선 도움말 상태. 본 기록은 BE(`/users/me/onboarding` coachSeen)에 두어 PC를 바꿔도 같다.
// 한 앱에 하나만 있으면 되므로 모듈 상태로 둔다 (CoachHost·3질문·시작 안내·메뉴가 함께 쓴다).
// 로그아웃하고 다른 회원으로 들어와도 화면을 새로 고치지 않으므로, 받은 기록이 누구 것인지 기억해 회원이 바뀌면 다시 받는다.
import { computed, ref } from 'vue'
import { fetchOnboarding, saveOnboarding } from '@/api/onboarding'
import { useAuthStore } from '@/stores/auth'
import { CORE_KEYS, OFF_KEY } from './coachMarks'

const state = ref(null) // { welcomeDoneAt, hasProject, coachSeen } | null(아직 안 받음)
const epoch = ref(0) // "도움말 다시 보기"를 누를 때마다 오른다 (같은 화면에서도 CoachHost가 다시 찾게)
let loading = null
let owner = null // state·loading이 누구 것인지 (회원 ID)
// "도움말 다시 보기"(모두 지우기)를 할 때마다 오른다. 그 전에 보낸 저장의 응답은 지운 뒤에 와도 쓰지 않는다
let generation = 0

function seenSet() {
  return new Set(state.value?.coachSeen ?? [])
}

/** 테스트용: 모듈 상태를 비운다 */
export function resetCoachState() {
  state.value = null
  loading = null
  owner = null
  generation = 0
}

export function useCoachMarks() {
  const auth = useAuthStore()

  /** 지금 회원 것이 아니면 버린다. 지금 회원 ID를 돌려준다 (비회원이면 null) */
  function sync() {
    const id = auth.user?.id ?? null
    if (id !== owner) {
      state.value = null
      loading = null
      owner = id
      generation += 1
    }
    return id
  }

  /** 한 번만 받는다. 실패하면 말풍선을 띄우지 않는다 (null로 둔다). 비회원은 부르지 않는다 */
  function load() {
    const id = sync()
    if (id == null) return Promise.resolve(null)
    if (loading) return loading
    const gen = generation
    const mine = fetchOnboarding()
      .then((data) => {
        // 받는 사이 회원이 바뀌었으면 앞 회원의 응답은 버린다
        if (owner !== id) return null
        // 받는 사이 저장이 끝났거나(본 것·그만 보기) "도움말 다시 보기"가 있었으면 이 조회는 더 오래된 기록이다.
        // 지금 아는 것을 그대로 둔다 (Codex 리뷰)
        if (loading !== mine || gen !== generation) return state.value
        state.value = data
        return data
      })
      .catch(() => {
        if (loading === mine) loading = null
        return null
      })
    loading = mine
    return mine
  }

  async function save(patch) {
    const id = sync()
    const reset = Array.isArray(patch.coachSeen) && patch.coachSeen.length === 0
    if (reset) generation += 1
    const gen = generation
    const data = await saveOnboarding(patch)
    // 회원이 바뀌었거나, 이 저장 뒤에 모두 지우기가 있었으면 이 응답은 버린다
    if (owner !== id || gen !== generation) return data
    // 본 key는 늘기만 한다(모두 지우기만 빼고). 늦게 온 앞 저장의 응답이 그사이 남긴 key("그만 보기"의 off 등)를 지우지 않게
    // 지금 아는 것과 합친다 (Codex 리뷰)
    const merged = reset
      ? data
      : {
          ...data,
          welcomeDoneAt: data.welcomeDoneAt ?? state.value?.welcomeDoneAt ?? null,
          coachSeen: [...new Set([...(state.value?.coachSeen ?? []), ...(data.coachSeen ?? [])])],
        }
    state.value = merged
    loading = Promise.resolve(merged)
    return merged
  }

  /**
   * 본 것으로 남긴다. 새로 본 key만 보내면 BE가 이미 본 것에 더한다 (다른 탭·PC가 남긴 "그만 보기"를 덮어쓰지 않는다).
   * 저장이 실패해도 이번 화면에서는 다시 띄우지 않는다.
   */
  async function markSeen(keys) {
    sync()
    const seen = seenSet()
    const fresh = [...new Set(Array.isArray(keys) ? keys : [keys])].filter((k) => k && !seen.has(k))
    if (!fresh.length) return
    state.value = {
      ...(state.value ?? { welcomeDoneAt: null, hasProject: null }),
      coachSeen: [...seen, ...fresh],
    }
    try {
      await save({ coachSeen: fresh })
    } catch {
      // 다음에 다시 보일 수 있지만 지금 흐름은 막지 않는다
    }
  }

  /** "그만 보기": 핵심 4개를 본 것으로 하고 더는 띄우지 않는다 */
  function stop() {
    return markSeen([...CORE_KEYS, OFF_KEY])
  }

  /**
   * "도움말 다시 보기" (AC23): 본 기록을 지우고 핵심 4개부터 다시.
   * 3질문 기록이 없는 예전 회원도 볼 수 있게 마친 것으로 함께 남긴다 (처음 시각은 BE가 지킨다).
   */
  async function restart() {
    const data = await save({ welcomeDone: true, coachSeen: [] })
    epoch.value += 1
    return data
  }

  const ready = computed(() => state.value != null)
  /** 3질문을 마친(건너뛴) 회원만 말풍선을 본다 (AC21) */
  const active = computed(() => state.value?.welcomeDoneAt != null && !seenSet().has(OFF_KEY))
  const coreDone = computed(() => CORE_KEYS.every((k) => seenSet().has(k)))
  const isSeen = (key) => seenSet().has(key)

  return { state, epoch, ready, active, coreDone, isSeen, load, save, markSeen, stop, restart }
}
