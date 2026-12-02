import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import { fetchNcsUnit, fetchNcsUnits } from '@/api/ncsUnits'

// API 계약(docs/specs/K-2a-ncs-catalog.md 3절)과 URL·파라미터 이름이 같은지 확인한다
const originalAdapter = http.defaults.adapter

function capture(data = {}) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status: 200, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('api/ncsUnits (K-2a AC5·AC6)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  afterEach(() => {
    http.defaults.adapter = originalAdapter
  })

  it('AC5 fetchNcsUnits는 GET /api/ncs-units이고 subClass가 있을 때만 쿼리로 보낸다', async () => {
    const units = [{ code: '2001020211_23v6', name: '서버프로그램 구현' }]
    const calls = capture(units)

    await expect(fetchNcsUnits()).resolves.toEqual(units)
    await fetchNcsUnits({ subClass: 'DB엔지니어링' })

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/ncs-units')
    expect(calls[0].params).toEqual({})
    expect(calls[1].params).toEqual({ subClass: 'DB엔지니어링' })
  })

  it('AC6 fetchNcsUnit은 GET /api/ncs-units/{code}', async () => {
    const calls = capture({ code: '2001020211_23v6' })

    await fetchNcsUnit('2001020211_23v6')

    expect(calls[0].url).toBe('/ncs-units/2001020211_23v6')
  })
})
