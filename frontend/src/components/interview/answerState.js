import { isOriginalAnswer } from '@/components/interview/interviewFlow'

// 면접 질문의 답 상태 (NU-3 AC27 한 줄 목록·AC33 리허설 돌아보기). 상태는 색이 아니라 모양 + 글자로 보인다.
// AU-1 AC51: 화면은 shape 글자 대신 icon(StateIcon)을 그린다. icon이 없는 상태(–…!)만 글자를 쓴다.
// 질문의 등급은 원래 질문에 단 가장 최근 답(followUpOf 없음)의 피드백 등급이다. 꼬리 답의 등급은 꼬리 질문에 대한 것이라 뺀다.

export const ANSWER_STATES = {
  GOOD: { shape: '■', icon: 'done', label: '잘 답함' },
  PARTIAL: { shape: '◧', icon: 'partial', label: '일부' },
  WEAK: { shape: '□', icon: 'todo', label: '부족' },
  NONE: { shape: '–', label: '답 없음' },
  PENDING: { shape: '…', label: '피드백 만드는 중' },
  FAILED: { shape: '!', label: '피드백 실패' },
  SAVED: { shape: '–', label: '답만 저장' },
}

/** 답 목록(최신순) → 상태 키 */
export function answerStateKey(answers = []) {
  if (answers[0]?.status === 'PENDING') return 'PENDING'
  const original = answers.find(isOriginalAnswer)
  if (!original) return 'NONE'
  if (original.status === 'PENDING') return 'PENDING'
  if (original.status === 'FAILED') return 'FAILED'
  return ANSWER_STATES[original.feedback?.grade] ? original.feedback.grade : 'NONE'
}

export function answerState(key) {
  return ANSWER_STATES[key] ?? ANSWER_STATES.NONE
}
