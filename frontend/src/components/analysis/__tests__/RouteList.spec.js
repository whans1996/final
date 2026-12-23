// AX-1 AC24·AC25 "모든 요청 경로" 목록. 데이터는 테스트 안에서 만든 가짜 할 일 앱이다 (eval 데이터 금지).
import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import RouteList from '@/components/analysis/RouteList.vue'
import * as analysesApi from '@/api/analyses'

vi.mock('@/api/analyses')

function step(partial) {
  return {
    order: 1,
    layer: 'controller',
    fileId: 101,
    path: 'backend/src/main/java/com/example/todo/web/TodoController.java',
    symbol: 'create',
    startLine: 16,
    endLine: 19,
    sentence: '`create()`가 본문을 검증하고 서비스로 넘깁니다.',
    grounded: true,
    ...partial,
  }
}

const post = {
  method: 'POST',
  path: '/api/todos',
  grounded: false,
  steps: [
    step({
      order: 1,
      layer: 'js',
      fileId: 10,
      path: 'frontend/src/api/todo.js',
      symbol: 'addTodo',
      startLine: 3,
      endLine: 5,
      sentence: '`addTodo()`가 제목을 보냅니다.',
    }),
    step({ order: 2 }),
    step({
      order: 3,
      layer: 'service',
      fileId: 102,
      path: 'backend/src/main/java/com/example/todo/service/TodoService.java',
      sentence: '`GhostValidator`가 검사합니다.',
      grounded: false,
    }),
  ],
}
const one = {
  method: 'GET',
  path: '/api/todos/{id}',
  grounded: true,
  steps: [step({ order: 1, symbol: 'one', startLine: 21, endLine: 24, sentence: null })],
}

function mountList(response, props = {}) {
  analysesApi.fetchRoutes.mockResolvedValue(response)
  return mount(RouteList, { props: { analysisId: 42, ...props } })
}

afterEach(() => {
  vi.resetAllMocks()
  vi.useRealTimers()
})

