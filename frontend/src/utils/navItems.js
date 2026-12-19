// 헤더·관리자 메뉴를 route 메타로 만든다 (F-00b AC8·AC9). 메뉴를 배열 끝에 이어 붙이면 두 사람의 추가가 같은 줄에서
// 충돌하므로, 각 기능은 자기 route 파일에 meta만 단다.
//   헤더: meta.nav = { label, order, show: 'all' | 'guest' | 'user' | 'admin', group?, guestGroup?, icon? }
//         (all은 로그인 여부와 상관없이 모두에게, user는 ADMIN에게도 보인다)
//         group은 NAV_GROUPS의 key(회원 옆 메뉴·드로어·비회원 윗메뉴), guestGroup은 비회원 윗메뉴에만 넣을 때의 key,
//         icon은 utils/navIcons.js의 Lucide 이름 (F-29b 옆 메뉴)
//         NU-3 AC7: 회원 옆 메뉴는 7개로 고정했다(대시보드 / 내 프로젝트·면접 준비 / 복습·개념 카드 / 팀·커뮤니티).
//         새 화면은 group을 달지 말고 meta.navSection으로 묶음 대표 항목에 붙이고, 필요하면 SECTION_TABS에 탭을 더한다
//   묶음 대표 강조: meta.navSection = NAV_SECTIONS의 key (그 화면에 있으면 대표 메뉴 항목이 지금 위치로 강조된다, NU-3 AC8)
//   묶음 탭 줄: meta.sectionTabs = SECTION_TABS의 key (회원 셸이 화면 머리에 SectionTabs를 그린다, NU-3 AC8)
//   이동 경로 탭 이름: meta.tabs = { <?tab 값>: '탭 이름' } (NU-3 AC13 "학습 / 복습 / 오답 노트")
//   관리 탭: /admin 자식 route의 meta.adminNav = { label, order, group? } (UX-4: 관리자 화면 머리의 링크 탭 줄.
//         group이 같은 항목(신고 3종 'reports')은 ADMIN_TAB_GROUPS 이름의 탭 하나로 묶는다)

const byOrder = (a, b) => a.order - b.order

function visible(show, auth) {
  if (show === 'all') return true
  if (show === 'guest') return !auth.isLoggedIn
  if (show === 'user') return auth.isLoggedIn
  if (show === 'admin') return auth.isAdmin
  return false
}

/** 최상위 route 중 meta.nav가 있고 지금 사용자에게 보이는 것을 order 순서로 `{ label, to }`로 만든다. */
export function navItems(routes, auth) {
  return routes
    .filter((r) => r.meta?.nav && visible(r.meta.nav.show, auth))
    .map((r) => ({ ...r.meta.nav, to: r.path }))
    .sort(byOrder)
    .map(({ label, to }) => ({ label, to }))
}

/**
 * 옆 메뉴·드로어 묶음 순서·제목 (WP-12b AC8, 12-05 사용자 결정, NU-3 AC7). 맨 위 home은 제목 없이 대시보드 한 줄이다
 * (label '' → 셸이 제목을 그리지 않는다). 내 코드(내 프로젝트·면접 준비) · 학습(복습·개념 카드) · 함께(팀·커뮤니티)
 */
export const NAV_GROUPS = [
  { key: 'home', label: '' },
  { key: 'code', label: '내 코드' },
  { key: 'learn', label: '학습' },
  { key: 'together', label: '함께' },
]

/** 묶음 대표 메뉴 항목 (meta.navSection → 강조할 메뉴의 to, NU-3 AC8) */
export const NAV_SECTIONS = {
  projects: '/analyses',
  interview: '/interview',
  review: '/review',
  community: '/community',
}

/** 묶음 탭 줄 (meta.sectionTabs → 링크 탭, NU-3 AC8·9절 4). 회원 셸만 그린다 */
export const SECTION_TABS = {
  projects: {
    label: '내 프로젝트',
    items: [
      // AU-1 AC58: "내 분석·분석 기록·프로젝트" 대신 묶음 이름은 내 프로젝트 하나, 탭은 무엇을 보이는지로
      { label: '전체 분석', to: '/analyses' },
      { label: '저장소별 버전', to: '/projects' },
      { label: '샘플', to: '/samples' },
    ],
  },
  community: {
    label: '커뮤니티',
    items: [
      { label: '글', to: '/community' },
      { label: '공개 분석', to: '/showcase' },
      { label: '소식', to: '/feed' },
      { label: '챌린지', to: '/challenges' },
    ],
  },
}

/** 이 사용자의 메뉴 묶음 key. 비회원은 guestGroup(비회원 윗메뉴에만 넣는 항목)이 있으면 그것을 쓴다 */
function groupOf(nav, auth) {
  return auth.isLoggedIn ? nav.group : (nav.guestGroup ?? nav.group)
}

/**
 * 묶음이 있는 최상위 route를 NAV_GROUPS 순서로 묶어 `[{ key, label, items: [{ label, to, icon }] }]`로 만든다.
 * 그룹 안은 order 순이고, 보이는 항목이 없는 그룹·묶음이 없는 항목(로그인·관리자 등)은 뺀다.
 */
