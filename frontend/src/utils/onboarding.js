/** 처음 시작 세 단계를 모두 끝냈는지 (WP-7 AC26). onboarding이 없으면(응답 전·옛 응답) 끝난 것으로 보고 절을 숨긴다 */
export function onboardingDone(onboarding) {
  if (!onboarding) return true
  return onboarding.analyzed && onboarding.quizzed
}
