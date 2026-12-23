import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http, { errorMessage } from '@/api/http'
import { downloadPortfolio, fetchPitch, filenameFromDisposition, requestPitch } from '@/api/pitches'

// API 계약(docs/specs/I-2-project-pitch.md 3절)과 URL·메서드가 같은지 확인한다
function capture(data = {}, headers = {}) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status: 200, statusText: 'OK', headers, config }
  }
  return calls
}

describe('api/pitches (I-2)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC9 fetchPitch는 GET /api/analyses/{id}/pitch에 signal을 넘긴다', async () => {
    const calls = capture({ analysisId: 41, status: 'NONE' })
    const controller = new AbortController()

    await expect(fetchPitch(41, { signal: controller.signal })).resolves.toEqual({
      analysisId: 41,
      status: 'NONE',
    })
    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/analyses/41/pitch')
    expect(calls[0].signal).toBe(controller.signal)
  })

  it('AC1 requestPitch는 POST /api/analyses/{id}/pitch를 본문 없이 보낸다', async () => {
    const calls = capture({ analysisId: 41, status: 'PENDING' })

    await requestPitch(41)

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/analyses/41/pitch')
    expect(calls[0].data).toBeUndefined()
  })

  it('AC16 filenameFromDisposition은 filename*를 먼저, 없으면 filename을 읽는다', () => {
    expect(
      filenameFromDisposition(
        'attachment; filename*=UTF-8\'\'%ED%95%A0%EC%9D%BC-v3.md; filename="x.md"',
      ),
    ).toBe('할일-v3.md')
    expect(filenameFromDisposition('attachment; filename="todo-app-v3.md"')).toBe('todo-app-v3.md')
    expect(filenameFromDisposition('attachment; filename=todo.md')).toBe('todo.md')
    expect(filenameFromDisposition('attachment')).toBeNull()
    expect(filenameFromDisposition(undefined)).toBeNull()
  })

  it('AC16 downloadPortfolio는 GET /portfolio를 blob으로 받아 파일 이름과 돌려준다', async () => {
    const blob = new Blob(['# todo'])
    const calls = capture(blob, {
      'content-disposition': "attachment; filename*=UTF-8''todo-app-v3.md",
    })

    await expect(downloadPortfolio(41)).resolves.toEqual({ blob, filename: 'todo-app-v3.md' })
    expect(calls[0].url).toBe('/analyses/41/portfolio')
    expect(calls[0].responseType).toBe('blob')

    capture(blob, {})
    await expect(downloadPortfolio(41)).resolves.toEqual({ blob, filename: 'portfolio.md' })
  })

  it('AC16 에러 본문이 blob이면 JSON으로 읽어 서버 문구를 꺼낼 수 있게 한다', async () => {
    http.defaults.adapter = async (config) => {
      const error = new Error('Request failed with status code 409')
      error.config = config
      error.response = {
        status: 409,
        data: new Blob([
          JSON.stringify({ code: 'PITCH_001', message: '소개 자료를 먼저 만들어 주세요.' }),
        ]),
        headers: {},
        config,
      }
      throw error
    }

    const error = await downloadPortfolio(41).catch((e) => e)

    expect(errorMessage(error)).toBe('소개 자료를 먼저 만들어 주세요.')
  })
})
