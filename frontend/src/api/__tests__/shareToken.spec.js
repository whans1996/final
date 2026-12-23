import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import {
  fetchAnalysis,
  fetchAnalysisConcepts,
  fetchAnalysisFile,
  fetchAnalysisFiles,
  fetchAnalysisFlows,
  fetchAnalysisStructure,
  resolveShareLink,
  updateVisibility,
} from '@/api/analyses'
import { saveShareToken, shareTokenFor } from '@/api/shareToken'

const TOKEN = 'q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz'

// 실제 요청을 보내지 않도록 adapter를 바꿔 요청 설정을 모은다
function captureRequests() {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push(config)
    return { data: {}, status: 200, statusText: 'OK', headers: {}, config }
  }
  return requests
}

const fullUrl = (config) => `${config.baseURL}${config.url}?${new URLSearchParams(config.params)}`

describe('비밀 링크 토큰 헤더 (WP-1 AC19)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    sessionStorage.clear()
  })

  afterEach(() => {
    sessionStorage.clear()
  })

  it('AC19 토큰을 둔 분석의 공개 GET 6개에만 X-Share-Token을 붙이고 주소·쿼리에는 넣지 않는다', async () => {
    saveShareToken(42, TOKEN)
    const requests = captureRequests()

    await fetchAnalysis(42)
    await fetchAnalysisFiles(42)
    await fetchAnalysisFiles(42, { selected: false })
    await fetchAnalysisFile(42, 7)
    await fetchAnalysisConcepts(42)
    await fetchAnalysisFlows(42)
    await fetchAnalysisStructure(42)

    expect(requests).toHaveLength(7)
    for (const config of requests) {
      expect(config.headers['X-Share-Token']).toBe(TOKEN)
      expect(fullUrl(config)).not.toContain(TOKEN)
    }
  })

  it('AC19 다른 분석·쓰기 요청에는 붙이지 않는다', async () => {
    saveShareToken(42, TOKEN)
    const requests = captureRequests()

    await fetchAnalysis(43)
    await updateVisibility(42, true)
    await http.get('/analyses')
    await http.get('/analyses/420')

    for (const config of requests) {
      expect(config.headers['X-Share-Token']).toBeUndefined()
      expect(fullUrl(config)).not.toContain(TOKEN)
    }
  })

  it('AC19 resolveShareLink는 토큰을 헤더로만 보내 current를 부른다', async () => {
    const requests = captureRequests()

    await resolveShareLink(TOKEN)

    expect(requests[0].url).toBe('/share-links/current')
    expect(requests[0].headers['X-Share-Token']).toBe(TOKEN)
    expect(fullUrl(requests[0])).not.toContain(TOKEN)
  })

  it('AC19 shareTokenFor는 GET이고 경로가 그 분석일 때만 토큰을 준다', () => {
    saveShareToken(42, TOKEN)
    expect(shareTokenFor({ method: 'get', url: '/analyses/42' })).toBe(TOKEN)
    expect(shareTokenFor({ method: 'get', url: '/analyses/42/files/7' })).toBe(TOKEN)
    expect(shareTokenFor({ method: 'post', url: '/analyses/42/flows' })).toBeNull()
    expect(shareTokenFor({ method: 'get', url: '/analyses/4200' })).toBeNull()
    expect(shareTokenFor({ method: 'get', url: '/posts/42' })).toBeNull()
  })
})
