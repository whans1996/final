import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import {
  createAnalysis,
  fetchAnalyses,
  fetchAnalysis,
  fetchAnalysisFile,
  fetchAnalysisFiles,
  fetchAnalysisStatus,
  fetchAnalysisFlows,
  requestAnalysisFlows,
  fetchAnalysisConcepts,
  fetchAnalysisChanges,
  fetchAnalysisEstimate,
  deleteFlow,
  updateFileSelected,
  rerunConcepts,
  askQuestion,
  deleteConversation,
  completeJourneyTour,
  markJourneyFile,
  fetchConversation,
  fetchConversations,
} from '@/api/analyses'
import { saveShareToken } from '@/api/shareToken'

// API 계약(docs/specs/F-05a-analysis-request-zip.md 3절)과 URL·메서드·파트 이름이 같은지 확인한다
function capture(data = {}) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status: 200, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('api/analyses (F-05a)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC14 createAnalysis는 POST /api/analyses에 file·level·consent 파트를 담은 FormData를 보낸다', async () => {
    const calls = capture({ analysisId: 42, status: 'FETCHING' })
    const file = new File(['PK'], 'todo-app.zip', { type: 'application/zip' })

    await expect(createAnalysis({ file, level: 'SENIOR', consent: true })).resolves.toEqual({
      analysisId: 42,
      status: 'FETCHING',
    })

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/analyses')
    const form = calls[0].data
    expect(form).toBeInstanceOf(FormData)
    expect(form.get('file').name).toBe('todo-app.zip')
    expect(form.get('level')).toBe('SENIOR')
    expect(form.get('consent')).toBe('true')
  })

  it('AC14 level이 없으면 level 파트를 보내지 않는다 (서버가 내 수준을 쓴다)', async () => {
    const calls = capture({ analysisId: 1, status: 'FETCHING' })

    await createAnalysis({ file: new File(['PK'], 'a.zip'), consent: true })

    expect(calls[0].data.has('level')).toBe(false)
  })

  it('F-05b AC13 file이 없으면 sourceUrl 파트를 보내고 file 파트는 보내지 않는다', async () => {
    const calls = capture({ analysisId: 57, status: 'FETCHING' })

    await createAnalysis({
      sourceUrl: 'https://github.com/octo/todo-app',
      level: 'SENIOR',
      consent: true,
    })

    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/analyses')
    const form = calls[0].data
    expect(form.get('sourceUrl')).toBe('https://github.com/octo/todo-app')
    expect(form.has('file')).toBe(false)
    expect(form.get('level')).toBe('SENIOR')
    expect(form.get('consent')).toBe('true')
  })

  it('F-05b AC13 file이 있으면 sourceUrl 파트를 보내지 않는다', async () => {
    const calls = capture({ analysisId: 1, status: 'FETCHING' })

    await createAnalysis({ file: new File(['PK'], 'a.zip'), consent: true })

    expect(calls[0].data.has('file')).toBe(true)
    expect(calls[0].data.has('sourceUrl')).toBe(false)
  })

  it('AC16 fetchAnalyses는 GET /api/analyses에 page·size 쿼리를 붙인다', async () => {
    const calls = capture({ items: [], page: 2, size: 20, total: 0 })

    await expect(fetchAnalyses({ page: 2, size: 20 })).resolves.toEqual({
      items: [],
      page: 2,
      size: 20,
      total: 0,
    })

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/analyses')
    expect(calls[0].params).toEqual({ page: 2, size: 20 })
  })

  it('AC15 fetchAnalysisStatus는 GET /api/analyses/{id}/status', async () => {
    const calls = capture({ analysisId: 42, status: 'FILTERING', progress: 15 })

    await expect(fetchAnalysisStatus(42)).resolves.toMatchObject({ status: 'FILTERING' })

    expect(`${calls[0].method} ${calls[0].url}`).toBe('get /analyses/42/status')
  })
})

describe('api/analyses (F-06)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC13 fetchAnalysis는 GET /api/analyses/{id}', async () => {
    const calls = capture({ id: 42, title: 'todo-app', status: 'DONE', overview: null })

    await expect(fetchAnalysis(42)).resolves.toMatchObject({ id: 42, title: 'todo-app' })

    expect(`${calls[0].method} ${calls[0].url}`).toBe('get /analyses/42')
  })

  it('AC14 fetchAnalysisFiles는 GET /api/analyses/{id}/files', async () => {
    const files = [{ id: 101, path: 'A.java', layer: 'controller', role: null, summary: null }]
    const calls = capture(files)

    await expect(fetchAnalysisFiles(42)).resolves.toEqual(files)

    expect(`${calls[0].method} ${calls[0].url}`).toBe('get /analyses/42/files')
  })

  it('AC14 fetchAnalysisFile은 GET /api/analyses/{id}/files/{fileId}', async () => {
    const calls = capture({ id: 101, path: 'A.java', content: 'class A {}' })

    await expect(fetchAnalysisFile(42, 101)).resolves.toMatchObject({ content: 'class A {}' })

    expect(`${calls[0].method} ${calls[0].url}`).toBe('get /analyses/42/files/101')
  })
})

