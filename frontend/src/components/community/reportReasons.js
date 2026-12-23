// 커뮤니티 신고 사유 (WP-13b A2). 서버 허용값(CommunityReportRequest)과 같은 순서
export const REPORT_REASONS = [
  { value: 'SPAM', label: '광고·도배' },
  { value: 'ABUSE', label: '욕설·비방' },
  { value: 'PRIVACY', label: '개인정보 노출' },
  { value: 'OTHER', label: '기타' },
]

export function reportReasonLabel(value) {
  return REPORT_REASONS.find((r) => r.value === value)?.label ?? value
}
