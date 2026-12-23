// 명령창 항목 (WP-12b AC10·AC11). 화면 = 지금 사용자에게 보이는 메뉴(navGroups, 셸 옆 메뉴와 같은 출처) + 옆 메뉴에서 빠진 묶음 화면
// (sectionScreens, NU-3) + 프로필·팔로우 목록(UX-17 AC38)·설정(회원)·도움말,
// 검색 = SEARCH_TARGETS마다 "…에서 '검색어' 검색"(searchLocation), 동작 = 단축키 보기.
// 새 메뉴·검색 대상은 route meta.nav·SEARCH_TARGETS에 한 줄 더하면 여기에도 저절로 나온다 (WP-11 U6 "내 분석" 등)
import { navGroups, sectionScreens } from './navItems'
import { clipKeyword, searchLocation, searchTargetsFor } from './searchTargets'

const includes = (label, query) => label.toLowerCase().includes(query.toLowerCase())

function screenItems(routes, auth) {
  const items = navGroups(routes, auth).flatMap((g) =>
    g.items.map(({ label, to }) => ({ label, to })),
  )
  // NU-3 AC7: 옆 메뉴에서 빠진 화면(분석 요청·프로젝트·공개 분석·피드 등)도 명령창에서는 바로 간다
  items.push(...sectionScreens(routes, auth))
  if (auth.isLoggedIn && auth.user?.id != null) {
    items.push({ label: '내 프로필', to: `/users/${auth.user.id}` })
    items.push({ label: '내 팔로우 목록', to: `/users/${auth.user.id}/follows?tab=followings` })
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
  const search = query
    ? searchTargetsFor(auth.isLoggedIn).map((t) => ({
        id: `search:${t.key}`,
        kind: 'search',
        // 검색어는 그 목록 API 한도까지만 넘기고 보이는 글자도 같게 (Codex 리뷰)
        label: `${t.label}에서 '${clipKeyword(t, query)}' 검색`,
        to: searchLocation(t.key, query),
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
