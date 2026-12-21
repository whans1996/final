// UX-7 AC52·AC62·AC63 학습 길(journey)의 지금 단계와 "다음 할 일" 버튼을 정한다.
// 분석 화면 맨 위 막대·대시보드 이어서 하기·내 프로젝트 행이 같은 규칙을 쓴다.

/** 학습 길 4단계 (순서대로) */
export const JOURNEY_STEPS = [
  { key: 'read', label: '읽기' },
  { key: 'organize', label: '정리하기' },
  { key: 'solve', label: '풀어 보기' },
  { key: 'speak', label: '말해 보기' },
]

const DONE_STEP = { key: 'done', label: '다 했어요' }

/** UX-8 AC48: 흐름 단원 단계(journey next.stage, 목록 nextStage)의 이름 */
export const FLOW_STAGE_LABELS = {
  READ: '따라 읽기',
  CHECK: '확인 문제 풀기',
  EXPLAIN: '내 말로 설명하기',
  INTERVIEW: '면접 질문 답하기',
}

/**
 * 지금 단계: 아직 끝나지 않은 첫 단계. 모두 끝났으면 'done'. 진행을 모르면 null.
 * @returns {{ key: 'read'|'organize'|'solve'|'speak'|'done', label: string } | null}
 */
export function journeyStep(journey) {
  if (!journey) return null
  const step = JOURNEY_STEPS.find((s) => !journey[s.key]?.done)
  return step ? { ...step } : { ...DONE_STEP }
}

/** 경로에서 파일 이름만 (a/b/Foo.java → Foo.java) */
function baseName(path) {
  if (!path) return ''
  const parts = String(path).split(/[\\/]/)
  return parts[parts.length - 1] || String(path)
}

function analysisTo(analysisId, query) {
  return { name: 'analysis-detail', params: { id: String(analysisId) }, query }
}

/**
 * 다음 할 일 버튼의 글자와 갈 곳.
 * @param {number} analysisId 분석 ID
 * @param {{ kind: string, targetId?: number|null, name?: string|null, unitId?: number, title?: string, stage?: string } | null} next journey.next
 * @param {number|null} [projectId] 면접 질문으로 갈 프로젝트 (없으면 분석 화면의 예전 면접 주소로 보내 화면이 옮겨 준다)
 * @returns {{ label: string, to: string|object } | null}
 */
export function journeyAction(analysisId, next, projectId = null) {
  if (!next || analysisId == null) return null
  switch (next.kind) {
    case 'FLOW_UNIT': {
      // UX-8 AC48: "로그인 흐름 · 확인 문제 풀기" → 분석 화면의 그 흐름 (?flow=)
      const stage = FLOW_STAGE_LABELS[next.stage]
      return {
        label: next.title && stage ? `${next.title} 흐름 · ${stage}` : '다음 흐름 따라가기',
        to: analysisTo(analysisId, { flow: String(next.unitId) }),
      }
    }
    case 'TOUR':
      return {
        label: '코드 지도 따라 읽기',
        to: analysisTo(analysisId, { tab: 'structure', tour: '1' }),
      }
    case 'FILE': {
      const name = baseName(next.name)
      return {
        label: name ? `${name} 읽기` : '다음 파일 읽기',
        to: analysisTo(analysisId, { tab: 'files', file: String(next.targetId) }),
      }
    }
    case 'CONCEPT':
      return {
        label: next.name ? `${next.name} 카드 읽기` : '개념 카드 읽기',
        to: `/concepts/${next.targetId}`,
      }
    case 'QUIZ':
      return { label: '확인 퀴즈 풀기', to: analysisTo(analysisId, { tab: 'quiz' }) }
    case 'INTERVIEW':
      return {
        label: '면접 질문에 답해 보기',
        // 같은 프로젝트에 분석이 여럿이어도 이 분석의 면접 질문으로 가게 analysisId를 넘긴다 (PR #561 Codex)
        to:
          projectId != null
            ? {
                name: 'project-interview',
                params: { id: String(projectId) },
                query: { analysisId: String(analysisId) },
              }
            : analysisTo(analysisId, { tab: 'interview' }),
      }
    case 'DONE':
      return { label: '오늘 복습하기', to: '/review' }
    default:
      return null
  }
}
