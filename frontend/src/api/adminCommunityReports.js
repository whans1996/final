// 커뮤니티 신고 대기열 (WP-13b A2 AC24·AC25, ADMIN). 대상 삭제는 api/posts.js deletePost·deleteComment를 쓴다.
import http from '@/api/http'

export const COMMUNITY_REPORT_PAGE_SIZE = 20

/** 대상마다 한 행, 최근 신고 순. @returns {Promise<{ items: object[], page: number, size: number, total: number }>} */
export function fetchCommunityReports({ page = 1, size = COMMUNITY_REPORT_PAGE_SIZE } = {}) {
  return http.get('/admin/community-reports', { params: { page, size } }).then((res) => res.data)
}

/** 그 대상의 신고를 모두 지운다 (204, 없어도 204). 400 COMMON_400(targetType). */
export function dismissCommunityReport(targetType, targetId) {
  return http
    .delete('/admin/community-reports', { params: { targetType, targetId } })
    .then(() => undefined)
}
