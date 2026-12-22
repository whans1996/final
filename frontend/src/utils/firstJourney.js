// FR-1g AC84 "첫 여정 5칸": 분석 시작 → 지도 보기 → 첫 흐름 읽기 → 첫 설명 통과 → 오늘의 길 복습 하나.
// 지도 보기는 서버 기록이 없어(FR-1g는 DB 변경 없음) 이 브라우저에 회원별로 남긴다. 지도 방(FR-1a MapRoom)이 열릴 때 markMapSeen(userId)를 부른다.
// 흐름을 따라 읽었으면 지도도 거쳐 온 것으로 본다 (다른 PC에서 읽은 회원이 이 칸에 갇히지 않게).

const mapSeenKey = (userId) => `vibenote.firstJourney.mapSeen.${userId}`

function storage() {
  try {
    return globalThis.localStorage ?? null
  } catch {
    return null
  }
}

/** 지도 방을 한 번 열었다고 남긴다. 비회원(userId 없음)은 남기지 않는다 */
export function markMapSeen(userId) {
  if (userId == null) return
  try {
    storage()?.setItem(mapSeenKey(userId), '1')
  } catch {
    // 저장소를 못 쓰면(가득 참·사생활 보호 모드) 칸만 채워지지 않는다. 흐름을 읽으면 채워진다
  }
}

export function mapSeen(userId) {
  if (userId == null) return false
  return storage()?.getItem(mapSeenKey(userId)) === '1'
}

/**
 * 다섯 칸의 끝냄 여부. onboarding은 learning-summary 응답의 onboarding이다.
 * @returns {{ analyze: boolean, map: boolean, flowRead: boolean, flowExplained: boolean, review: boolean }}
 */
export function firstJourneySteps(onboarding, userId = null) {
  const o = onboarding ?? {}
  return {
    analyze: !!o.analyzed,
    map: !!o.flowRead || mapSeen(userId),
    flowRead: !!o.flowRead,
    flowExplained: !!o.flowExplained,
    review: !!o.reviewDone,
  }
}

/** 다섯 칸을 다 채웠는지. onboarding이 없으면(응답 전·옛 응답) 끝난 것으로 보고 칸을 숨긴다 */
export function firstJourneyDone(onboarding, userId = null) {
  if (!onboarding) return true
  return Object.values(firstJourneySteps(onboarding, userId)).every(Boolean)
}
