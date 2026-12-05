import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import {
  fetchJobFocus,
  fetchJobMap,
  fetchJobPostings,
  fetchJobRecommendations,
  fetchJobs,
} from '@/api/jobs'
import { updateMe } from '@/api/users'
import { saveShareToken } from '@/api/shareToken'

// API 계약(docs/specs/WP-8-job.md 3절)과 URL·메서드·쿼리 이름이 같은지 확인한다
function capture(data = {}) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status: 200, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('api/jobs (WP-8)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })
  afterEach(() => {
    sessionStorage.clear()
  })

  it('AC21 fetchJobs는 GET /api/jobs', async () => {
    const calls = capture([{ code: 'DB' }])

    await expect(fetchJobs()).resolves.toEqual([{ code: 'DB' }])

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/jobs')
  })

  it('AC22 fetchJobMap은 job이 없으면 쿼리 없이, 있으면 ?job=으로 GET /api/users/me/job-map', async () => {
    const calls = capture({ job: null })

    await fetchJobMap()
    await fetchJobMap('UI_UX')

    expect(calls[0].url).toBe('/users/me/job-map')
    expect(calls[0].params).toBeUndefined()
    expect(calls[1].params).toEqual({ job: 'UI_UX' })
  })

  it('AC23 fetchJobRecommendations는 GET /api/users/me/job-recommendations', async () => {
    const calls = capture([])

    await fetchJobRecommendations()

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/users/me/job-recommendations')
  })

  it('AC24 fetchJobFocus는 GET /api/analyses/{id}/job-focus에 비밀 링크 토큰 헤더를 붙인다', async () => {
    saveShareToken(42, 'token-abc')
    const calls = capture({ job: null })

    await fetchJobFocus(42)
    await fetchJobFocus(42, 'SECURITY')

    expect(calls[0].url).toBe('/analyses/42/job-focus')
    expect(calls[0].params).toBeUndefined()
    expect(calls[0].headers['X-Share-Token']).toBe('token-abc')
    expect(calls[1].params).toEqual({ job: 'SECURITY' })
  })

  it('AC26 fetchJobPostings는 GET /api/jobs/{code}/postings', async () => {
    const calls = capture({ available: false, items: [] })

    await fetchJobPostings('DB')

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/jobs/DB/postings')
  })

  it('AC21 updateMe는 desiredJob을 그대로 보낸다 (""면 지운다)', async () => {
    const calls = capture({ id: 1 })

    await updateMe({ desiredJob: 'DB' })
    await updateMe({ desiredJob: '' })
    await updateMe({ nickname: '주니어' })

    expect(JSON.parse(calls[0].data)).toEqual({ desiredJob: 'DB' })
    expect(JSON.parse(calls[1].data)).toEqual({ desiredJob: '' })
    expect(JSON.parse(calls[2].data)).toEqual({ nickname: '주니어' })
  })
})
