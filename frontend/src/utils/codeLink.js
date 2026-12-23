// 분석 방 주소와 내 코드 줄 주소 (FR-1 0.1절). 앱 안에서 분석으로 가는 링크는 이 파일 함수만 쓴다 (FR-1a AC14).
// 방 네 개: 한눈에 /analyses/:id · 지도 /map(?tab=structure|files|flows) · 배우기 /learn(/:unitId, ?tab=concepts|quiz) · 말하기 /talk.
// 개념 등장 위치(ConceptAppearances)·퀴즈 근거(EvidenceLink)·오늘 복습 "내 코드에서 보기"는 지도 방 파일 보기
// `/analyses/<id>/map?tab=files&file=<fileId>&lines=a-b`로 간다 (줄 값은 flowEvidence linesQuery, NU-3 AC4·AC5·AC6).
// 옛 주소(`/analyses/:id?tab=files…`)는 legacyRoomTarget이 새 주소로 바꾼다 (router 별칭, FR-1a AC3).
import { linesQuery } from '@/utils/flowEvidence'

/** 방 키 → route 이름 */
export const ROOM_ROUTES = {
  OVERVIEW: 'analysis-overview',
  MAP: 'analysis-map',
  LEARN: 'analysis-learn',
  TALK: 'analysis-talk',
}

const ROOM_PATHS = { OVERVIEW: '', MAP: '/map', LEARN: '/learn', TALK: '/talk' }

/** route 이름 → 방 키 (흐름 단원 하나는 배우기 방) */
export function roomOfRouteName(name) {
  if (name === 'analysis-learn-unit') return 'LEARN'
  return Object.keys(ROOM_ROUTES).find((key) => ROOM_ROUTES[key] === name) ?? null
}

/** 방·단원을 옮겨도 이어 주는 쿼리: 샘플·설명 수준과 열린 서랍·이어 가던 대화 (UC-5 AC6, FR-1a) */
export const ROOM_KEEP_QUERY = ['sample', 'level', 'drawer', 'conversation', 'card']

/** 지금 쿼리에서 방을 옮겨도 이어 줄 것만 */
export function keepRoomQuery(query) {
  return Object.fromEntries(
    ROOM_KEEP_QUERY.filter((k) => query?.[k] != null).map((k) => [k, query[k]]),
  )
}

/**
 * 방 주소. LEARN에 query.unitId를 주면 흐름 단원 하나(/learn/:unitId)로 간다.
 * 빈 값(undefined·null·'')은 쿼리에서 뺀다.
 * @param {number|string} analysisId
 * @param {'OVERVIEW'|'MAP'|'LEARN'|'TALK'} [room]
 * @param {Record<string, any>} [query]
 * @returns {{ path: string, query?: Record<string, string> }}
 */
export function roomLink(analysisId, room = 'OVERVIEW', query = {}) {
  const { unitId, ...rest } = query ?? {}
  let path = `/analyses/${analysisId}${ROOM_PATHS[room] ?? ''}`
  if (room === 'LEARN' && unitId != null && unitId !== '') path += `/${unitId}`
  const clean = {}
  for (const [key, value] of Object.entries(rest)) {
    if (value === undefined || value === null || value === '') continue
    clean[key] = String(value)
  }
  return Object.keys(clean).length ? { path, query: clean } : { path }
}

/**
 * 지도 방 파일 보기의 그 줄 주소 (문자열). 줄이 없으면 파일까지만, 분석·파일이 없으면 null.
 * `lines`('12-30')를 직접 주거나 startLine·endLine을 준다.
 * @param {number|null} analysisId
 * @param {{ fileId?: number|null, startLine?: number|null, endLine?: number|null, lines?: string|null } | null} location
 */
export function codeLink(analysisId, location) {
  if (analysisId == null || location?.fileId == null) return null
  const base = `/analyses/${analysisId}/map?tab=files&file=${location.fileId}`
  const lines = location.lines ?? linesQuery(location.startLine, location.endLine)
  return lines ? `${base}&lines=${lines}` : base
}

/** codeLink의 예전 이름 (NU-3). 새 코드는 codeLink를 쓴다 */
export const fileLinesTarget = codeLink

