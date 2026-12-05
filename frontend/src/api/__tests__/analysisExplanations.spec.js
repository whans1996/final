import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import { reportExplanation, saveExplanationNote } from '@/api/analysisExplanations'
import { saveShareToken } from '@/api/shareToken'

const TOKEN = 'q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz'
const KEY = { level: 'JUNIOR', targetType: 'FILE', targetId: 7, field: 'summary' }

function captureRequests() {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push(config)
    return {
      data: { reason: 'LEVEL_MISMATCH' },
      status: 200,
      statusText: 'OK',
      headers: {},
      config,
    }
  }
  return requests
}

describe('설명 신고와 비밀 링크 토큰 (WP-6 AC18, PR② Codex)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    sessionStorage.clear()
  })

  afterEach(() => {
    sessionStorage.clear()
  })

  it('AC18 비밀 링크로 본 분석에 신고하면 그 분석의 토큰을 X-Share-Token 헤더로만 보낸다', async () => {
    saveShareToken(42, TOKEN)
    const requests = captureRequests()

    await reportExplanation(42, { ...KEY, reason: 'LEVEL_MISMATCH' })

    expect(requests[0].method).toBe('post')
    expect(requests[0].headers['X-Share-Token']).toBe(TOKEN)
    expect(requests[0].url).not.toContain(TOKEN)
    expect(JSON.stringify(requests[0].data ?? '')).not.toContain(TOKEN)
  })

  it('AC18 토큰이 없거나 다른 분석이면 헤더가 없고, 고치기(주인 전용)에는 붙이지 않는다', async () => {
    saveShareToken(42, TOKEN)
    const requests = captureRequests()

    await reportExplanation(43, { ...KEY, reason: 'CODE_MISMATCH' })
    await saveExplanationNote(42, { ...KEY, text: '고친 글' })

    for (const config of requests) {
      expect(config.headers['X-Share-Token']).toBeUndefined()
    }
  })
})
