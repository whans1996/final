import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import { fetchRecommendations } from '@/api/recommendations'

// API 계약(docs/specs/F-16-recommendation.md 3절)과 URL·메서드·쿼리 이름이 같은지 확인한다
function capture(data = {}, status = 200) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('api/recommendations (F-16)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC1 fetchRecommendations는 size 없이 GET /api/recommendations', async () => {
    const body = { items: [] }
    const calls = capture(body)

    await expect(fetchRecommendations()).resolves.toEqual(body)

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/recommendations')
    expect(calls[0].params).toBeUndefined()
  })

  it('AC3 size를 주면 쿼리로 보낸다', async () => {
    const calls = capture({ items: [] })

    await fetchRecommendations({ size: 3 })

    expect(calls[0].params).toEqual({ size: 3 })
  })

  it('WP-4 AC5 서버 마감(25초)보다 길고 35초 이하로 기다린다 (360초 대기를 없앴다)', async () => {
    const calls = capture({ items: [], aiPending: false })

    await fetchRecommendations()

    // 서버는 마감이 지나면 규칙 이유와 aiPending으로 먼저 답한다 (WP-4 AC1). 기본 15초에 끊으면 그 응답 대신 에러가 된다
    expect(calls[0].timeout).toBeGreaterThan(25_000)
    expect(calls[0].timeout).toBeLessThanOrEqual(35_000)
  })
})
