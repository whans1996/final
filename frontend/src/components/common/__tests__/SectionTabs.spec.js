import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import SectionTabs from '@/components/common/SectionTabs.vue'

const Blank = { template: '<div />' }
const paths = [
  '/analyses',
  '/analyses/new',
  '/analyses/:id',
  '/projects',
  '/samples',
  '/teams',
  '/concepts',
  '/community',
  '/showcase',
  '/feed',
  '/challenges',
  '/news',
]

async function mountTabs(section, path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: paths.map((p) => ({ path: p, component: Blank })),
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(SectionTabs, { props: { section }, global: { plugins: [router] } })
  await flushPromises()
  return { wrapper, router }
}

const tabs = (wrapper) => wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])
const current = (wrapper) => wrapper.findAll('a[aria-current="page"]').map((a) => a.text())

describe('SectionTabs (NU-3 AC8)', () => {
  it('AC8 내 프로젝트 묶음 탭 줄은 nav[data-section-tabs]의 링크 "전체 분석·분석 요청·저장소별 버전·팀·개념 카드·샘플"이다 (UX-16 AC19)', async () => {
    const { wrapper } = await mountTabs('projects', '/projects')
    const nav = wrapper.get('nav[data-section-tabs="projects"]')

    expect(nav.attributes('aria-label')).toBe('내 프로젝트 화면')
    expect(tabs(wrapper)).toEqual([
      ['전체 분석', '/analyses'],
      ['분석 요청', '/analyses/new'],
      ['저장소별 버전', '/projects'],
      ['팀', '/teams'],
      ['개념 카드', '/concepts'],
      ['샘플', '/samples'],
    ])
    expect(current(wrapper)).toEqual(['저장소별 버전'])
  })

  it('AC8 커뮤니티 묶음 탭 줄은 "글·공개 분석·소식·챌린지"이고 지금 화면만 aria-current다', async () => {
    const { wrapper } = await mountTabs('community', '/challenges')

    expect(tabs(wrapper)).toEqual([
      ['글', '/community'],
      ['공개 분석', '/showcase'],
      ['소식', '/feed'],
      ['챌린지', '/challenges'],
      ['개발 뉴스', '/news'],
    ])
    expect(current(wrapper)).toEqual(['챌린지'])
    expect(wrapper.get('a[aria-current="page"]').classes()).toEqual(
      expect.arrayContaining(['font-bold', 'bg-text']),
    )
  })

  it('AC8 탭이 아닌 묶음 화면(하위 경로)은 줄만 보이고 지금 탭이 없다 (분석 상세를 전체 분석으로 보지 않는다)', async () => {
    const { wrapper } = await mountTabs('projects', '/analyses/12')
    expect(wrapper.find('nav[data-section-tabs]').exists()).toBe(true)
    expect(current(wrapper)).toEqual([])
  })

  it('AC8 탭을 누르면 그 화면으로 옮겨 간다', async () => {
    const { wrapper, router } = await mountTabs('projects', '/analyses')
    await wrapper.findAll('a').at(-1).trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/samples')
  })

  it('AC8 모르는 묶음이면 아무것도 그리지 않는다', async () => {
    const { wrapper } = await mountTabs('nope', '/analyses')
    expect(wrapper.find('nav').exists()).toBe(false)
  })
})
