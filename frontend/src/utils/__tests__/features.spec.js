// UX-17 기능별 지도: 주소를 기능으로 묶고 API마다 쉬운 이름을 붙인다
import { describe, expect, it } from 'vitest'
import { apiTitle, groupFeatures, mergeSteps, plainPath } from '../features'

const route = (method, path, steps = [{ order: 1 }]) => ({ method, path, steps })

describe('features (UX-17)', () => {
  it('메서드와 주소로 무엇을 하는 API인지 이름을 붙이고, 모르는 낱말은 주소 그대로 둔다', () => {
    expect(apiTitle('GET', '/api/analyses')).toBe('분석 목록 보기')
    expect(apiTitle('GET', '/api/analyses/{id:\\d+}')).toBe('분석 하나 보기')
    expect(apiTitle('POST', '/api/v1/posts/{id}/comments')).toBe('댓글 만들기')
    expect(apiTitle('POST', '/api/auth/login')).toBe('로그인하기')
    expect(apiTitle('POST', '/api/teams/join')).toBe('팀 참여하기')
    expect(apiTitle('DELETE', '/api/widgets/{id}')).toBe('widgets 지우기')
  })

  it('정규식이 든 주소를 읽기 쉬운 모양으로 바꾼다 (중괄호가 든 정규식도)', () => {
    expect(plainPath('/api/a/{id:\\d+}/b/{code:[a-z]{2,4}}')).toBe('/api/a/{id}/b/{code}')
  })

  it('API가 많은 기능부터, 관리자는 맨 뒤에 두고 단계가 없는 길은 뺀다', () => {
    const list = groupFeatures([
      route('GET', '/api/admin/users'),
      route('GET', '/api/admin/posts'),
      route('GET', '/api/admin/news'),
      route('DELETE', '/api/posts/{id}'),
      route('GET', '/api/posts'),
      route('POST', '/api/posts'),
      route('GET', '/api/teams'),
      route('GET', '/api/news', []),
    ])
    expect(list.map((f) => f.key)).toEqual(['posts', 'teams', 'admin'])
    expect(list[0].routes.map((r) => r.method)).toEqual(['POST', 'GET', 'DELETE'])
  })

  it('매퍼 인터페이스와 같은 이름 XML은 한 역으로 합친다', () => {
    const steps = [
      { layer: 'service', path: 'a/PostService.java' },
      { layer: 'mapper', path: 'a/PostMapper.java' },
      { layer: 'mapper', path: 'r/PostMapper.xml' },
    ]
    expect(mergeSteps(steps)).toHaveLength(2)
  })
})
