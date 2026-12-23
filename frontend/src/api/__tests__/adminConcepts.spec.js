import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import { fetchAdminConcepts, syncNcsUnits } from '@/api/adminConcepts'

function capture(data = {}, status = 200) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('api/adminConcepts signal (V-4)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC3 fetchAdminConcepts는 두 번째 인자의 signal을 요청 설정에 싣고, 없으면 지금과 같은 요청을 보낸다', async () => {
    const calls = capture({ items: [], page: 1, size: 20, total: 0 })
    const controller = new AbortController()

    await fetchAdminConcepts({ status: 'DRAFT', keyword: '' }, { signal: controller.signal })
    await fetchAdminConcepts({ status: 'DRAFT', keyword: '' })

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/admin/concepts')
    expect(calls[0].signal).toBe(controller.signal)
    expect(calls[0].params).toEqual({ status: 'DRAFT' })
    expect(calls[1].signal).toBeUndefined()
    expect(calls[1].params).toEqual({ status: 'DRAFT' })
  })
})

describe('api/adminConcepts NCS 동기화 (K-2a AC10·AC17)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC17 syncNcsUnits는 POST /api/admin/ncs-units/sync이고 결과 수를 돌려준다', async () => {
    const result = { fetched: 91, created: 0, updated: 2, unchanged: 89 }
    const calls = capture(result)

    await expect(syncNcsUnits()).resolves.toEqual(result)

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/admin/ncs-units/sync')
    // 서버가 약 16쪽(9MB)을 차례로 받으므로 기본 15초보다 길게 기다린다 (reviewer)
    expect(calls[0].timeout).toBe(120_000)
  })
})
