// 동시 세션 레인(worktree, #372)의 dev 서버 프록시용 refresh 쿠키 격리 (PR #375 Codex).
// 쿠키는 호스트 단위라 포트를 가리지 않는다: 메인(5173)과 레인(5174)이 함께 로그인하면 같은 refresh_token(Path=/api/auth)을
// 서로 덮어쓰고, 레인은 로컬 DB도 달라 상대 쪽 refresh가 실패해 로그아웃된다.
// 그래서 레인 프록시가 BE의 Set-Cookie 이름을 refresh_token_<레인>으로 바꿔 브라우저에 두고, BE로 보낼 때 refresh_token으로 되돌린다.
// BE·메인 작업 트리·운영 배포는 바뀌지 않는다 (vite.config.js가 레인일 때만 붙인다).

export const REFRESH_COOKIE = 'refresh_token'

/** 레인의 브라우저 쪽 쿠키 이름 */
export const laneCookieName = (lane) =>
  `${REFRESH_COOKIE}_${String(lane).replace(/[^A-Za-z0-9]/g, '_')}`

/** BE → 브라우저: Set-Cookie 값(문자열·배열)에서 from 쿠키의 이름만 to로 바꾼다 */
export function renameSetCookies(setCookie, from, to) {
  if (setCookie == null) return setCookie
  const list = Array.isArray(setCookie) ? setCookie : [setCookie]
  return list.map((c) => (c.startsWith(`${from}=`) ? `${to}=${c.slice(from.length + 1)}` : c))
}

/** 브라우저 → BE: Cookie 헤더에서 from(메인 쿠키)은 버리고 to(레인 쿠키)를 from 이름으로 보낸다 */
export function laneCookieHeader(cookie, from, to) {
  return String(cookie ?? '')
    .split(/;\s*/)
    .filter(Boolean)
    .flatMap((pair) => {
      const name = pair.slice(0, pair.indexOf('=') < 0 ? pair.length : pair.indexOf('='))
      if (name === from) return []
      if (name === to) return [`${from}${pair.slice(name.length)}`]
      return [pair]
    })
    .join('; ')
}

/** vite server.proxy 항목에 펼쳐 넣는 configure (http-proxy 이벤트) */
export function laneCookieProxy(lane) {
  const to = laneCookieName(lane)
  return {
    configure(proxy) {
      proxy.on('proxyReq', (proxyReq, req) => {
        if (req.headers.cookie)
          proxyReq.setHeader('cookie', laneCookieHeader(req.headers.cookie, REFRESH_COOKIE, to))
      })
      proxy.on('proxyRes', (res) => {
        const set = res.headers['set-cookie']
        if (set) res.headers['set-cookie'] = renameSetCookies(set, REFRESH_COOKIE, to)
      })
    },
  }
}
