import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import LandingFooter from '../LandingFooter.vue'

async function mountFooter() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  await router.push('/')
  await router.isReady()
  const wrapper = mount(LandingFooter, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('LandingFooter', () => {
  it('WP-12b AC21 바닥 메뉴에 "도움말"(/help) 링크가 있다', async () => {
    const wrapper = await mountFooter()
    const link = wrapper.find('nav[aria-label="바닥 메뉴"] a[href="/help"]')
    expect(link.exists()).toBe(true)
    expect(link.text()).toBe('도움말')
  })

  it('#291 바닥 메뉴에 "참고 문서와 라이선스"(/licenses) 링크가 있다', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
    })
    await router.push('/')
    await router.isReady()
    const wrapper = mount(LandingFooter, { global: { plugins: [router] } })
    await flushPromises()

    const link = wrapper.find('nav[aria-label="바닥 메뉴"] a[href="/licenses"]')
    expect(link.exists()).toBe(true)
    expect(link.text()).toBe('참고 문서와 라이선스')
  })

  it('WP-13b AC6 바닥 메뉴에 "이용 안내·개인정보 처리 방침"(/terms) 링크가 있다', async () => {
    const wrapper = await mountFooter()
    const link = wrapper.find('nav[aria-label="바닥 메뉴"] a[href="/terms"]')
    expect(link.exists()).toBe(true)
    expect(link.text()).toBe('이용 안내·개인정보 처리 방침')
  })
})
