// 채용 직무명·카드 상태 이름 (UX-7 AC81·AC86). 값은 BE CareerJobRole·CareerCardStatus와 같다

export const CAREER_ROLES = [
  { value: 'BACKEND', label: '백엔드', description: 'Spring·DB로 서버와 API를 만들어요.' },
  { value: 'FRONTEND', label: '프론트엔드', description: 'Vue·HTML·CSS로 화면을 만들어요.' },
  { value: 'FULLSTACK', label: '풀스택', description: '서버와 화면을 함께 만들어요.' },
  { value: 'DATA', label: '데이터', description: 'SQL로 데이터를 설계하고 다뤄요.' },
  { value: 'UNDECIDED', label: '아직 모름', description: '웹 기본부터 둘러보고 정해요.' },
]

export const POSTING_MAX = 5000
export const COMPANY_MAX = 100

export const CARD_STATUS = {
  PROVEN: { label: '내 코드에 있음', state: 'done' },
  STUDIED: { label: '공부함', state: 'partial' },
  TODO: { label: '아직', state: 'todo' },
}

export function careerRoleLabel(value) {
  return CAREER_ROLES.find((r) => r.value === value)?.label ?? null
}
