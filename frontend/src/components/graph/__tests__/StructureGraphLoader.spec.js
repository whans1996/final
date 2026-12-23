import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, h } from 'vue'
import { flushPromises, mount } from '@vue/test-utils'
import StructureGraphLoader from '@/components/graph/StructureGraphLoader.vue'

// 그래프 청크는 loader prop으로 바꿔 끼운다. 테스트마다 새 loader라 순서에 기대지 않는다
const STRUCTURE = { nodes: [], edges: [{ from: 1, to: 2, type: 'IMPORT', line: 1 }] }

function graphModule({ fail = false } = {}) {
  return {
    __esModule: true,
    default: defineComponent({
      name: 'StructureGraph',
      props: { structure: Object, openableFileIds: Array },
      emits: ['open-file'],
      setup(props, { emit }) {
        if (fail) throw new Error('그리기 실패')
        return () =>
          h(
            'div',
            {
              'data-role': 'structure-graph',
              'data-openable': JSON.stringify(props.openableFileIds ?? null),
              onClick: () => emit('open-file', 7),
            },
            String(props.structure.edges.length),
          )
      },
    }),
  }
}

function deferred() {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

function mountLoader(loader, props = {}) {
  return mount(StructureGraphLoader, {
    props: { structure: STRUCTURE, loader, ...props },
    attachTo: document.body,
  })
}

let consoleError
beforeEach(() => {
  consoleError = vi.spyOn(console, 'error').mockImplementation(() => {})
})
afterEach(() => {
  consoleError.mockRestore()
})

describe('StructureGraphLoader (U-1b)', () => {
  it('AC14 청크를 불러오는 동안 "그래프를 준비하는 중…"(status)을 보이고, 다 오면 그래프에 구조를 넘긴다', async () => {
    const chunk = deferred()
    const loader = vi.fn(() => chunk.promise)
    const w = mountLoader(loader)
    await flushPromises()

    const pending = w.find('[data-message="graph-loading"]')
    expect(pending.attributes('role')).toBe('status')
    expect(pending.text()).toBe('그래프를 준비하는 중…')
    expect(loader).toHaveBeenCalledTimes(1)

    chunk.resolve(graphModule())
    await vi.waitFor(() => expect(w.find('[data-role="structure-graph"]').exists()).toBe(true))
    expect(w.find('[data-message="graph-loading"]').exists()).toBe(false)
    expect(w.find('[data-role="structure-graph"]').text()).toBe('1')
    w.unmount()
  })

  it('AC15 청크 불러오기가 실패하면 안내와 다시 시도를 보이고, 다시 시도하면 청크를 다시 불러 그린다', async () => {
    const loader = vi
      .fn()
      .mockRejectedValueOnce(new Error('청크 실패'))
      .mockResolvedValueOnce(graphModule())
    const w = mountLoader(loader)

    await vi.waitFor(() => expect(w.find('[data-message="graph-failed"]').exists()).toBe(true))
    expect(w.find('[data-message="graph-failed"]').text()).toContain('그래프를 그리지 못했어요.')
    expect(consoleError).toHaveBeenCalledWith(expect.objectContaining({ message: '청크 실패' }))

    await w.find('[data-action="retry-graph"]').trigger('click')
    await vi.waitFor(() => expect(w.find('[data-role="structure-graph"]').exists()).toBe(true))
    expect(loader).toHaveBeenCalledTimes(2)
    expect(w.find('[data-message="graph-failed"]').exists()).toBe(false)
    // 사라진 다시 시도 버튼 대신 그래프 자리로 포커스를 옮긴다
    expect(document.activeElement).toBe(w.find('[data-role="graph-loader"]').element)
    w.unmount()
  })

  it('AC15 그리기 중 오류도 안내와 다시 시도로 받고 로그를 남긴다', async () => {
    const loader = vi
      .fn()
      .mockResolvedValueOnce(graphModule({ fail: true }))
      .mockResolvedValueOnce(graphModule())
    const w = mountLoader(loader)

    await vi.waitFor(() => expect(w.find('[data-message="graph-failed"]').exists()).toBe(true))
    expect(w.find('[data-role="structure-graph"]').exists()).toBe(false)
    expect(consoleError).toHaveBeenCalledWith(expect.objectContaining({ message: '그리기 실패' }))

    await w.find('[data-action="retry-graph"]').trigger('click')
    await vi.waitFor(() => expect(w.find('[data-role="structure-graph"]').exists()).toBe(true))
    w.unmount()
  })

  it('LP-1 AC9 openableFileIds를 그래프에 넘기고 그래프의 open-file을 그대로 낸다', async () => {
    const w = mountLoader(() => Promise.resolve(graphModule()), { openableFileIds: [3, 7] })
    await flushPromises()

    const graph = w.get('[data-role="structure-graph"]')
    expect(graph.attributes('data-openable')).toBe('[3,7]')
    await graph.trigger('click')
    expect(w.emitted('open-file')).toEqual([[7]])
  })
})