/** `JwtProvider.java:24–40` (한 줄이면 `:24`, 줄이 없으면 파일 이름만). 전체 경로는 쓰는 쪽이 title로 둔다 */
export function fileLinesLabel(path, startLine, endLine) {
  const name = (path ?? '').split('/').filter(Boolean).pop() ?? ''
  if (startLine == null) return name
  const lines =
    endLine == null || endLine === startLine ? `${startLine}` : `${startLine}–${endLine}`
  return name ? `${name}:${lines}` : `${lines}줄`
}

// ── 옛 주소 별칭 (FR-1 0.1절 표) ──
const MAP_TABS = {
  features: 'features',
  structure: 'structure',
  map: 'structure',
  changes: 'structure',
  files: 'files',
  file: 'files',
  flows: 'flows',
  flow: 'flows',
}
const LEARN_TABS = { concepts: 'concepts', concept: 'concepts', quiz: 'quiz', quizzes: 'quiz' }
const ASK_TABS = ['qa', 'ask', 'question']

function sameQuery(a, b) {
  const ka = Object.keys(a)
  const kb = Object.keys(b)
  return ka.length === kb.length && ka.every((k) => String(a[k]) === String(b[k]))
}

/**
 * 옛 주소(또는 방 안에서 다른 방의 탭을 가리키는 쿼리)를 새 방 주소로 바꾼다. 바꿀 것이 없으면 null.
 * 나머지 쿼리(file·lines·tour·flow(지도 겹치기)·conversation·sample·level 등)는 그대로 둔다.
 * @param {number|string} analysisId
 * @param {Record<string, any>} query 지금 주소의 쿼리
 * @param {'OVERVIEW'|'MAP'|'LEARN'|'TALK'} [room] 지금 방 (옛 주소는 모두 한눈에 방 주소다)
 * @param {number|null} [unitId] 지금 흐름 단원 (배우기 방)
 * @returns {{ path: string, query?: Record<string, string> } | null}
 */
export function legacyRoomTarget(analysisId, query, room = 'OVERVIEW', unitId = null) {
  const q = { ...query }
  let target = room
  let targetUnit = unitId
  // ?ask=1(UX-7 AC58)·?tab=qa|ask|question(WP-11) → 지금 방 + 서랍 묻기 (FR-1 0.2절)
  if (q.ask != null) {
    delete q.ask
    q.drawer = 'ask'
  }
  let tab = q.tab
  if (ASK_TABS.includes(tab)) {
    q.drawer = 'ask'
    delete q.tab
    // 파일을 보던 묻기 주소는 지도 방 파일 보기 + 서랍
    tab = q.file != null ? 'files' : undefined
    if (tab) q.tab = tab
  }
  if (tab === 'overview') {
    delete q.tab
    target = 'OVERVIEW'
    targetUnit = null
  } else if (tab in MAP_TABS) {
    q.tab = MAP_TABS[tab]
    if (tab === 'changes') q.changed = '1'
    target = 'MAP'
    targetUnit = null
  } else if (tab in LEARN_TABS) {
    q.tab = LEARN_TABS[tab]
    target = 'LEARN'
    targetUnit = null
  } else if (tab === 'interview') {
    delete q.tab
    target = 'TALK'
    targetUnit = null
  } else if (tab != null && room === 'OVERVIEW') {
    // 모르는 탭 이름은 버린다 (UX-7 AC26: 안내 없이 첫 화면)
    delete q.tab
  }
  if (room === 'OVERVIEW') {
    if (q.glance != null) delete q.glance
    if (q.view === 'classic') {
      delete q.view
      if (target === 'OVERVIEW') target = 'MAP'
    }
    // 탭 없는 ?flow=<unitId>(UX-8 흐름 단원) → 배우기 방 단원 하나
    // 숫자가 아닌 값은 단원 주소(/learn/abc → 404)로 보내지 않고 버린다
    if (target === 'OVERVIEW' && q.flow != null) {
      if (/^[1-9]\d*$/.test(String(q.flow))) {
        targetUnit = q.flow
        target = 'LEARN'
      }
      delete q.flow
    }
  }
  if (
    target === room &&
    String(targetUnit ?? '') === String(unitId ?? '') &&
    sameQuery(q, query ?? {})
  )
    return null
  return roomLink(analysisId, target, targetUnit != null ? { ...q, unitId: targetUnit } : q)
}
