import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import HeaderSearch from '@/components/shell/HeaderSearch.vue'
import { hasOwnSearch, SEARCH_TARGETS, searchLocation } from '@/utils/searchTargets'

const Blank = { template: '<div />' }

async function mountSearch(props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: ['/', '/concepts', '/community', '/analyses'].map((path) => ({
      path,
      component: Blank,
    })),
  })
  router.push('/')
  await router.isReady()
  const wrapper = mount(HeaderSearch, { props, global: { plugins: [router] } })
  return { wrapper, router }
}

async function submit(wrapper) {
  await wrapper.find('form').trigger('submit')
  await flushPromises()
}

describe('HeaderSearch (F-29b AC8·AC9)', () => {
  it('AC8 개념 카드·Spring·트랜잭션으로 Enter를 누르면 /concepts?keyword=트랜잭션&category=spring (펼친 줄)', async () => {
    const { wrapper, router } = await mountSearch({ stacked: true })

    expect(wrapper.find('form').attributes('role')).toBe('search')
    await wrapper.find('select[aria-label="검색 대상"]').setValue('concepts')
    await wrapper.find('select[aria-label="카테고리"]').setValue('spring')
    await wrapper.find('input[type="search"]').setValue('트랜잭션')
    await submit(wrapper)

    expect(router.currentRoute.value.path).toBe('/concepts')
    expect(router.currentRoute.value.query).toEqual({ keyword: '트랜잭션', category: 'spring' })
  })

  it('AC8 대상이 커뮤니티면 /community?keyword=… 이고 카테고리 선택은 보이지 않는다', async () => {
    const { wrapper, router } = await mountSearch({ stacked: true })

    expect(wrapper.find('select[aria-label="카테고리"]').exists()).toBe(true)
    await wrapper.find('select[aria-label="검색 대상"]').setValue('posts')
    expect(wrapper.find('select[aria-label="카테고리"]').exists()).toBe(false)

    await wrapper.find('input[type="search"]').setValue('  트랜잭션 ')
    await submit(wrapper)

    expect(router.currentRoute.value.path).toBe('/community')
    expect(router.currentRoute.value.query).toEqual({ keyword: '트랜잭션' })
  })

  it('AC8 카테고리를 고르지 않으면 keyword만 넘긴다', async () => {
    const { wrapper, router } = await mountSearch()

    await wrapper.find('input[type="search"]').setValue('트랜잭션')
    await submit(wrapper)

    expect(router.currentRoute.value.fullPath).toBe(
      `/concepts?keyword=${encodeURIComponent('트랜잭션')}`,
    )
  })

  it('AC8 빈 검색어·공백만 있으면 이동하지 않는다', async () => {
    const { wrapper, router } = await mountSearch()

    await submit(wrapper)
    await wrapper.find('input[type="search"]').setValue('   ')
    await submit(wrapper)

    expect(router.currentRoute.value.path).toBe('/')
  })

  it('AC9 검색 대상은 keyword API가 있는 개념 카드·커뮤니티뿐이고 searchTargets 배열에서 온다', async () => {
    const { wrapper } = await mountSearch()
    const options = wrapper.findAll('select[aria-label="검색 대상"] option')

    // WP-11 U6: "내 분석"은 회원에게만 (auth 대상). 비회원 헤더는 개념 카드·커뮤니티뿐이다
    expect(SEARCH_TARGETS.map((t) => t.key)).toEqual(['concepts', 'posts', 'analyses'])
    expect(options.map((o) => [o.attributes('value'), o.text()])).toEqual([
      ['concepts', '개념 카드'],
      ['posts', '커뮤니티'],
    ])
  })

  it('AC5 (WP-11) 회원 헤더는 "내 분석"으로 검색하면 /analyses?keyword=… 로 간다', async () => {
    const { wrapper, router } = await mountSearch({ member: true })
    const options = wrapper.findAll('select[aria-label="검색 대상"] option')
    expect(options.map((o) => o.text())).toEqual(['개념 카드', '커뮤니티', '내 프로젝트'])

    await wrapper.find('select[aria-label="검색 대상"]').setValue('analyses')
    await wrapper.find('input[type="search"]').setValue(' 결제 ')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/analyses?keyword=%EA%B2%B0%EC%A0%9C')
  })

  it('AC9 searchLocation: 모르는 대상은 첫 대상으로, 대상에 없는 필터는 버린다', () => {
    expect(searchLocation('posts', 'a', { category: 'spring' })).toEqual({
      path: '/community',
      query: { keyword: 'a' },
    })
    expect(searchLocation('nope', ' a ')).toEqual({ path: '/concepts', query: { keyword: 'a' } })
    expect(searchLocation('concepts', '')).toBeNull()
  })

  it('AC8 검색어는 목록 API 한도(50자)까지만 입력받는다 (Codex P2)', async () => {
    const { wrapper } = await mountSearch()

    expect(wrapper.find('input[type="search"]').attributes('maxlength')).toBe('50')
  })

  it('WP-12b AC24 stacked(🔍로 펼친 줄)면 대상·카테고리는 윗줄, 검색어·검색 버튼은 아랫줄 전체 폭이다', async () => {
    const { wrapper } = await mountSearch({ stacked: true })

    const form = wrapper.find('form')
    expect(form.classes()).toEqual(expect.arrayContaining(['flex-col', 'sm:flex-row']))
    const pick = wrapper.find('[data-row="pick"]')
    const query = wrapper.find('[data-row="query"]')
    expect(pick.findAll('select').map((s) => s.attributes('aria-label'))).toEqual([
      '검색 대상',
      '카테고리',
    ])
    expect(query.find('input[type="search"]').exists()).toBe(true)
    expect(query.find('button[type="submit"]').exists()).toBe(true)
    expect(query.classes()).toContain('w-full')
    // 넘치지 않게: 줄은 줄어들 수 있고 입력은 남는 폭을 채운다
    expect(query.find('input').classes()).toEqual(expect.arrayContaining(['min-w-0', 'flex-1']))
    pick.findAll('select').forEach((s) => expect(s.classes()).toContain('min-w-0'))
  })

  it('WP-12b AC24 stacked면 누를 수 있는 요소가 640 미만에서 높이 44px(h-11)이고 640 이상은 36px 한 줄이다', async () => {
    const { wrapper } = await mountSearch({ stacked: true })

    const controls = [...wrapper.findAll('select'), wrapper.find('input'), wrapper.find('button')]
    controls.forEach((c) => {
      expect(c.classes().some((k) => k === 'h-11' || k === 'size-11')).toBe(true)
      expect(c.classes().some((k) => k === 'sm:h-9' || k === 'sm:size-9')).toBe(true)
    })
  })

  it('WP-12b AC24 헤더 안 한 줄 검색(stacked 아님)은 그대로 한 줄이다', async () => {
    const { wrapper } = await mountSearch()

    expect(wrapper.find('[data-row]').exists()).toBe(false)
    expect(wrapper.find('form').classes()).not.toContain('flex-col')
    expect(wrapper.find('input').classes()).toContain('h-9')
  })

  it('UX-1 헤더 안 한 줄 검색은 테두리 하나인 칸이고 카테고리 선택이 없으며, 안내 글이 대상을 따른다', async () => {
    const { wrapper } = await mountSearch({ member: true })

    expect(wrapper.find('form').classes()).toEqual(
      expect.arrayContaining(['rounded-full', 'focus-within:outline-2']),
    )
    expect(wrapper.find('select[aria-label="카테고리"]').exists()).toBe(false)
    expect(wrapper.find('input').attributes('placeholder')).toBe('개념 카드 검색')
    await wrapper.find('select[aria-label="검색 대상"]').setValue('posts')
    expect(wrapper.find('input').attributes('placeholder')).toBe('커뮤니티 검색')
  })

  it('UX-1 AU1_AC52 헤더 검색을 숨기는 화면은 개념 카드·커뮤니티 목록뿐이다 (상세·다른 화면은 보임)', () => {
    expect(hasOwnSearch('/concepts')).toBe(true)
    expect(hasOwnSearch('/community')).toBe(true)
    expect(hasOwnSearch('/concepts/1')).toBe(false)
    expect(hasOwnSearch('/community/3')).toBe(false)
    expect(hasOwnSearch('/dashboard')).toBe(false)
  })
})
