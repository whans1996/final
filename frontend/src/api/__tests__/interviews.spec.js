import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import {
  fetchAnswer,
  fetchInterview,
  requestInterview,
  retryAnswer,
  submitAnswer,
} from '@/api/interviews'

// API 계약(docs/specs/I-1a-interview-prep.md 3절)과 URL·메서드가 같은지 확인한다
function capture(data = {}) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status: 200, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('api/interviews (I-1a)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC9 fetchInterview는 GET /api/analyses/{id}/interview에 signal을 넘긴다', async () => {
    const calls = capture({ analysisId: 41, status: 'NONE' })
    const controller = new AbortController()

    await expect(fetchInterview(41, { signal: controller.signal })).resolves.toEqual({
      analysisId: 41,
      status: 'NONE',
    })

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/analyses/41/interview')
    expect(calls[0].signal).toBe(controller.signal)
  })

  it('AC1 requestInterview는 본문 없이 POST /api/analyses/{id}/interview를 보낸다', async () => {
    const calls = capture({ analysisId: 41, status: 'PENDING' })

    await expect(requestInterview(41)).resolves.toEqual({ analysisId: 41, status: 'PENDING' })

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/analyses/41/interview')
    expect(calls[0].data).toBeUndefined()
  })
})

describe('api/interviews 답·피드백 (I-1b)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC1 submitAnswer는 POST /api/interview-questions/{id}/answers에 answer를 보낸다', async () => {
    const calls = capture({ id: 901, status: 'PENDING' })

    await expect(submitAnswer(301, '제 답입니다')).resolves.toEqual({ id: 901, status: 'PENDING' })

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/interview-questions/301/answers')
    expect(JSON.parse(calls[0].data)).toEqual({ answer: '제 답입니다' })
  })

  it('AU-1 AC45 저장한 꼬리 질문에 답하면 followUpNo를 함께 보낸다', async () => {
    const calls = capture({ id: 902, status: 'PENDING' })

    await submitAnswer(301, '꼬리 답입니다', { followUpNo: 2, elapsedSeconds: 40 })

    expect(JSON.parse(calls[0].data)).toEqual({
      answer: '꼬리 답입니다',
      followUpNo: 2,
      elapsedSeconds: 40,
    })
  })

  it('AC9 fetchAnswer는 GET /api/interview-answers/{id}에 signal을 넘긴다', async () => {
    const calls = capture({ id: 901, status: 'DONE' })
    const controller = new AbortController()

    await fetchAnswer(901, { signal: controller.signal })

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/interview-answers/901')
    expect(calls[0].signal).toBe(controller.signal)
  })

  it('AC10 retryAnswer는 본문 없이 POST /api/interview-answers/{id}/retry를 보낸다', async () => {
    const calls = capture({ id: 901, status: 'PENDING' })

    await retryAnswer(901)

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/interview-answers/901/retry')
    expect(calls[0].data).toBeUndefined()
  })
})
