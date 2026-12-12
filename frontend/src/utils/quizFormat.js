// 퀴즈 화면의 시각·날짜 표시 (F-14 AC9·AC10). 서버는 Asia/Seoul(+09:00) 시각을 보내므로 문자열에서 바로 꺼낸다.

import { todayInSeoul } from '@/utils/seoulDate'

/** '2026-11-19T17:30:12+09:00' → '11/19 17:30' */
export function attemptTime(value) {
  if (!value) return ''
  return `${Number(value.slice(5, 7))}/${Number(value.slice(8, 10))} ${value.slice(11, 16)}`
}

/** '2026-11-20' → '11월 20일' */
export function planDateLabel(value) {
  if (!value) return ''
  return `${Number(value.slice(5, 7))}월 ${Number(value.slice(8, 10))}일`
}

/**
 * 제출 결과 문항의 복습 처리 한 줄 (L-1c AC12). review가 없으면 빈 문자열.
 * @param {{ action: string, planDate: string|null }|null|undefined} review
 */
export function reviewLabel(review) {
  if (!review) return ''
  const date = planDateLabel(review.planDate)
  switch (review.action) {
    case 'ADDED':
      return `${date} 복습에 넣었어요`
    case 'ALREADY_PLANNED':
      return `이미 ${date} 복습에 있어요`
    case 'CARD_PENDING':
      return '검수 중인 카드라 공개되면 복습에 나타나요'
    case 'NO_CARD':
      return '연결된 카드가 없어 복습에 넣지 않았어요'
    case 'COMPLETED':
      // WP-7 AC5: 퀴즈 완료도 평가라 다음 회차 날짜가 온다
      return review.nextPlanDate
        ? `복습을 마쳤어요 (학습함) · ${planDateLabel(review.nextPlanDate)}에 다시 볼게요`
        : '복습을 마쳤어요 (학습함)'
    case 'RESET':
      // 그 카드의 복습이 이미 밀려 있으면(오늘 이전) 날짜는 그대로라 지난 날짜 대신 오늘 복습으로 안내한다 (PR 리뷰)
      return review.planDate && review.planDate <= todayInSeoul()
        ? '확신했는데 틀려서 오늘 복습에 넣어 두었어요'
        : `확신했는데 틀려서 ${date}에 다시 볼게요`
    case 'RECHECK':
      // #464 AC7: 해설을 본 직후 맞힌 것이라 복습을 끝내지 않고 내일 다시 확인한다
      return `오늘 틀렸던 개념이라 ${date}에 한 번 더 확인할게요`
    default:
      return ''
  }
}
