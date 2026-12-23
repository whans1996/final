import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import ShellTabs from '@/components/shell/ShellTabs.vue'

const Blank = { template: '<div />' }
const items = [
  { label: '오늘 복습', to: '/review' },
  { label: '오답 노트', to: '/review?tab=wrong', attrs: { 'data-room': 'WRONG' } },
]

async function mountTabs(active) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/review', component: Blank }],
  })
  router.push('/review')
  await router.isReady()
  const wrapper = mount(ShellTabs, {
    props: { items, active, label: '복습 화면' },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

describe('ShellTabs (UX-18 헤더 아래 탭 줄)', () => {
  it('이름 붙은 nav에 items 순서대로 링크를 그리고 attrs를 넘긴다', async () => {
    const wrapper = await mountTabs(0)
    expect(wrapper.get('nav').attributes('aria-label')).toBe('복습 화면')
    expect(wrapper.findAll('a').map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['오늘 복습', '/review'],
      ['오답 노트', '/review?tab=wrong'],
    ])
    expect(wrapper.findAll('a')[1].attributes('data-room')).toBe('WRONG')
    for (const a of wrapper.findAll('a'))
      expect(a.classes()).toEqual(expect.arrayContaining(['min-h-12', 'lane-mark']))
  })

  it('지금 탭(active)만 aria-current="page"이고, -1이면 없다', async () => {
    const wrapper = await mountTabs(1)
    expect(wrapper.findAll('a[aria-current="page"]').map((a) => a.text())).toEqual(['오답 노트'])
    await wrapper.setProps({ active: -1 })
    expect(wrapper.find('a[aria-current="page"]').exists()).toBe(false)
  })
})