describe('api/analyses (F-07)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC14 fetchAnalysisFlows는 GET /api/analyses/{id}/flows', async () => {
    const flows = [{ id: 7, method: 'POST', path: '/api/todos', status: 'PENDING' }]
    const calls = capture(flows)

    await expect(fetchAnalysisFlows(42)).resolves.toEqual(flows)

    expect(`${calls[0].method} ${calls[0].url}`).toBe('get /analyses/42/flows')
  })

  it('AC14 requestAnalysisFlows는 POST /api/analyses/{id}/flows에 endpoints를 보낸다', async () => {
    const calls = capture([])
    const endpoints = [{ method: 'POST', path: '/api/todos' }]

    await expect(requestAnalysisFlows(42, endpoints)).resolves.toEqual([])

    expect(`${calls[0].method} ${calls[0].url}`).toBe('post /analyses/42/flows')
    expect(JSON.parse(calls[0].data)).toEqual({ endpoints })
  })
})

describe('api/analyses (F-08)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC8 fetchAnalysisConcepts는 GET /api/analyses/{id}/concepts', async () => {
    const body = { items: [], pendingCount: 1 }
    const calls = capture(body)

    await expect(fetchAnalysisConcepts(42)).resolves.toEqual(body)

    expect(`${calls[0].method} ${calls[0].url}`).toBe('get /analyses/42/concepts')
  })
})

describe('api/analyses (P-1b)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC12 fetchAnalysisChanges는 GET /api/analyses/{id}/changes에 취소 signal을 넘긴다', async () => {
    const body = { base: null, files: [], removedPaths: [], newConcepts: [] }
    const calls = capture(body)
    const controller = new AbortController()

    await expect(fetchAnalysisChanges(42, { signal: controller.signal })).resolves.toEqual(body)

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/analyses/42/changes')
    expect(calls[0].signal).toBe(controller.signal)
  })
})

describe('api/analyses signal (#250)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('#250 fetchAnalyses·fetchAnalysis는 두 번째 인자의 signal을 요청 설정에 싣고, 없으면 싣지 않는다', async () => {
    const calls = capture({ items: [], page: 1, size: 20, total: 0 })
    const controller = new AbortController()

    await fetchAnalyses({ page: 1, size: 20 }, { signal: controller.signal })
    await fetchAnalysis(42, { signal: controller.signal })
    await fetchAnalyses({ page: 1, size: 20 })
    await fetchAnalysis(42)

    expect(calls[0].signal).toBe(controller.signal)
    expect(calls[0].params).toEqual({ page: 1, size: 20 })
    expect(calls[1].signal).toBe(controller.signal)
    expect(calls[1].url).toBe('/analyses/42')
    expect(calls[2].signal).toBeUndefined()
    expect(calls[3].signal).toBeUndefined()
  })
})

describe('api/analyses (WP-4 PR②)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC22 branch·subdir가 있으면 그 파트를 보내고, 비었으면 보내지 않는다', async () => {
    const calls = capture({ analysisId: 1, status: 'QUEUED' })

    await createAnalysis({
      sourceUrl: 'https://github.com/octo/todo-app',
      consent: true,
      branch: 'dev',
      subdir: 'backend',
    })
    await createAnalysis({ sourceUrl: 'https://github.com/octo/todo-app', consent: true })

    expect(calls[0].data.get('branch')).toBe('dev')
    expect(calls[0].data.get('subdir')).toBe('backend')
    expect(calls[1].data.has('branch')).toBe(false)
    expect(calls[1].data.has('subdir')).toBe(false)
  })

  it('AC21 fetchAnalysisEstimate는 GET /api/analyses/estimate', async () => {
    const calls = capture({ typicalSeconds: 210, sampleSize: 20 })

    await expect(fetchAnalysisEstimate()).resolves.toEqual({ typicalSeconds: 210, sampleSize: 20 })

    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/analyses/estimate')
  })
})

