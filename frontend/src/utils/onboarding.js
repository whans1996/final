/** 처음 시작 두 단계(분석 요청·퀴즈)를 끝냈는지 (WP-7 AC26). onboarding이 없으면(응답 전·옛 응답) 끝난 것으로 보고 절을 숨긴다 */
export function onboardingDone(onboarding) {
  if (!onboarding) return true
  return onboarding.analyzed && onboarding.quizzed
}
