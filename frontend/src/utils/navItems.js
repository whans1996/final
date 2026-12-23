// 헤더·관리자 메뉴를 route 메타로 만든다 (F-00b AC8·AC9). 메뉴를 배열 끝에 이어 붙이면 두 사람의 추가가 같은 줄에서
// 충돌하므로, 각 기능은 자기 route 파일에 meta만 단다.
//   헤더: meta.nav = { label, order, show: 'all' | 'guest' | 'user' | 'admin', group?, guestGroup?, icon? }
//         (all은 로그인 여부와 상관없이 모두에게, user는 ADMIN에게도 보인다)
//         group은 NAV_GROUPS의 key(회원 옆 메뉴·드로어·비회원 윗메뉴), guestGroup은 비회원 윗메뉴에만 넣을 때의 key,
//         icon은 utils/navIcons.js의 Lucide 이름 (F-29b 옆 메뉴)
//         UX-18: 회원 메뉴는 네 묶음(내 길·복습·면접·사람들)이다.
//         새 화면은 group을 달지 말고 meta.navSection으로 묶음 대표 항목에 붙이고, 필요하면 SECTION_TABS에 탭을 더한다
//         extra: [{ label, order, query, icon? }] = 같은 route의 쿼리 탭을 메뉴 항목으로 하나 더 (UX-8 AC41 "오답 노트"
//         `/review?tab=wrong`). show·group은 원래 항목을 따르고, 주소의 쿼리가 같을 때만 지금 위치다(activeNavPath)
//   묶음 대표 강조: meta.navSection = NAV_SECTIONS의 key (그 화면에 있으면 대표 메뉴 항목이 지금 위치로 강조된다, NU-3 AC8)
//   묶음 탭 줄: meta.sectionTabs = SECTION_TABS의 key (회원 셸이 화면 머리에 SectionTabs를 그린다, NU-3 AC8)
//   회원 셸(UX-18): 위쪽 메뉴(640 미만은 하단)는 묶음 네 칸(mainMenu), 묶음 안의 화면은 헤더 아래 탭 줄(shellTabs)이다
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

/** `/review` + { tab: 'wrong' } → `/review?tab=wrong` */
function withQuery(path, query) {
  const search = new URLSearchParams(query ?? {}).toString()
  return search ? `${path}?${search}` : path
}

/** meta.nav가 있는 최상위 route를 메뉴 항목으로 편다. extra(쿼리 탭 항목)는 원래 항목의 show·group·guestGroup·icon을 물려받는다 */
function navEntries(routes) {
  return routes
    .filter((r) => r.meta?.nav)
    .flatMap((r) => {
      const { extra = [], ...nav } = r.meta.nav
      return [
        { ...nav, to: r.path },
        ...extra.map((e) => ({ ...nav, ...e, to: withQuery(r.path, e.query) })),
      ]
    })
}

/** 최상위 route 중 meta.nav가 있고 지금 사용자에게 보이는 것을 order 순서로 `{ label, to }`로 만든다 (extra 항목은 빼고 route당 하나). */
export function navItems(routes, auth) {
  return routes
    .filter((r) => r.meta?.nav && visible(r.meta.nav.show, auth))
    .map((r) => ({ ...r.meta.nav, to: r.path }))
    .sort(byOrder)
    .map(({ label, to }) => ({ label, to }))
}

/**
 * 메뉴 묶음 넷 (UX-18): 내 길(내 길·내 프로젝트·분석 요청) · 복습(오늘 복습·개념 카드·오답 노트) · 면접(면접 질문·포트폴리오·자소서)
 * · 사람들(소식·팀·커뮤니티·공개 분석·챌린지·개발 뉴스). 위쪽 메뉴·휴대폰 하단 메뉴·드로어가 같은 순서를 쓴다.
 * 비회원은 guestLabel(home은 제목 없음)을 쓴다
 */
