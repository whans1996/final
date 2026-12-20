// 첫 방문 시작 안내 3단계의 5문항 자가 진단 (UX-7 AC84·AC85). "예" 수로 학습 수준을 추천한다 (AI 없음).
// 0~1개 입문, 2~3개 주니어, 4~5개 숙련. 고른 수준은 PATCH /api/users/me level로 저장한다

export const DIAGNOSIS_QUESTIONS = [
  { key: 'built', text: '혼자서 Java나 JavaScript로 작은 프로그램을 만들어 본 적이 있어요.' },
  { key: 'syntax', text: '변수·조건문·반복문·함수를 설명 없이 읽을 수 있어요.' },
  { key: 'flow', text: '요청이 Controller → Service → DB로 흐르는 과정을 말로 설명할 수 있어요.' },
  { key: 'read', text: '남이 쓴 프로젝트 코드를 읽고 고쳐 본 적이 있어요.' },
  { key: 'why', text: '트랜잭션·인덱스·인증 같은 걸 왜 쓰는지 설명할 수 있어요.' },
]

/**
 * 답으로 수준을 추천한다.
 * @param {Record<string, boolean>} answers 문항 key → 예(true)/아니요(false)
 * @returns {'BEGINNER'|'JUNIOR'|'SENIOR'}
 */
export function recommendLevel(answers) {
  const yes = DIAGNOSIS_QUESTIONS.filter((q) => answers?.[q.key] === true).length
  if (yes <= 1) return 'BEGINNER'
  if (yes <= 3) return 'JUNIOR'
  return 'SENIOR'
}

/** 모든 문항에 답했는지 */
export function allAnswered(answers) {
  return DIAGNOSIS_QUESTIONS.every((q) => typeof answers?.[q.key] === 'boolean')
}

/** 회원마다 "건너뛰기"를 기억하는 localStorage 키 */
export function skipKey(userId) {
  return `vibenote.startGuide.skipped.${userId}`
}
