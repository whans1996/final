// UX-7 AC49~AC55 학습 길 진행을 분석마다 한 벌만 둔다.
// 맨 위 4단계 막대·읽는 순서 체크·파일 탭 "읽음"·지도 투어가 같은 값을 보고, 하나가 바꾸면 모두 다시 그린다.
// 비회원·실패는 null로 두고 화면은 막대를 그리지 않는다 (다른 탭은 그대로).
import { computed, reactive, toValue } from 'vue'
import { completeJourneyTour, fetchJourney, markJourneyFile } from '@/api/analyses'

const store = reactive({})
const pending = new Map()

/** 분석 하나의 진행을 불러온다. 같은 분석을 동시에 여러 곳이 불러도 요청은 한 번이다 */
export function loadJourney(id, { force = false } = {}) {
  if (id == null) return Promise.resolve(null)
  if (!force && pending.has(id)) return pending.get(id)
  // 응답이 없거나(모의 API) 동기 예외여도 null로 떨어지게 Promise로 감싼다
  const req = Promise.resolve()
    .then(() => fetchJourney(id))
    .then((data) => {
      store[id] = data ?? null
      return data ?? null
    })
    .catch(() => {
      if (!(id in store)) store[id] = null
      return null
    })
    .finally(() => pending.delete(id))
  pending.set(id, req)
  return req
}

/** 파일 읽음·취소. 실패하면 화면을 바꾸지 않고 false */
export async function setFileRead(id, fileId, read) {
  try {
    store[id] = await markJourneyFile(id, fileId, read)
    return true
  } catch {
    return false
  }
}

/** 지도 따라 읽기 완료 */
export async function finishTour(id) {
  try {
    store[id] = await completeJourneyTour(id)
    return true
  } catch {
    return false
  }
}

/** 테스트용: 저장해 둔 진행을 비운다 */
export function resetJourneys() {
  for (const key of Object.keys(store)) delete store[key]
  pending.clear()
}

/**
 * @param {import('vue').MaybeRefOrGetter<number|null>} analysisId
 */
export function useJourney(analysisId) {
  const journey = computed(() => {
    const id = toValue(analysisId)
    return id == null ? null : (store[id] ?? null)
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
