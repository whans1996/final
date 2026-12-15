import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AppBottomTabs from '@/components/shell/AppBottomTabs.vue'
import { withoutTabs } from '@/components/shell/bottomTabs'

const Blank = { template: '<div />' }
const paths = ['/dashboard', '/analyses', '/analyses/:id', '/review', '/review-plans', '/concepts']

async function mountTabs(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: paths.map((p) => ({ path: p, component: Blank })),
  })
  router.push(path)
  await router.isReady()
  const wrapper = mount(AppBottomTabs, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('AppBottomTabs (F-29b AC5)', () => {
  it('AC5 하단 탭 5칸: 대시보드·분석(내 분석)·복습·카드 링크와 더보기 버튼', async () => {
    const wrapper = await mountTabs('/dashboard')

    expect(wrapper.find('nav').attributes('aria-label')).toBe('하단 탭')
    expect(wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['대시보드', '/dashboard'],
      ['분석', '/analyses'],
      ['복습', '/review'],
      ['카드', '/concepts'],
    ])
    expect(wrapper.find('button').text()).toBe('더보기')
  })

  it('AC5 하위 경로도 해당 탭이 활성이고, 더보기를 누르면 more를 내보낸다', async () => {
    const wrapper = await mountTabs('/analyses/12')

    expect(wrapper.find('a[aria-current="page"]').text()).toBe('분석')
    await wrapper.find('button').trigger('click')
    expect(wrapper.emitted('more')).toHaveLength(1)
  })

  it('AC5 드로어 메뉴는 하단 탭 경로를 뺀 나머지이고 빈 그룹은 빠진다', () => {
    const groups = [
      { key: 'dashboard', label: '대시보드', items: [{ label: '대시보드', to: '/dashboard' }] },
      {
        key: 'learn',
        label: '학습',
        items: [
          { label: '개념 카드', to: '/concepts' },
          { label: '분석 요청', to: '/analyses/new' },
          { label: '내 분석', to: '/analyses' },
        ],
      },
    ]

    expect(withoutTabs(groups)).toEqual([
      { key: 'learn', label: '학습', items: [{ label: '분석 요청', to: '/analyses/new' }] },
    ])
  })
})

// NU-1c 물음길 앱 셸 (Q-Rules 06): 지금 탭은 위쪽 evidence 막대, 터치 목표 44px 이상
describe('AppBottomTabs (NU-1c AC-C3)', () => {
  it('NU1c AC-C3 지금 탭은 aria-current + 위쪽 evidence 막대 + 굵은 글자다', async () => {
    const wrapper = await mountTabs('/review')
    const active = wrapper.find('a[aria-current="page"]')

    expect(active.text()).toBe('복습')
    expect(active.classes()).toEqual(
      expect.arrayContaining([
        'aria-[current=page]:before:bg-evidence',
        'font-bold',
        'text-evidence',
      ]),
    )
    expect(wrapper.findAll('a').filter((a) => a.classes().includes('font-bold'))).toHaveLength(1)
  })

  it('NU1c AC-C3 탭 5칸 모두 터치 목표가 44px 이상(min-h-11)이다', async () => {
    const wrapper = await mountTabs('/dashboard')
    const cells = [...wrapper.findAll('a'), wrapper.find('button')]

    expect(cells).toHaveLength(5)
    for (const c of cells) expect(c.classes()).toContain('min-h-11')
  })
})
