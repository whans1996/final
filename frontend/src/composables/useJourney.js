// UX-7 AC49~AC55 학습 길 진행을 분석마다 한 벌만 둔다.
// 맨 위 4단계 막대·읽는 순서 체크·파일 탭 "읽음"·지도 투어가 같은 값을 보고, 하나가 바꾸면 모두 다시 그린다.
// 비회원·실패는 null로 두고 화면은 막대를 그리지 않는다 (다른 탭은 그대로).
// 진행은 회원마다 다르므로 저장은 "회원 id:분석 id"로 나누고, 로그인한 회원이 바뀌면(로그아웃 포함) 이전 회원 것을 모두 비운다.
// 비회원이면 묻지도 보이지도 않는다 (PR #561 Codex).
import { computed, reactive, toValue } from 'vue'
import { getActivePinia } from 'pinia'
import { completeJourneyTour, fetchJourney, markJourneyFile } from '@/api/analyses'
import { useAuthStore } from '@/stores/auth'

const store = reactive({})
const pending = new Map()
let lastOwner

/** 지금 로그인한 회원 id. 비회원이면 null. pinia가 없는 단독 테스트는 회원 0으로 본다 */
function currentOwner() {
  if (!getActivePinia()) return 0
  return useAuthStore().user?.id ?? null
}
/** 저장 키. 회원이 바뀌었으면 이전 회원의 진행·진행 중 요청을 버린다. 비회원이면 null */
function keyOf(id) {
  const owner = currentOwner()
  if (owner !== lastOwner) {
    for (const key of Object.keys(store)) delete store[key]
    pending.clear()
    lastOwner = owner
  }
  return owner == null || id == null ? null : `${owner}:${id}`
}

/** 분석 하나의 진행을 불러온다. 같은 분석을 동시에 여러 곳이 불러도 요청은 한 번이다 */
export function loadJourney(id, { force = false } = {}) {
  const key = keyOf(id)
  if (key == null) return Promise.resolve(null)
  if (!force && pending.has(key)) return pending.get(key)
  // 응답이 없거나(모의 API) 동기 예외여도 null로 떨어지게 Promise로 감싼다
  const req = Promise.resolve()
    .then(() => fetchJourney(id))
    .then((data) => {
      // 기다리는 동안 회원이 바뀌었으면 버린다
      if (pending.get(key) !== req) return null
      store[key] = data ?? null
      return data ?? null
    })
    .catch(() => {
      if (pending.get(key) === req && !(key in store)) store[key] = null
      return null
    })
    .finally(() => {
      if (pending.get(key) === req) pending.delete(key)
    })
  pending.set(key, req)
  return req
}

/** 파일 읽음·취소. 실패하면 화면을 바꾸지 않고 false */
export async function setFileRead(id, fileId, read) {
  const key = keyOf(id)
  if (key == null) return false
  try {
    const data = await markJourneyFile(id, fileId, read)
    if (keyOf(id) === key) store[key] = data
    return true
  } catch {
    return false
  }
}

/** 지도 따라 읽기 완료 */
export async function finishTour(id) {
  const key = keyOf(id)
  if (key == null) return false
  try {
    const data = await completeJourneyTour(id)
    if (keyOf(id) === key) store[key] = data
    return true
  } catch {
    return false
  }
}

/** 테스트용: 저장해 둔 진행을 비운다 */
export function resetJourneys() {
  for (const key of Object.keys(store)) delete store[key]
  pending.clear()
  lastOwner = undefined
}

/**
 * @param {import('vue').MaybeRefOrGetter<number|null>} analysisId
 */
export function useJourney(analysisId) {
  const journey = computed(() => {
    const key = keyOf(toValue(analysisId))
    return key == null ? null : (store[key] ?? null)
  })
  const readIds = computed(() => new Set(journey.value?.read?.readFileIds ?? []))
  return {
    journey,
    readIds,
    isRead: (fileId) => readIds.value.has(fileId),
    load: (opts) => loadJourney(toValue(analysisId), opts),
    setRead: (fileId, read) => setFileRead(toValue(analysisId), fileId, read),
    finishTour: () => finishTour(toValue(analysisId)),
  }
}
