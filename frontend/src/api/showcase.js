import http from '@/api/http'

// 공개 분석 목록 (WP-13a U8 프로필 절·P14 쇼케이스, spec 3절). 로그인 없이 부를 수 있다.

const isEmpty = (value) => value === undefined || value === null || value === ''

/**
 * 공개·완료 분석 최신순. 빈 값은 쿼리에서 뺀다. 400 COMMON_400(keyword 50자 초과, page·size 범위 밖).
 * @param {{ userId?: number, keyword?: string, page?: number, size?: number }} query
 * @param {{ signal?: AbortSignal }} [options] 취소용 signal (V-4)
 * @returns {Promise<{ items: { id: number, title: string, projectName: string, level: 'BEGINNER'|'JUNIOR'|'SENIOR', summary: string|null, techStack: string[], conceptCount: number, createdAt: string, owner: { id: number, nickname: string } }[], page: number, size: number, total: number }>}
 */
export function fetchPublicAnalyses({ userId, keyword, page, size } = {}, { signal } = {}) {
  const params = Object.fromEntries(
    Object.entries({ userId, keyword, page, size }).filter(([, value]) => !isEmpty(value)),
  )
  return http.get('/public-analyses', { params, signal }).then((res) => res.data)
}
