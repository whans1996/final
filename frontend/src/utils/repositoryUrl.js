// 저장소 주소 형식 검사 (WP-4 AC13). BE analysis/fetch/RepositoryUrl.parse와 같은 규칙이고, 최종 판정은 서버다.
// 요청 버튼 아래 "빠진 것" 목록에 쓰려고 맞다·아니다만 돌려준다 (서버 문구는 400 details.sourceUrl로 따로 온다).

const MAX_LENGTH = 500
const GITLAB_MAX_SEGMENTS = 20
const SCHEME_PREFIX = /^https?:\/\//i
const GITHUB_OWNER = /^[A-Za-z0-9-]{1,39}$/
const GITHUB_REPO = /^[A-Za-z0-9._-]{1,100}$/
const GITLAB_SEGMENT = /^[A-Za-z0-9._-]{1,255}$/
const DOT_SEGMENTS = new Set(['.', '..'])
const HOSTS = {
  'github.com': 'github.com',
  'www.github.com': 'github.com',
  'gitlab.com': 'gitlab.com',
}

function indexOfAny(text, chars) {
  for (let i = 0; i < text.length; i++) if (chars.includes(text[i])) return i
  return -1
}

/** 공개 GitHub·GitLab(gitlab.com) 저장소 주소 형식이면 true. */
export function isRepositoryUrl(input) {
  // Java String.strip()처럼 앞뒤 공백을 지운다
  const url = typeof input === 'string' ? input.trim() : ''
  if (!url || url.length > MAX_LENGTH) return false
  const scheme = SCHEME_PREFIX.exec(url)
  if (!scheme) return false

  const rest = url.slice(scheme[0].length)
  const authorityEnd = indexOfAny(rest, '/?#')
  const authority = authorityEnd < 0 ? rest : rest.slice(0, authorityEnd)
  let path = authorityEnd < 0 ? '' : rest.slice(authorityEnd)
  const host = HOSTS[authority.toLowerCase()]
  if (!host) return false
  if (indexOfAny(path, '?#') >= 0) return false
  if (path.endsWith('/')) path = path.slice(0, -1)
  if (path.endsWith('.git')) path = path.slice(0, -'.git'.length)
  const segments = path ? path.slice(1).split('/') : []
  if (!segments.length || segments.includes('')) return false

  let ok
  if (host === 'github.com') {
    ok =
      segments.length === 2 &&
      GITHUB_OWNER.test(segments[0]) &&
      GITHUB_REPO.test(segments[1]) &&
      !DOT_SEGMENTS.has(segments[1])
  } else {
    ok =
      segments.length >= 2 &&
      segments.length <= GITLAB_MAX_SEGMENTS &&
      !segments.includes('-') &&
      segments.every((s) => GITLAB_SEGMENT.test(s) && !DOT_SEGMENTS.has(s))
  }
  // 정규화(https://, 호스트 소문자·www 없음)한 주소도 500자 이하여야 한다
  return ok && `https://${host}/${segments.join('/')}`.length <= MAX_LENGTH
}
