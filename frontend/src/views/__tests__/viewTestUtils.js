import { defineComponent, h } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { RouterView, createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'

/**
 * 라우터(메모리 히스토리)와 Pinia를 붙여 화면을 띄운다.
 * `beforeNavigate`는 화면을 띄우기 전에 부른다 (예: 로그인 세션을 넣어 mount 시점에 로그인 상태로 시작).
 * `attachTo`는 포커스·키보드 이동을 보는 테스트가 document에 붙일 때 쓴다.
 * 이 라우터에는 인증 가드가 없으므로 가드 동작은 `authGuard`를 직접 테스트한다.
 */
export async function mountAt(component, path, { beforeNavigate, attachTo } = {}) {
  if (component === RouterViewHost) await preloadChildRoutes()
  const pinia = createPinia()
  setActivePinia(pinia)
  beforeNavigate?.()
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(path)
  await router.isReady()
  const wrapper = mount(component, { global: { plugins: [pinia, router] }, attachTo })
  return { wrapper, router }
}

export async function fill(wrapper, values) {
  for (const [name, value] of Object.entries(values)) {
    await wrapper.find(`input[name="${name}"]`).setValue(value)
  }
}

export async function submit(wrapper) {
  await wrapper.find('form').trigger('submit')
  await flushPromises()
}

export function apiError(status, data) {
  return Object.assign(new Error(`status ${status}`), { response: { status, data } })
}

/** axios가 취소된 요청에 던지는 에러 모양 (V-4) */
export function canceledError() {
  return Object.assign(new Error('canceled'), { name: 'CanceledError', code: 'ERR_CANCELED' })
}

/**
 * api mock 구현: 응답하지 않고 기다리다가 두 번째 인자의 signal이 취소되면 canceledError로 reject한다 (V-4 AC4).
 * `fetchX.mockImplementationOnce(untilAborted)`
 */
export function untilAborted(_query, { signal } = {}) {
  return new Promise((_, reject) => {
    signal?.addEventListener('abort', () => reject(canceledError()))
  })
}

/** 테스트가 원하는 때에 끝내는 promise (V-4 AC6·AC7) */
export function deferred() {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

/**
 * 앱의 맨 바깥 RouterView 자리 (FR-1a). 자식 route가 있는 화면(분석 방)은 부모 화면을 직접 마운트하면
 * 안쪽 RouterView가 부모를 한 번 더 그리므로 이 호스트로 띄운다: `mountAt(RouterViewHost, '/analyses/42')`
 */
export const RouterViewHost = defineComponent({
  name: 'RouterViewHost',
  setup: () => () => h(RouterView),
})

// 자식 route(분석 방)의 화면을 미리 불러 둔다. 클릭 뒤 방을 옮길 때 지연 import를 기다리지 않고 flushPromises 한 번에 그려지게
let preloaded = false
async function preloadChildRoutes() {
  if (preloaded) return
  preloaded = true
  for (const route of routes) {
    for (const child of route.children ?? []) {
      if (
        typeof child.component === 'function' &&
        !child.component.render &&
        !child.component.setup
      ) {
        const mod = await child.component()
        child.component = mod.default ?? mod
      }
    }
  }
}
