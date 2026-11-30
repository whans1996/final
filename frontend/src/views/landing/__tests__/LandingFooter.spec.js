import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import LandingFooter from '../LandingFooter.vue'

describe('LandingFooter', () => {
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
})
