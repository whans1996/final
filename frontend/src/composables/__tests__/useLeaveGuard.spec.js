import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h, nextTick, ref } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { LEAVE_DIALOG, useLeaveGuard } from '@/composables/useLeaveGuard'

// 쓰는 화면을 흉내 낸다: 입력이 있으면 dirty, 떠나기 확인은 ConfirmDialog
const Editor = defineComponent({
  props: {
    dirty: { type: Object, required: true },
    queryKeys: { type: Array, default: undefined },
  },
  setup(props) {
    const guard = useLeaveGuard(props.dirty, { queryKeys: props.queryKeys })
    return () =>
      h('div', [
        h('textarea', { id: 'draft' }),
        h(ConfirmDialog, {
          ...guard.dialog,
          open: guard.open.value,
          'onUpdate:open': (v) => (guard.open.value = v),
          onConfirm: guard.leave,
          onCancel: guard.stay,
        }),
      ])
  },
})

let wrapper
async function setup(initialDirty = true, queryKeys = undefined) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/write', component: { render: () => null } },
      { path: '/list', component: { render: () => null } },
    ],
  })
  await router.push('/write')
  const dirty = ref(initialDirty)
  wrapper = mount(Editor, {
    props: { dirty, queryKeys },
    global: { plugins: [router] },
    attachTo: document.body,
  })
  return { router, dirty }
}

const dialog = () => document.querySelector('[role="dialog"]')
const button = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

afterEach(() => {
  wrapper?.unmount()
  document.body.innerHTML = ''
})

// WP-12a AC16: 앱 안 이동
describe('useLeaveGuard 앱 안 이동 (WP-12a AC16)', () => {
  it('AC16 dirty면 "작성 중인 내용이 사라져요" 확인창이 뜨고, 머물기면 이동이 취소되어 화면이 그대로다', async () => {
    const { router } = await setup()
    document.getElementById('draft').value = '쓰던 글'
    const nav = router.push('/list')
    await flushPromises()
    await nextTick()
    expect(dialog().textContent).toContain(LEAVE_DIALOG.title)
    expect(document.activeElement).toBe(button('머물기')) // 머무는 쪽에 첫 포커스
    button('머물기').click()
    const failure = await nav
    expect(failure).toBeTruthy() // aborted (App.vue가 셸을 바꾸지 않는다)
    expect(router.currentRoute.value.path).toBe('/write')
    expect(document.getElementById('draft').value).toBe('쓰던 글')
    await flushPromises()
    expect(dialog()).toBeNull()
  })

  it('AC16 떠나기면 이동한다', async () => {
    const { router } = await setup()
    const nav = router.push('/list')
    await flushPromises()
    button('떠나기').click()
    expect(await nav).toBeUndefined()
    expect(router.currentRoute.value.path).toBe('/list')
  })

  it('AC16 dirty가 거짓이면 묻지 않고, 같은 경로의 쿼리만 바뀌면 묻지 않는다', async () => {
    const { router, dirty } = await setup()
    await router.push('/write?tab=preview')
    expect(dialog()).toBeNull()
    dirty.value = false
    await router.push('/list')
    expect(dialog()).toBeNull()
    expect(router.currentRoute.value.path).toBe('/list')
  })

  it('NU-3 queryKeys에 든 쿼리(탭)가 바뀌는 이동은 같은 경로여도 묻고, 다른 쿼리만 바뀌면 묻지 않는다 (Codex P2)', async () => {
    const { router } = await setup(true, ['tab'])
    await router.push('/write?page=2')
    expect(dialog()).toBeNull()
    router.push('/write?page=2&tab=plans')
    await flushPromises()
    expect(dialog()).not.toBeNull()
    button('머물기').click()
    await flushPromises()
    expect(router.currentRoute.value.query.tab).toBeUndefined()
  })

  it('리뷰15 초안이 여러 개여도 이동 하나에 한 번만 묻고, 다음 이동은 다시 묻는다', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: ['/write', '/list'].map((path) => ({ path, component: { render: () => null } })),
    })
    await router.push('/write')
    wrapper = mount(
      { render: () => [1, 2, 3].map((key) => h(Editor, { key, dirty: ref(true) })) },
      { global: { plugins: [router] }, attachTo: document.body },
    )

    const nav = router.push('/list')
    await flushPromises()
    expect(document.querySelectorAll('[role="dialog"]')).toHaveLength(1)
    button('떠나기').click()
    await flushPromises()
    expect(dialog()).toBeNull()
    expect(await nav).toBeUndefined()
    expect(router.currentRoute.value.path).toBe('/list')

    const back = router.push('/write')
    await flushPromises()
    expect(dialog()).not.toBeNull()
    button('머물기').click()
    expect(await back).toBeTruthy()
    expect(router.currentRoute.value.path).toBe('/list')
  })

  it('AC16 화면이 사라지면 가드가 해제된다', async () => {
    const { router } = await setup()
    wrapper.unmount()
    wrapper = null
    await router.push('/list')
    expect(router.currentRoute.value.path).toBe('/list')
  })
})

// WP-12a AC17: 새로고침·탭 닫기
describe('useLeaveGuard beforeunload (WP-12a AC17)', () => {
  const unload = () => {
    const event = new Event('beforeunload', { cancelable: true })
    window.dispatchEvent(event)
    return event
  }

  it('AC17 dirty면 beforeunload 기본 경고를 띄우고, 저장 성공 뒤(dirty 거짓)에는 띄우지 않는다', async () => {
    const { dirty } = await setup()
    expect(unload().defaultPrevented).toBe(true)
    dirty.value = false
    expect(unload().defaultPrevented).toBe(false)
  })

  it('AC17 화면이 사라지면 beforeunload도 해제된다', async () => {
    await setup()
    wrapper.unmount()
    wrapper = null
    expect(unload().defaultPrevented).toBe(false)
  })
})
