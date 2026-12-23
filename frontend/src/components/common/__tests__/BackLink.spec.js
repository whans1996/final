import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import BackLink from '@/components/common/BackLink.vue'

const router = () =>
  createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<p />' } }],
  })

// UX-5: 화면 맨 위 뒤로 링크는 모양 하나 (흐린 굵은 글자 + 꺾쇠 아이콘, 누름 높이 44px)
describe('BackLink (UX-5)', () => {
  it('UX-5 to가 있으면 링크이고 꺾쇠 아이콘(장식) + 글, 흐린 글자·44px 높이다', async () => {
    const r = router()
    const w = mount(BackLink, {
      props: { to: '/teams' },
      slots: { default: '내 팀' },
      attrs: { 'data-action': 'back-to-list' },
      global: { plugins: [r] },
    })
    await flushPromises()
    const a = w.get('a')

    expect(a.attributes('href')).toBe('/teams')
    expect(a.text()).toBe('내 팀')
    expect(a.attributes('data-action')).toBe('back-to-list')
    expect(a.get('svg').attributes('aria-hidden')).toBe('true')
    expect(a.classes()).toEqual(
      expect.arrayContaining(['min-h-11', 'text-text-muted', 'font-semibold', 'no-underline']),
    )
  })

  it('UX-5 to가 없으면 같은 모양의 버튼이고 누르면 click을 낸다', async () => {
    const w = mount(BackLink, { slots: { default: '돌아가기' } })
    const button = w.get('button[type="button"]')

    await button.trigger('click')
    expect(w.emitted('click')).toHaveLength(1)
    expect(button.classes()).toContain('text-text-muted')
  })
})