describe('RouteList (AX-1 AC24·AC25)', () => {
  it('AC24 엔드포인트별로 단계 문장과 근거 줄을 순서대로 보인다', async () => {
    const wrapper = mountList({ status: 'DONE', routes: [post, one] })
    await flushPromises()

    expect(analysesApi.fetchRoutes).toHaveBeenCalledWith(42)
    const rows = wrapper.findAll('[data-route]')
    expect(rows.map((r) => r.attributes('data-route'))).toEqual([
      'POST /api/todos',
      'GET /api/todos/{id}',
    ])
    const steps = rows[0].findAll('[data-route-step]')
    expect(steps).toHaveLength(3)
    expect(steps[0].text()).toContain('addTodo()')
    expect(steps[0].text()).toContain('제목을 보냅니다')
    expect(steps[0].find('[data-role="lines"]').text()).toBe('L3-5')
    // 단계 문장이 없으면(단계 1개) 파일·메서드만 보인다
    expect(rows[1].find('[data-route-step]').text()).toContain('one')
  })

  it('AC24 근거 줄을 누르면 파일 탭의 그 줄로 가게 select-file을 낸다', async () => {
    const wrapper = mountList({ status: 'DONE', routes: [post] })
    await flushPromises()

    await wrapper.findAll('[data-action="open-lines"]')[1].trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[101, '16-19']])
  })

  it('AC24 이름을 코드에서 찾지 못한 단계와 경로에는 추정 배지를 단다', async () => {
    const wrapper = mountList({ status: 'DONE', routes: [post, one] })
    await flushPromises()

    const rows = wrapper.findAll('[data-route]')
    expect(rows[0].find('[data-badge="estimated"]').exists()).toBe(true)
    expect(rows[0].findAll('[data-route-step]')[2].text()).toContain('추정')
    expect(rows[1].find('[data-badge="estimated"]').exists()).toBe(false)
  })

  it('AC24 주인은 목록에서 "자세한 흐름 만들기"로 이어 가고, 남의 분석은 버튼이 없다', async () => {
    const wrapper = mountList({ status: 'DONE', routes: [post] })
    await flushPromises()

    await wrapper.find('[data-action="make-flow"]').trigger('click')
    expect(wrapper.emitted('make-flow')).toEqual([[{ method: 'POST', path: '/api/todos' }]])

    const readonly = mountList({ status: 'DONE', routes: [post] }, { readonly: true })
    await flushPromises()
    expect(readonly.find('[data-action="make-flow"]').exists()).toBe(false)
  })

  it('AC25 찾은 API가 없으면 빈 상태 문구를 보인다', async () => {
    const wrapper = mountList({ status: 'SKIPPED', routes: [] })
    await flushPromises()

    expect(wrapper.find('[data-message="no-routes"]').text()).toContain('찾은 API 요청이 없어요')
  })

  it('끈 분석이면 켜야 볼 수 있다고 알리고, 만드는 중이면 끝날 때까지 다시 불러온다', async () => {
    const off = mountList({ status: 'OFF', routes: [] })
    await flushPromises()
    expect(off.find('[data-message="off"]').exists()).toBe(true)

    vi.useFakeTimers()
    analysesApi.fetchRoutes
      .mockResolvedValueOnce({ status: 'RUNNING', routes: [] })
      .mockResolvedValueOnce({ status: 'DONE', routes: [one] })
    const wrapper = mount(RouteList, { props: { analysisId: 42 } })
    await flushPromises()
    expect(wrapper.find('[data-message="pending"]').exists()).toBe(true)

    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()
    expect(wrapper.findAll('[data-route]')).toHaveLength(1)
    expect(analysesApi.fetchRoutes).toHaveBeenCalledTimes(3)
  })

  it('AS-1 AC4·AC6 엔티티의 테이블은 코드에 적힌 이름만 보이고, 서버 함수를 화면이라고 하지 않는다', async () => {
    const wrapper = mountList({
      status: 'DONE',
      routes: [
        {
          ...one,
          steps: [
            step({ order: 1, layer: 'server', symbol: 'listPosts' }),
            step({ order: 2, layer: 'domain', symbol: null, table: { name: 'posts' } }),
            step({ order: 3, layer: 'domain', symbol: null, table: { name: null } }),
          ],
        },
      ],
    })
    await flushPromises()

    const steps = wrapper.findAll('[data-route-step]').map((s) => s.text().replace(/\s+/g, ' '))
    expect(steps[0]).toContain('1. 서버 함수')
    expect(steps[0]).not.toContain('테이블')
    expect(steps[1]).toContain('2. 데이터 모양')
    expect(steps[1]).toContain('테이블 posts · 코드에 적힌 이름')
    expect(steps[2]).toContain('테이블 이름은 코드에서 확인하지 못했어요')
  })

  it('불러오지 못하면 오류와 다시 시도 버튼을 보인다', async () => {
    analysesApi.fetchRoutes.mockRejectedValue(new Error('network'))
    const wrapper = mount(RouteList, { props: { analysisId: 42 } })
    await flushPromises()

    expect(wrapper.find('[role="alert"]').exists()).toBe(true)
    analysesApi.fetchRoutes.mockResolvedValue({ status: 'DONE', routes: [one] })
    await wrapper.find('[data-action="retry-routes"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-route]')).toHaveLength(1)
  })

  it('리뷰14 만드는 중 조회가 실패해도 이어서 조회하고, 5번 이어서 실패하면 멈춰 다시 시도를 보인다', async () => {
    vi.useFakeTimers()
    try {
      analysesApi.fetchRoutes.mockReset()
      analysesApi.fetchRoutes
        .mockResolvedValueOnce({ status: 'RUNNING', routes: [one] })
        .mockRejectedValueOnce(new Error('network'))
        .mockResolvedValueOnce({ status: 'RUNNING', routes: [one] })
        .mockRejectedValue(new Error('network'))
      const wrapper = mount(RouteList, { props: { analysisId: 42 } })
      await vi.advanceTimersByTimeAsync(6000)
      expect(analysesApi.fetchRoutes).toHaveBeenCalledTimes(3)
      expect(wrapper.find('[role="alert"]').exists()).toBe(false)
      await vi.advanceTimersByTimeAsync(30_000)
      expect(analysesApi.fetchRoutes).toHaveBeenCalledTimes(8)
      expect(wrapper.find('[data-action="retry-routes"]').exists()).toBe(true)
      wrapper.unmount()
    } finally {
      vi.useRealTimers()
    }
  })
})
