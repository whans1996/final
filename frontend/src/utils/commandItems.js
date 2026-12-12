// 명령창 항목 (WP-12b AC10·AC11). 화면 = 지금 사용자에게 보이는 메뉴(navGroups, 셸 옆 메뉴와 같은 출처) + 프로필·설정(회원)·도움말,
// 검색 = SEARCH_TARGETS마다 "…에서 '검색어' 검색"(searchLocation), 동작 = 단축키 보기.
// 새 메뉴·검색 대상은 route meta.nav·SEARCH_TARGETS에 한 줄 더하면 여기에도 저절로 나온다 (WP-11 U6 "내 분석" 등)
import { navGroups } from './navItems'
import { KEYWORD_MAX, searchLocation, searchTargetsFor } from './searchTargets'

const includes = (label, query) => label.toLowerCase().includes(query.toLowerCase())

function screenItems(routes, auth) {
  const items = navGroups(routes, auth).flatMap((g) =>
    g.items.map(({ label, to }) => ({ label, to })),
  )
  if (auth.isLoggedIn && auth.user?.id != null) {
    items.push({ label: '내 프로필', to: `/users/${auth.user.id}` })
    items.push({ label: '설정', to: '/me/settings' })
  }
  if (routes.some((r) => r.path === '/help')) items.push({ label: '도움말', to: '/help' })
  return items.map((item) => ({ ...item, id: `screen:${item.to}`, kind: 'screen' }))
}

const ACTIONS = [{ id: 'action:hotkeys', kind: 'action', label: '단축키 보기', action: 'hotkeys' }]

/**
 * 입력에 맞는 묶음 `[{ key, label, items }]`. 항목이 없는 묶음은 뺀다.
 * @param {Array} routes router.options.routes
 * @param {{ isLoggedIn: boolean, isAdmin: boolean, user?: { id: number } | null }} auth
 * @param {string} rawQuery
 */
export function commandSections(routes, auth, rawQuery) {
  const query = String(rawQuery ?? '').trim()
  const screens = screenItems(routes, auth).filter((i) => !query || includes(i.label, query))
  // 검색어는 목록 API 한도까지만 넘기고 보이는 글자도 같게 (Codex 리뷰)
  const keyword = query.slice(0, KEYWORD_MAX).trim()
  const search = query
    ? searchTargetsFor(auth.isLoggedIn).map((t) => ({
        id: `search:${t.key}`,
        kind: 'search',
        label: `${t.label}에서 '${keyword}' 검색`,
        to: searchLocation(t.key, keyword),
      }))
    : []
  const actions = ACTIONS.filter((a) => !query || includes(a.label, query))
  return [
    { key: 'screens', label: '화면', items: screens },
    { key: 'search', label: '검색', items: search },
    { key: 'actions', label: '동작', items: actions },
  ].filter((s) => s.items.length > 0)
}

/** 묶음 순서대로 펼친 항목 (↑↓ 이동 순서) */
export function flatItems(sections) {
  return sections.flatMap((s) => s.items)
}
