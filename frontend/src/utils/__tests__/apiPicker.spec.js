import { describe, expect, it } from 'vitest'
import { apiGroupKey, filterApis, groupApis, recommendApis } from '@/utils/apiPicker'

const APIS = [
  { method: 'DELETE', path: '/api/studies/{id}' },
  { method: 'GET', path: '/api/studies/{id}' },
  { method: 'GET', path: '/api/studies' },
  { method: 'POST', path: '/api/auth/login' },
  { method: 'GET', path: '/api/v1/members/me' },
  { method: 'PUT', path: '/health' },
]

describe('apiPicker (UX-7 AC44)', () => {
  it('AC44 첫 경로 조각(api·버전 다음)으로 묶는다', () => {
    expect(apiGroupKey('/api/studies/{id}')).toBe('studies')
    expect(apiGroupKey('/api/v1/members/me')).toBe('members')
    expect(apiGroupKey('/')).toBe('기타')
    expect(groupApis(APIS).map((g) => [g.key, g.items.length])).toEqual([
      ['studies', 3],
      ['auth', 1],
      ['members', 1],
      ['health', 1],
    ])
  })

  it('AC44 검색은 메서드·경로를 대소문자 없이 찾는다', () => {
    expect(filterApis(APIS, 'post')).toEqual([APIS[3]])
    expect(filterApis(APIS, ' Studies ')).toHaveLength(3)
    expect(filterApis(APIS, '')).toBe(APIS)
  })

  it('AC44 추천 3개는 목록 조회 GET → POST 순이고 묶음이 겹치지 않는다', () => {
    expect(recommendApis(APIS).map((a) => `${a.method} ${a.path}`)).toEqual([
      'GET /api/studies',
      'GET /api/v1/members/me',
      'POST /api/auth/login',
    ])
  })
})