export function navGroups(routes, auth) {
  const entries = routes
    .filter((r) => r.meta?.nav && groupOf(r.meta.nav, auth) && visible(r.meta.nav.show, auth))
    .map((r) => ({ ...r.meta.nav, group: groupOf(r.meta.nav, auth), to: r.path }))
    .sort(byOrder)
  return NAV_GROUPS.map(({ key, label }) => ({
    key,
    label,
    items: entries
      .filter((e) => e.group === key)
      .map(({ label: itemLabel, to, icon }) => ({ label: itemLabel, to, icon })),
  })).filter((g) => g.items.length > 0)
}

/**
 * 옆 메뉴에서 빠졌지만 묶음(meta.navSection)에 속한 화면 `[{ label, to }]` (NU-3 AC7, 명령창 화면 목록이 잃지 않게).
 * 지금 사용자에게 보이는 meta.nav 중 묶음 메뉴(navGroups)에 없는 것을 order 순서로 돌려준다.
 */
export function sectionScreens(routes, auth) {
  return routes
    .filter(
      (r) =>
        r.meta?.nav &&
        r.meta.navSection &&
        !groupOf(r.meta.nav, auth) &&
        visible(r.meta.nav.show, auth),
    )
    .map((r) => ({ ...r.meta.nav, to: r.path }))
    .sort(byOrder)
    .map(({ label, to }) => ({ label, to }))
}

/** /admin route의 자식 중 meta.adminNav가 있는 것을 order 순서로 `{ label, to: { name } }`로 만든다. */
export function adminNavItems(adminRoute) {
  return (adminRoute?.children ?? [])
    .filter((c) => c.meta?.adminNav)
    .map((c) => ({ ...c.meta.adminNav, to: { name: c.name } }))
    .sort(byOrder)
    .map(({ label, to }) => ({ label, to }))
}

/** UX-4 (AU-1 AC55): 관리 탭에서 여러 화면을 하나로 묶는 adminNav.group과 그 탭 이름 */
export const ADMIN_TAB_GROUPS = { reports: '신고 처리' }

/**
 * UX-4 (AU-1 AC55) 관리 탭 줄: adminNav 항목을 order 순서로 탭으로 만들고, group이 같은 항목은 탭 하나로 묶는다
 * (첫 항목으로 간다). `paths`는 그 탭에 속한 자식 경로라 하위 화면(`concepts/new` 등)에서도 탭을 지금 위치로 본다.
 * @returns {{ label: string, to: { name: string }, paths: string[] }[]}
 */
export function adminTabs(adminRoute) {
  const items = (adminRoute?.children ?? [])
    .filter((c) => c.meta?.adminNav)
    .map((c) => ({ ...c.meta.adminNav, name: c.name, path: c.path }))
    .sort(byOrder)
  const tabs = []
  const grouped = new Map()
  for (const item of items) {
    const existing = item.group ? grouped.get(item.group) : null
    if (existing) {
      existing.paths.push(item.path)
      continue
    }
    const tab = {
      label: (item.group && ADMIN_TAB_GROUPS[item.group]) || item.label,
      to: { name: item.name },
      paths: [item.path],
    }
    if (item.group) grouped.set(item.group, tab)
    tabs.push(tab)
  }
  return tabs
}

/**
 * 지금 경로에 맞는 메뉴의 `to`를 고른다 (F-29b AC2). 같거나 하위 경로(`/analyses/12` → `/analyses`)면 맞고,
 * 여럿이 맞으면 가장 긴 것. 맞는 메뉴가 없으면 null.
 * NU-3 AC8: section(route.meta.navSection)의 대표 항목이 메뉴에 있으면 경로보다 먼저 그것을 고른다
 * (`/challenges` → 커뮤니티, `/projects/3` → 내 프로젝트).
 */
export function activeNavPath(path, items, section) {
  const representative = section ? NAV_SECTIONS[section] : undefined
  if (representative && items.some((i) => i.to === representative)) return representative
  let best = null
  for (const { to } of items) {
    if (typeof to !== 'string') continue
    const hit = path === to || path.startsWith(to.endsWith('/') ? to : `${to}/`)
    if (hit && (best === null || to.length > best.length)) best = to
  }
  return best
}

/**
 * 헤더 이동 경로 (NU-3 AC13): `[{ kind: 'group' | 'screen' | 'tab', label }]`. "함께 / 챌린지", "학습 / 복습 / 오답 노트".
 * 묶음은 지금 강조되는 메뉴 항목(activeNavPath)의 묶음 이름(제목 없는 home 묶음은 빼고), 화면은 meta.title(없으면 메뉴 이름),
 * 탭은 meta.tabs[?tab]이다 (기본 탭은 쿼리가 없어 붙지 않는다).
 * @param {{ path: string, query?: object, meta?: object }} route
 * @param {Array} groups navGroups() 결과
 */
export function breadcrumb(route, groups) {
  const meta = route.meta ?? {}
  const entries = groups.flatMap((g) => g.items.map((item) => ({ ...item, group: g.label })))
  const activeTo = activeNavPath(route.path, entries, meta.navSection)
  const active = entries.find((e) => e.to === activeTo)
  const screen = meta.title || meta.nav?.label || active?.label
  const tab = typeof route.query?.tab === 'string' ? meta.tabs?.[route.query.tab] : undefined
  return [
    active?.group ? { kind: 'group', label: active.group } : null,
    screen ? { kind: 'screen', label: screen } : null,
    tab ? { kind: 'tab', label: tab } : null,
  ].filter(Boolean)
}
