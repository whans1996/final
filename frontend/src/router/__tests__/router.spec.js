import { describe, expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'

// NU-3 AC10: 옛 주소는 새 화면의 탭으로 바꿔 보내고 쿼리를 지킨다 (알림·북마크·BE가 준 링크)
async function landAt(path) {
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(path)
  await router.isReady()
  return router.currentRoute.value
}

describe('옛 주소 redirect (NU-3 AC10)', () => {
  it('AC10 /review-plans → /review?tab=plans (기간 쿼리 보존)', async () => {
    const plain = await landAt('/review-plans')
    expect(plain.path).toBe('/review')
    expect(plain.query).toEqual({ tab: 'plans' })

    const period = await landAt('/review-plans?from=2026-12-04&to=2026-12-10')
    expect(period.path).toBe('/review')
    expect(period.query).toEqual({ from: '2026-12-04', to: '2026-12-10', tab: 'plans' })
    expect(period.name).toBe('today-review')
  })

  it('AC10 /wrong-notes → /review?tab=wrong (다른 쿼리 보존)', async () => {
    const route = await landAt('/wrong-notes?utm=mail')
    expect(route.path).toBe('/review')
    expect(route.query).toEqual({ utm: 'mail', tab: 'wrong' })
  })

  it('AC10 옛 주소의 #해시도 그대로 넘긴다 (리뷰 P3)', async () => {
    expect((await landAt('/wrong-notes#item-3')).hash).toBe('#item-3')
    expect((await landAt('/review-plans#today')).hash).toBe('#today')
    expect((await landAt('/people?q=kim#list')).hash).toBe('#list')
  })

  it('AC10 /people → /feed?tab=people (검색어 q 보존)', async () => {
    const plain = await landAt('/people')
    expect(plain.path).toBe('/feed')
    expect(plain.query).toEqual({ tab: 'people' })

    const search = await landAt('/people?q=스프링')
    expect(search.fullPath).toBe('/feed?q=%EC%8A%A4%ED%94%84%EB%A7%81&tab=people')
    expect(search.query).toEqual({ q: '스프링', tab: 'people' })
  })

  it('AC10 이름(review-plans·wrong-notes·people)으로 가도 새 주소로 간다', async () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push({ name: 'review-plans' })
    expect(router.currentRoute.value.fullPath).toBe('/review?tab=plans')
    await router.push({ name: 'wrong-notes' })
    expect(router.currentRoute.value.fullPath).toBe('/review?tab=wrong')
    await router.push({ name: 'people', query: { q: 'a' } })
    expect(router.currentRoute.value.fullPath).toBe('/feed?q=a&tab=people')
  })

  it('AC10 redirect 뒤 화면도 로그인이 필요하다 (가드는 바뀐 주소의 meta를 본다)', async () => {
    expect((await landAt('/review-plans')).meta.requiresAuth).toBe(true)
    expect((await landAt('/people')).meta.requiresAuth).toBe(true)
  })
})
