import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h, ref } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { openLink, screenKey } from '@/composables/useOpenLink'
import { useLeaveGuard } from '@/composables/useLeaveGuard'

const Blank = { template: '<div />' }

async function makeRouter(path) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: Blank }],
  })
  await router.push(path)
  return router
}

describe('openLink 알림 링크 열기 (UX-17 AC39)', () => {
  let before
  beforeEach(() => {
    before = screenKey.value
    vi.restoreAllMocks()
  })

  it('UX-17 AC39 다른 화면이면 그냥 이동한다', async () => {
    const router = await makeRouter('/dashboard')
    await openLink(router, '/community/12')
    expect(router.currentRoute.value.path).toBe('/community/12')
    expect(screenKey.value).toBe(before)
  })

  it('UX-17 AC39 보고 있는 화면의 알림이면 화면을 새로 그린다 (해시만 달라도)', async () => {
    const router = await makeRouter('/community/12')
    await openLink(router, '/community/12')
    expect(screenKey.value).toBe(before + 1)

    await openLink(router, '/community/12#comment-5')
    expect(router.currentRoute.value.hash).toBe('#comment-5')
    expect(screenKey.value).toBe(before + 2)
  })

  it('UX-17 AC39 쓰던 글이 있으면 먼저 묻고, 머물면 그대로 둔다', async () => {
    const router = await makeRouter('/community/12')
    const dirty = ref(true)
    const Editor = defineComponent({
      setup() {
        useLeaveGuard(dirty)
        return () => h('div')
      },
    })
    const wrapper = mount(Editor, { global: { plugins: [router] } })
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)

    await openLink(router, '/community/12')
    expect(confirm).toHaveBeenCalledTimes(1)
    expect(screenKey.value).toBe(before)

    confirm.mockReturnValue(true)
    await openLink(router, '/community/12')
    expect(screenKey.value).toBe(before + 1)

    wrapper.unmount()
    confirm.mockClear()
    await openLink(router, '/community/12')
    await flushPromises()
    expect(confirm).not.toHaveBeenCalled()
  })
})
