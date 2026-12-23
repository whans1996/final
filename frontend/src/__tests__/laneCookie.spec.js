// 동시 세션 레인(#372, PR #375 Codex): 쿠키는 포트를 가리지 않아 메인(5173)과 레인(5174)이 같은 refresh_token을 덮어쓴다.
// 레인 dev 서버 프록시가 쿠키 이름을 레인 것으로 바꿔 브라우저에 두고, BE로 보낼 때 되돌린다.
import { describe, expect, it } from 'vitest'
import { laneCookieHeader, laneCookieName, renameSetCookies } from '../../scripts/laneCookie.mjs'

describe('레인 refresh 쿠키 격리', () => {
  it('레인 쿠키 이름은 refresh_token_<레인> (영문·숫자 밖은 밑줄)', () => {
    expect(laneCookieName('wp-4')).toBe('refresh_token_wp_4')
  })

  it('BE → 브라우저: Set-Cookie의 refresh_token 이름만 레인 것으로 바꾼다 (속성은 그대로)', () => {
    const set = [
      'refresh_token=abc; Path=/api/auth; Max-Age=1209600; HttpOnly; SameSite=Strict',
      'other=1; Path=/',
    ]
    expect(renameSetCookies(set, 'refresh_token', 'refresh_token_wp_4')).toEqual([
      'refresh_token_wp_4=abc; Path=/api/auth; Max-Age=1209600; HttpOnly; SameSite=Strict',
      'other=1; Path=/',
    ])
    expect(renameSetCookies('refresh_token=; Max-Age=0', 'refresh_token', 'x')).toEqual([
      'x=; Max-Age=0',
    ])
    expect(renameSetCookies(undefined, 'refresh_token', 'x')).toBeUndefined()
  })

  it('브라우저 → BE: 메인 refresh_token은 버리고 레인 쿠키를 refresh_token으로 보낸다', () => {
    expect(
      laneCookieHeader(
        'refresh_token=main; refresh_token_wp_4=lane; refresh_token_lanes=other; a=1',
        'refresh_token',
        'refresh_token_wp_4',
      ),
    ).toBe('refresh_token=lane; refresh_token_lanes=other; a=1')
    // 레인 쿠키가 없으면 메인 것도 보내지 않는다 (다른 DB의 토큰)
    expect(laneCookieHeader('refresh_token=main; a=1', 'refresh_token', 'refresh_token_wp_4')).toBe(
      'a=1',
    )
    expect(laneCookieHeader('', 'refresh_token', 'x')).toBe('')
  })
})
