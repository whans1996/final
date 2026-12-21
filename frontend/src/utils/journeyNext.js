// UX-7 AC52·AC62·AC63 학습 길(journey)의 지금 단계와 "다음 할 일" 버튼을 정한다.
// 분석 화면 맨 위 막대·대시보드 이어서 하기·내 프로젝트 행이 같은 규칙을 쓴다.
// FR-1a AC14: 갈 곳은 분석 방 새 주소(roomLink)다. 흐름 단원 → 배우기 방 단원, 지도·파일 → 지도 방, 퀴즈 → 배우기 방 퀴즈,
// 면접 → 말하기 방.
import { roomLink } from '@/utils/codeLink'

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


/**
 * 다음 할 일 버튼의 글자와 갈 곳.
 * @param {number} analysisId 분석 ID
 * @param {{ kind: string, targetId?: number|null, name?: string|null, unitId?: number, title?: string, stage?: string } | null} next journey.next
 * @param {number|null} [projectId] (예전 인자, 쓰지 않는다: 면접은 그 분석의 말하기 방으로 간다)
 * @returns {{ label: string, to: string|object } | null}
 */
// eslint-disable-next-line no-unused-vars
export function journeyAction(analysisId, next, projectId = null) {
  if (!next || analysisId == null) return null
  switch (next.kind) {
    case 'FLOW_UNIT': {
      // UX-8 AC48: "로그인 흐름 · 확인 문제 풀기" → 배우기 방의 그 흐름
      const stage = FLOW_STAGE_LABELS[next.stage]
      return {
        label: next.title && stage ? `${next.title} 흐름 · ${stage}` : '다음 흐름 따라가기',
        to: roomLink(analysisId, 'LEARN', { unitId: next.unitId }),
      }
    }
    case 'TOUR':
      return {
        label: '코드 지도 따라 읽기',
        to: roomLink(analysisId, 'MAP', { tab: 'structure', tour: '1' }),
      }
    case 'FILE': {
      const name = baseName(next.name)
      return {
        label: name ? `${name} 읽기` : '다음 파일 읽기',
        to: roomLink(analysisId, 'MAP', { tab: 'files', file: next.targetId }),
      }
    }
    case 'CONCEPT':
      return {
        label: next.name ? `${next.name} 카드 읽기` : '개념 카드 읽기',
        to: `/concepts/${next.targetId}`,
      }
    case 'QUIZ':
      return { label: '확인 퀴즈 풀기', to: roomLink(analysisId, 'LEARN', { tab: 'quiz' }) }
    case 'INTERVIEW':
      return {
        label: '면접 질문에 답해 보기',
        to: roomLink(analysisId, 'TALK'),
      }
    case 'DONE':
      return { label: '오늘 복습하기', to: '/review' }
    default:
      return null
  }
}
