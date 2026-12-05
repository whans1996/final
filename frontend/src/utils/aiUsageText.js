// AI 한도 문구 (WP-2 AC24, P3). 한도를 보이는 곳(분석 요청·다시 분석·파일 설명·수준 전환·면접 답 피드백)이 같은 문구를 쓴다.

/** 남은 횟수 뒤에 붙이는 차감 규칙 */
export const NO_CHARGE_NOTE = '실패하거나 서버 오류면 차감하지 않아요'

/** 서비스가 AI 요청을 잠시 멈췄을 때 (비상 스위치·서비스 전체 하루 상한, aiAvailable=false) */
export const PAUSED_NOTE = 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.'
