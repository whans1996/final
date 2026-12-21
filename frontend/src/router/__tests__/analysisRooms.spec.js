import { describe, expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import analysisRoutes from '@/router/routes/analysis'
import { codeLink, legacyRoomTarget, roomLink, roomOfRouteName } from '@/utils/codeLink'

// 화면 컴포넌트는 불러오지 않는다: 주소 바꾸기만 본다
const Stub = { render: () => null }
function stubbed(routes) {
  return routes.map((r) => ({
    ...r,
    ...(r.component ? { component: Stub } : {}),
    ...(r.children ? { children: stubbed(r.children) } : {}),
  }))
}

async function landAt(path) {
  const router = createRouter({ history: createMemoryHistory(), routes: stubbed(analysisRoutes) })
  await router.push(path)
  await router.isReady()
  return router.currentRoute.value
}

describe('FR-1a 분석 방 주소 (FR-1 0.1절)', () => {
  it.each([
    ['/analyses/42', 'analysis-overview'],
    ['/analyses/42/map', 'analysis-map'],
    ['/analyses/42/learn', 'analysis-learn'],
    ['/analyses/42/learn/7', 'analysis-learn-unit'],
    ['/analyses/42/talk', 'analysis-talk'],
  ])('AC2 %s는 %s 방으로 그린다', async (path, name) => {
    const route = await landAt(path)
    expect(route.name).toBe(name)
    expect(route.fullPath).toBe(path)
  })

  // 별칭 표 10줄 (AC3). 나머지 쿼리(file·lines·tour·flow·conversation·sample)는 유지한다
  it.each([
    ['?tab=structure&tour=1', '/analyses/42/map?tab=structure&tour=1'],
    ['?tab=map&flow=9', '/analyses/42/map?tab=structure&flow=9'],
    ['?tab=files&file=101&lines=12-30', '/analyses/42/map?tab=files&file=101&lines=12-30'],
    ['?tab=file&file=101', '/analyses/42/map?tab=files&file=101'],
    ['?tab=flows&flow=8&step=2', '/analyses/42/map?tab=flows&flow=8&step=2'],
    ['?tab=flow', '/analyses/42/map?tab=flows'],
    ['?tab=concepts', '/analyses/42/learn?tab=concepts'],
    ['?tab=concept', '/analyses/42/learn?tab=concepts'],
    ['?tab=quiz', '/analyses/42/learn?tab=quiz'],
    ['?tab=quizzes&sample=1', '/analyses/42/learn?tab=quiz&sample=1'],
    ['?flow=7&stage=check&step=2', '/analyses/42/learn/7?stage=check&step=2'],
    // 숫자가 아닌 단원은 단원 주소(404)로 보내지 않고 버린다
    ['?flow=abc', '/analyses/42'],
    ['?tab=interview', '/analyses/42/talk'],
    ['?ask=1&conversation=70', '/analyses/42?conversation=70&drawer=ask'],
    ['?tab=qa', '/analyses/42?drawer=ask'],
    ['?tab=question&file=101', '/analyses/42/map?tab=files&file=101&drawer=ask'],
    ['?glance=1', '/analyses/42'],
    ['?tab=overview&level=SENIOR', '/analyses/42?level=SENIOR'],
    ['?view=classic', '/analyses/42/map'],
    ['?tab=changes&base=40', '/analyses/42/map?tab=structure&base=40&changed=1'],
    ['?sample=1', '/analyses/42?sample=1'],
    ['?tab=nope&conversation=7', '/analyses/42?conversation=7'],
  ])('AC3 옛 주소 /analyses/42%s → %s', async (query, expected) => {
    const route = await landAt(`/analyses/42${query}`)
    const want = new URL(expected, 'http://x')
    expect(route.path).toBe(want.pathname)
    expect(route.query).toEqual(Object.fromEntries(want.searchParams))
  })

  it('AC3 예전 route 이름 analysis-detail도 새 주소로 간다 (다른 묶음 링크)', async () => {
    const router = createRouter({ history: createMemoryHistory(), routes: stubbed(analysisRoutes) })
    // 링크 주소는 예전처럼 깔끔하고, 주소로 들어오면 한눈에 방이 받는다
    expect(router.resolve({ name: 'analysis-detail', params: { id: '42' } }).href).toBe(
      '/analyses/42',
    )
    expect(router.resolve('/analyses/42').name).toBe('analysis-overview')
    await router.push({
      name: 'analysis-detail',
      params: { id: '42' },
      query: { tab: 'files', file: '3', lines: '2-4' },
    })
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/map?tab=files&file=3&lines=2-4')
    await router.push({ name: 'analysis-detail', params: { id: '42' } })
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42')
    expect(router.currentRoute.value.name).toBe('analysis-overview')
    // 별칭이 쿼리를 다 쓰면 원래 쿼리가 다시 붙지 않는다 (면접 질문 카드의 { flow } 링크)
    await router.push({ name: 'analysis-detail', params: { id: '42' }, query: { flow: '7' } })
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/learn/7')
    await router.push({ name: 'analysis-detail', params: { id: '42' }, query: { view: 'classic' } })
    expect(router.currentRoute.value.fullPath).toBe('/analyses/42/map')
  })

  it('AC14 roomLink·codeLink는 별칭을 거치지 않는 새 주소를 만든다', () => {
    expect(roomLink(42)).toEqual({ path: '/analyses/42' })
    expect(roomLink(42, 'MAP', { tab: 'files', file: 3, lines: null })).toEqual({
      path: '/analyses/42/map',
      query: { tab: 'files', file: '3' },
    })
    expect(roomLink(42, 'LEARN', { unitId: 7, stage: 'read' })).toEqual({
      path: '/analyses/42/learn/7',
      query: { stage: 'read' },
    })
    expect(roomLink(42, 'TALK')).toEqual({ path: '/analyses/42/talk' })
    expect(codeLink(42, { fileId: 3, startLine: 12, endLine: 30 })).toBe(
      '/analyses/42/map?tab=files&file=3&lines=12-30',
    )
    expect(codeLink(42, { fileId: 3, lines: '5-6' })).toBe(
      '/analyses/42/map?tab=files&file=3&lines=5-6',
    )
    expect(codeLink(null, { fileId: 3 })).toBeNull()
  })

  it('AC3 방 안에서 다른 방의 탭을 가리키는 쿼리도 그 방으로 바꾼다', () => {
    expect(legacyRoomTarget(42, { tab: 'concepts' }, 'MAP')).toEqual({
      path: '/analyses/42/learn',
      query: { tab: 'concepts' },
    })
    expect(legacyRoomTarget(42, { tab: 'files', file: '3' }, 'LEARN', 7)).toEqual({
      path: '/analyses/42/map',
      query: { tab: 'files', file: '3' },
    })
    // 지도 방의 ?flow=는 겹친 흐름이라 그대로
    expect(legacyRoomTarget(42, { tab: 'structure', flow: '9' }, 'MAP')).toBeNull()
    expect(legacyRoomTarget(42, { stage: 'read' }, 'LEARN', 7)).toBeNull()
    expect(roomOfRouteName('analysis-learn-unit')).toBe('LEARN')
  })
})