describe('api/analyses (WP-5 PR③)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('WP5_AC23 requestAnalysisFlows는 endpoints의 scenario를 그대로 보낸다', async () => {
    const calls = capture([])
    const endpoints = [{ method: 'POST', path: '/api/todos', scenario: 'FAILURE' }]

    await requestAnalysisFlows(42, endpoints)

    expect(JSON.parse(calls[0].data)).toEqual({ endpoints })
  })

  it('WP5_AC27 deleteFlow는 DELETE /api/analyses/{id}/flows/{flowId}', async () => {
    const calls = capture('')

    await expect(deleteFlow(42, 9)).resolves.toBeUndefined()

    expect(`${calls[0].method} ${calls[0].url}`).toBe('delete /analyses/42/flows/9')
  })

  it('WP5_AC30 updateFileSelected는 PATCH /api/analyses/{id}/files/{fileId}에 selected를 보낸다', async () => {
    const file = { id: 188, path: 'a.js', selected: true, explainStatus: 'PENDING' }
    const calls = capture(file)

    await expect(updateFileSelected(42, 188, true)).resolves.toEqual(file)

    expect(`${calls[0].method} ${calls[0].url}`).toBe('patch /analyses/42/files/188')
    expect(JSON.parse(calls[0].data)).toEqual({ selected: true })
  })

  it('WP5_AC35 rerunConcepts는 POST /api/analyses/{id}/concepts/extract', async () => {
    const body = { conceptStatus: 'RUNNING', conceptRerunsLeft: 1 }
    const calls = capture(body)

    await expect(rerunConcepts(42)).resolves.toEqual(body)

    expect(`${calls[0].method} ${calls[0].url}`).toBe('post /analyses/42/concepts/extract')
  })

  it('WP5_AC32 focus가 있으면 focus 파트를 보내고, 비었으면 보내지 않는다', async () => {
    const calls = capture({ analysisId: 1, status: 'QUEUED' })

    await createAnalysis({ file: new File(['PK'], 'a.zip'), consent: true, focus: '로그인 흐름' })
    await createAnalysis({ file: new File(['PK'], 'a.zip'), consent: true, focus: '' })

    expect(calls[0].data.get('focus')).toBe('로그인 흐름')
    expect(calls[1].data.has('focus')).toBe(false)
  })

  it('O1b AC11 askQuestion은 OpenAI→GMS 폴백 최악 대기(약 240초)보다 길게 300초 동안 끊지 않는다 (#506, WP-11 AC30)', async () => {
    const calls = capture({ id: 1 })

    await askQuestion(42, { question: 'q' })
    await createAnalysis({ file: new File(['PK'], 'a.zip'), consent: true })
    await fetchConversations(42)

    // 기본 15초에 끊으면 서버는 답을 저장하고 횟수를 쓰는데 화면은 실패로 보인다 (PR #444 Codex P1).
    // 서버 최악 대기 = 임베딩 + 형식 오류 재시도 2 × (OpenAI 60초 + GMS 60초) ≈ 240초 남짓이라 180초로는 먼저 포기한다 (#506)
    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/analyses/42/questions')
    expect(calls[0].timeout).toBe(300_000)
    // 다른 요청의 타임아웃은 그대로다: 업로드 60초, 나머지는 http 기본값
    expect(calls[1].timeout).toBe(60_000)
    expect(calls[2].timeout).toBe(http.defaults.timeout)
  })

  it('WP-15 AC13·AC14 대화 목록·조회·삭제는 계약 주소로, 비밀 링크면 삭제에도 토큰 헤더를 붙인다', async () => {
    const calls = capture({ items: [], page: 1, size: 20, total: 0 })
    sessionStorage.clear()

    await fetchConversations(42, { page: 2 })
    await fetchConversation(42, 70)
    await deleteConversation(42, 70)
    saveShareToken(43, 'secret-token')
    await deleteConversation(43, 71)

    expect(calls.map((c) => [c.method, c.url])).toEqual([
      ['get', '/analyses/42/conversations'],
      ['get', '/analyses/42/conversations/70'],
      ['delete', '/analyses/42/conversations/70'],
      ['delete', '/analyses/43/conversations/71'],
    ])
    expect(calls[0].params).toEqual({ page: 2, size: 20 })
    expect(calls[2].headers['X-Share-Token']).toBeUndefined()
    // http 인터셉터는 GET에만 토큰을 붙이므로 DELETE는 함수가 직접 붙인다 (PR 리뷰)
    expect(calls[3].headers['X-Share-Token']).toBe('secret-token')
    sessionStorage.clear()
  })

  it('UX-7 AC51 학습 길 투어·파일 읽음(PUT)은 비밀 링크로 연 분석이면 토큰 헤더를 붙인다 (PR #561 Codex)', async () => {
    const calls = capture({})
    sessionStorage.clear()

    await completeJourneyTour(42)
    await markJourneyFile(42, 7, true)
    saveShareToken(43, 'secret-token')
    await completeJourneyTour(43)
    await markJourneyFile(43, 8, false)

    expect(calls.map((c) => [c.method, c.url])).toEqual([
      ['put', '/analyses/42/journey/tour'],
      ['put', '/analyses/42/journey/files/7'],
      ['put', '/analyses/43/journey/tour'],
      ['put', '/analyses/43/journey/files/8'],
    ])
    expect(calls[0].headers['X-Share-Token']).toBeUndefined()
    expect(calls[1].headers['X-Share-Token']).toBeUndefined()
    expect(calls[2].headers['X-Share-Token']).toBe('secret-token')
    expect(calls[3].headers['X-Share-Token']).toBe('secret-token')
    expect(JSON.parse(calls[3].data)).toEqual({ read: false })
    sessionStorage.clear()
  })
})