export const NAV_GROUPS = [
  { key: 'home', label: '내 길', guestLabel: '' },
  { key: 'review', label: '복습' },
  { key: 'interview', label: '면접' },
  { key: 'explore', label: '사람들', guestLabel: '둘러보기' },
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
    label: '사람들',
    items: [
      { label: '소식', to: '/feed' },
      { label: '팀', to: '/teams' },
      { label: '커뮤니티', to: '/community' },
      { label: '공개 분석', to: '/showcase' },
      { label: '챌린지', to: '/challenges' },
      // FR-1f AC76: 개발 뉴스 (회원만. 비회원 셸은 묶음 탭 줄을 그리지 않는다)
      { label: '개발 뉴스', to: '/news' },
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
  const entries = navEntries(routes)
    .filter((e) => groupOf(e, auth) && visible(e.show, auth))
    .map((e) => ({ ...e, group: groupOf(e, auth) }))
    .sort(byOrder)
  return NAV_GROUPS.map(({ key, label, guestLabel }) => ({
    key,
    label: auth.isLoggedIn ? label : (guestLabel ?? label),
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
 * 여럿이 맞으면 가장 긴 것. 경로로 맞는 메뉴가 없으면 section(route.meta.navSection, NU-3 AC8)의 대표 항목
 * (`/projects/3` → 내 프로젝트, `/projects/3/interview` → 면접 질문), 그것도 메뉴에 없으면 null.
 * UX-8 AC41: 쿼리가 붙은 항목(`/review?tab=wrong`)은 경로(또는 section 대표 경로)가 같고 주소의 쿼리 값이 모두 같을 때만 맞고,
 * 그때는 같은 경로의 쿼리 없는 항목(오늘 복습)보다 먼저 고른다.
 */
export function activeNavPath(path, items, section, query = {}) {
  const representative = section ? NAV_SECTIONS[section] : undefined
  for (const { to } of items) {
    if (typeof to !== 'string' || !to.includes('?')) continue
    const [base, search] = to.split('?')
    if (base !== path && base !== representative) continue
    const params = [...new URLSearchParams(search)]
    if (params.every(([key, value]) => String(query?.[key] ?? '') === value)) return to
  }
  let best = null
  for (const { to } of items) {
    if (typeof to !== 'string' || to.includes('?')) continue
    const hit = path === to || path.startsWith(to.endsWith('/') ? to : `${to}/`)
    if (hit && (best === null || to.length > best.length)) best = to
  }
  if (best) return best
  if (representative && items.some((i) => i.to === representative)) return representative
  return null
}

/** 묶음마다 휴대폰 하단 메뉴에 쓰는 그림 (UX-18). 이름은 utils/navIcons.js */
const GROUP_ICONS = { home: 'Way', review: 'RotateCcw', interview: 'Mic', explore: 'Users' }

/** 묶음의 화면들. 사람들은 메뉴에 없는 개발 뉴스까지 담은 SECTION_TABS를 쓴다 */
function groupScreens(group) {
  return group.key === 'explore' ? SECTION_TABS.community.items : group.items
}

/** 위쪽 메뉴·휴대폰 하단 메뉴 `[{ key, label, to, icon }]` (UX-18): 묶음 하나가 칸 하나, 누르면 그 묶음의 첫 화면 */
export function mainMenu(groups) {
  return groups.map((g) => ({
    key: g.key,
    label: g.label || g.items[0].label,
    to: groupScreens(g)[0].to,
    icon: GROUP_ICONS[g.key] ?? g.items[0].icon,
  }))
}

/** 지금 화면이 속한 묶음 (없으면 null: 설정·알림·관리자처럼 묶음 밖 화면) */
export function activeGroup(route, groups) {
  const to = activeNavPath(
    route.path,
    groups.flatMap((g) => groupScreens(g)),
    route.meta?.navSection,
    route.query,
  )
  return groups.find((g) => to && groupScreens(g).some((item) => item.to === to)) ?? null
}

/**
 * 헤더 아래 탭 줄 (UX-17, NU-3 이동 경로·묶음 탭 줄을 합침): 지금 묶음의 화면들과 지금 탭의 순서.
 * 화면이 하나뿐인 묶음, 자기 탭이 있거나 첫 화면인 곳(meta.ownTabs: 내 길·복습), 묶음 밖 화면은 null.
 * @returns {{ key: string, label: string, items: { label: string, to: string }[], active: number } | null}
 */
export function shellTabs(route, groups) {
  // 화면 안에 같은 탭이 있으면(복습: 오늘·계획·오답 노트) 헤더에 두 번 보이지 않는다
  if (route.meta?.ownTabs) return null
  const group = activeGroup(route, groups)
  if (!group) return null
  const items = groupScreens(group)
  if (items.length < 2) return null
  const to = activeNavPath(route.path, items, route.meta?.navSection, route.query)
  return { key: group.key, label: group.label, items, active: items.findIndex((i) => i.to === to) }
}
