import { describe, expect, it } from 'vitest'
import { commandSections, flatItems } from '@/utils/commandItems'

const routes = [
  {
    path: '/dashboard',
    meta: { nav: { label: '대시보드', order: 1, show: 'user', group: 'home' } },
  },
  {
    path: '/analyses/new',
    meta: { nav: { label: '분석 요청', order: 10, show: 'user', group: 'project' } },
  },
  {
    path: '/concepts',
    meta: { nav: { label: '개념 카드', order: 36, show: 'all', group: 'review' } },
  },
  {
    path: '/community',
    meta: { nav: { label: '커뮤니티', order: 6, show: 'all', group: 'explore' } },
  },
  { path: '/login', meta: { nav: { label: '로그인', order: 10, show: 'guest' } } },
  { path: '/help', name: 'help' },
]
const member = { isLoggedIn: true, isAdmin: false, user: { id: 7 } }
const guest = { isLoggedIn: false, isAdmin: false, user: null }

const labels = (section) => section.items.map((i) => i.label)
const byKey = (sections, key) => sections.find((s) => s.key === key)

describe('commandItems (WP-12b AC10)', () => {
  it('AC10 빈 입력: 화면 묶음은 지금 보이는 메뉴(묶음 순서) + 프로필·설정(회원)·도움말, 검색 묶음은 없다', () => {
    const sections = commandSections(routes, member, '')

    expect(sections.map((s) => s.key)).toEqual(['screens', 'actions'])
    expect(labels(byKey(sections, 'screens'))).toEqual([
      '대시보드',
      '분석 요청',
      '개념 카드',
      '커뮤니티',
      '내 프로필',
      '설정',
      '도움말',
    ])
    const profile = byKey(sections, 'screens').items.find((i) => i.label === '내 프로필')
    expect(profile.to).toBe('/users/7')
    expect(labels(byKey(sections, 'actions'))).toEqual(['단축키 보기'])
  })

  it('AC10 비회원은 비회원에게 보이는 메뉴와 도움말만 (프로필·설정·로그인 없음)', () => {
    expect(labels(byKey(commandSections(routes, guest, ''), 'screens'))).toEqual([
      '개념 카드',
      '커뮤니티',
      '도움말',
    ])
  })

  it('AC10 도움말 route가 없으면 도움말 항목도 없다', () => {
    const noHelp = routes.filter((r) => r.path !== '/help')
    expect(labels(byKey(commandSections(noHelp, guest, ''), 'screens'))).not.toContain('도움말')
  })

  it('AC10 입력하면 화면은 이름 포함 검색(대소문자 무시), 검색 묶음은 대상마다 하나씩 searchLocation으로 간다', () => {
    const sections = commandSections(
      [
        ...routes,
        {
          path: '/x',
          meta: { nav: { label: 'API 문서', order: 1, show: 'all', group: 'review' } },
        },
      ],
      member,
      ' api ',
    )

    expect(labels(byKey(sections, 'screens'))).toEqual(['API 문서'])
    const search = byKey(sections, 'search')
    // WP-11 U6: 회원에게는 "내 분석" 대상이 더해진다 (AC5)
    expect(labels(search)).toEqual([
      "개념 카드에서 'api' 검색",
      "커뮤니티에서 'api' 검색",
      "내 프로젝트에서 'api' 검색",
    ])
    expect(search.items[0].to).toEqual({ path: '/concepts', query: { keyword: 'api' } })
    expect(search.items[1].to).toEqual({ path: '/community', query: { keyword: 'api' } })
    expect(search.items[2].to).toEqual({ path: '/analyses', query: { keyword: 'api' } })
  })

  it('AC5 (WP-11) 비회원 검색 묶음에는 "내 분석"이 없다', () => {
    const search = byKey(commandSections(routes, guest, '결제'), 'search')

    expect(labels(search)).toEqual(["개념 카드에서 '결제' 검색", "커뮤니티에서 '결제' 검색"])
  })

  it('AC10 검색 묶음의 검색어는 목록 API 한도(50자)까지만 넘긴다 (Codex 리뷰)', () => {
    const long = 'a'.repeat(60)
    const search = byKey(commandSections(routes, member, long), 'search')

    search.items.forEach((item) => expect(item.to.query.keyword).toBe('a'.repeat(50)))
    expect(search.items[0].label).toBe(`개념 카드에서 '${'a'.repeat(50)}' 검색`)
  })

  it('AC10 동작도 이름으로 걸러지고, 아무것도 안 맞는 화면 묶음은 빠진다', () => {
    const sections = commandSections(routes, member, '단축')

    expect(sections.map((s) => s.key)).toEqual(['search', 'actions'])
    expect(labels(byKey(sections, 'actions'))).toEqual(['단축키 보기'])
  })

  it('AC11 flatItems는 묶음 순서대로 펼치고 항목마다 고유 id가 있다', () => {
    const items = flatItems(commandSections(routes, member, '카'))
    const ids = items.map((i) => i.id)

    expect(new Set(ids).size).toBe(ids.length)
    expect(items.map((i) => i.kind)).toEqual(['screen', 'search', 'search', 'search'])
  })
})

describe('commandItems 묶음 화면 (NU-3 AC7)', () => {
  it('AC7 옆 메뉴에서 빠진 묶음 화면(meta.navSection + 묶음 없는 meta.nav)도 화면 묶음에 남는다', () => {
    const withSection = [
      ...routes,
      {
        path: '/projects',
        meta: { nav: { label: '프로젝트', order: 25, show: 'user' }, navSection: 'projects' },
      },
      {
        path: '/challenges',
        meta: {
          nav: { label: '챌린지', order: 9, show: 'all', guestGroup: 'explore' },
          navSection: 'community',
        },
      },
    ]

    expect(labels(byKey(commandSections(withSection, member, ''), 'screens'))).toEqual([
      '대시보드',
      '분석 요청',
      '개념 카드',
      '커뮤니티',
      '챌린지',
      '프로젝트',
      '내 프로필',
      '설정',
      '도움말',
    ])
    // 비회원은 챌린지가 윗메뉴 묶음에 있으므로 한 번만
    expect(labels(byKey(commandSections(withSection, guest, ''), 'screens'))).toEqual([
      '개념 카드',
      '커뮤니티',
      '챌린지',
      '도움말',
    ])
  })
})
