// UX-8 흐름 단원 4단계 (spec docs/specs/UX-8-interview-flow-units.md 2.6~2.7절).
// 읽기 → 확인 → 내 말로 → 면접. API의 nextStage(READ·CHECK·EXPLAIN·INTERVIEW·DONE)와 화면 단계 키를 잇는다.

/** 화면 단계 (순서대로) */
export const FLOW_STAGES = [
  { key: 'read', api: 'READ', label: '읽기' },
  { key: 'check', api: 'CHECK', label: '확인' },
  { key: 'explain', api: 'EXPLAIN', label: '내 말로' },
  { key: 'interview', api: 'INTERVIEW', label: '면접' },
]

/** 위쪽 진행 길에서 단계마다 차지하는 폭 (UX-18 AC14). 칸이 많은 읽기·확인이 길어야 한 칸 걷는 것이 보인다 */
export const STAGE_SPANS = { read: 4, check: 3, explain: 2, interview: 2 }

/**
 * 진행 길에서 캐릭터가 선 자리 (0~1).
 * @param {string} stage 지금 단계
 * @param {number} within 그 단계 안에서 온 만큼 (0~1)
 */
export function wayProgress(stage, within = 0, { readOnly = false } = {}) {
  if (readOnly) return within
  const spans = Object.values(STAGE_SPANS)
  const total = spans.reduce((a, b) => a + b, 0)
  const i = Math.max(0, STAGE_KEYS.indexOf(stage))
  const before = spans.slice(0, i).reduce((a, b) => a + b, 0)
  return (before + spans[i] * Math.max(0, Math.min(1, within))) / total
}

const STAGE_KEYS = FLOW_STAGES.map((s) => s.key)

/** 주소(?stage=)에서 받은 값이 화면 단계인지 */
export function isFlowStage(value) {
  return STAGE_KEYS.includes(value)
}

/** nextStage(API) → 화면 단계 키. DONE·모름이면 read (다 끝난 흐름은 처음부터 다시 볼 수 있게) */
export function stageOfNext(nextStage) {
  return FLOW_STAGES.find((s) => s.api === nextStage)?.key ?? 'read'
}

/** progress → 단계별 끝남 { read, check, explain, interview } */
export function stagesDone(progress) {
  const p = progress ?? {}
  return {
    read: p.read === true,
    check: p.checked === true,
    explain: p.explained === true,
    interview: (p.interviewAnswered ?? 0) > 0,
  }
}

/** 흐름 이름. AC34: 이름을 못 만들었으면(빈 값) `METHOD 경로`를 그대로 */
export function flowTitle(unit) {
  if (!unit) return ''
  const title = typeof unit.title === 'string' ? unit.title.trim() : ''
  return title || `${unit.method ?? ''} ${unit.path ?? ''}`.trim()
}

/** "이어서" 버튼 글자 */
export function continueLabel(unit) {
  if (!unit) return '이어서'
  if (unit.nextStage === 'DONE') return '다시 보기'
  const stage = FLOW_STAGES.find((s) => s.api === unit.nextStage)
  const started = Object.values(stagesDone(unit.progress)).some(Boolean)
  if (!started) return '시작하기'
  return stage ? `이어서 · ${stage.label}` : '이어서'
}
