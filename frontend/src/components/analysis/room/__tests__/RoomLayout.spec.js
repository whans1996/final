import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import RoomLayout from '@/components/analysis/room/RoomLayout.vue'

const CodeQaPanel = {
  name: 'CodeQaPanel',
  props: ['conversationId'],
  emits: ['select-file'],
  template: '<textarea />',
}

async function render(narrow) {
  vi.stubGlobal('matchMedia', (query) => ({
    matches: narrow && query.includes('max-width'),
    addEventListener: () => {},
    removeEventListener: () => {},
  }))
  const page = { template: '<div />' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: page },
      { path: '/analyses/:id/map', name: 'analysis-map', component: page },
    ],
  })
  await router.push('/analyses/42?drawer=ask&conversation=70')
  const wrapper = mount(RoomLayout, {
    props: { analysisId: 42, canAsk: true, mine: true },
    global: {
      plugins: [router],
      stubs: { CodeQaPanel, JourneyRail: true, DrawerConceptCard: true },
    },
  })
  await flushPromises()
  wrapper.getComponent({ name: 'CodeQaPanel' }).vm.$emit('select-file', 9, '41-55')
  await flushPromises()
  return { wrapper, router }
}

describe('RoomLayout 답의 근거 열기 (UX-17 AC36)', () => {
  beforeEach(() => vi.restoreAllMocks())
  afterEach(() => vi.unstubAllGlobals())

  it('UX-17 AC36 640px 미만이면 서랍을 닫고 그 파일 줄을 보이며, 뒤로 가면 보던 대화로 돌아온다', async () => {
    const { wrapper, router } = await render(true)
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '9', lines: '41-55' })
    expect(wrapper.get('[data-role="side-drawer"]').attributes('style')).toContain('display: none')

    router.back()
    await flushPromises()
    await vi.waitFor(() =>
      expect(router.currentRoute.value.query).toEqual({ drawer: 'ask', conversation: '70' }),
    )
  })

  it('UX-17 AC36 닫힌 서랍을 다시 열면 보던 대화를 연다', async () => {
    const { wrapper, router } = await render(true)
    wrapper.vm.open()
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ drawer: 'ask', conversation: '70' })
  })

  it('UX-17 AC36 640px 이상이면 서랍을 연 채 파일 줄을 보인다', async () => {
    const { router } = await render(false)
    expect(router.currentRoute.value.query).toMatchObject({
      file: '9',
      lines: '41-55',
      drawer: 'ask',
      conversation: '70',
    })
  })
})
