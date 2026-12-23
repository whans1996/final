import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AnalysisRequestView from '@/views/AnalysisRequestView.vue'
import * as analysesApi from '@/api/analyses'
import * as projectsApi from '@/api/projects'
import * as teamsApi from '@/api/teams'
import { useAuthStore } from '@/stores/auth'
import { authGuard, routes } from '@/router'
import { apiError, mountAt } from './viewTestUtils'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'

vi.mock('@/api/analyses')
vi.mock('@/api/projects')
vi.mock('@/api/teams')

const MB = 1024 * 1024

function login(level = 'JUNIOR') {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level, role: 'USER' },
  })
}

function zipFile(name = 'todo-app.zip', size) {
  const file = new File(['PK'], name, { type: 'application/zip' })
  if (size !== undefined) Object.defineProperty(file, 'size', { value: size })
  return file
}

async function chooseFile(wrapper, file) {
  const input = wrapper.find('input[name="file"]')
  Object.defineProperty(input.element, 'files', { value: [file], configurable: true })
  await input.trigger('change')
}

async function mountRequest(level) {
  const mounted = await mountAt(AnalysisRequestView, '/analyses/new', {
    beforeNavigate: () => login(level),
  })
  await flushPromises()
  return mounted
}

const submitButton = (wrapper) => wrapper.find('button[type="submit"]')

async function submitForm(wrapper) {
  await wrapper.find('form').trigger('submit')
  await flushPromises()
}

// resetAllMocks 뒤에도 기본 사용량을 돌려주게 구현을 vi.fn에 둔다 (Vitest는 reset 때 원래 구현으로 되돌린다)
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

// F-28a: 남은 AI 횟수 store가 마운트 때 사용량을 부른다
beforeEach(() => {
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('AnalysisRequestView (F-05a AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC14 로그인하지 않았으면 인증 가드가 로그인 화면으로 보낸다', () => {
    const route = routes.find((r) => r.path === '/analyses/new')
    const to = { meta: route.meta, fullPath: '/analyses/new' }

    expect(authGuard(to, { isLoggedIn: false })).toEqual({
      name: 'login',
      query: { redirect: '/analyses/new' },
    })
  })

  it('UX-8 AC45 안내는 한 줄 + 점 3개이고, 면접 질문은 따로 만든다·코드는 동의한 뒤에만 보낸다고 말한다', async () => {
    const { wrapper } = await mountRequest('JUNIOR')

    expect(wrapper.get('[data-lead]').text()).toContain('ZIP')
    const points = wrapper.findAll('[data-points] li').map((li) => li.text())
    expect(points).toHaveLength(3)
    expect(points[0]).toContain('면접 질문은 면접 준비에서 만들어요')
    expect(points[2]).toContain('동의한 뒤에만')
    expect(points.join(' ')).not.toContain('때만')
  })

  it('AC14 수준 라디오는 내 수준으로 선택되어 있고 고지·제한 안내를 보여 준다 (F-27 AC12 GMS 고지)', async () => {
    const { wrapper } = await mountRequest('SENIOR')

    expect(wrapper.find('input[name="level"][value="SENIOR"]').element.checked).toBe(true)
    // WP-3 AC10·O-1c AC9: 내부 이름 없이 "외부 AI 모델(OpenAI)"로 보내고, 장애 때만 교육용 AI 게이트웨이를 거친다고 알린다
    const notice = wrapper.find('[data-role="transfer-notice"]').text()
    expect(notice).toContain('선정한 주요 파일이 외부 AI 모델(OpenAI)로 전송돼요')
    expect(notice).toContain('장애 때는 교육용 AI 게이트웨이를 거쳐 같은 모델로 보낼 수 있어요')
    expect(notice).not.toContain('게이트웨이를 거쳐 외부 AI 모델(OpenAI)로')
    expect(wrapper.text()).not.toContain('SSAFY GMS')
    expect(wrapper.find('[data-role="terms-link"]').attributes('href')).toBe('/terms')
    expect(wrapper.text()).toContain('서버에 로컬 AI가 있으면 그것으로 간이 분석')
    // UC-5 N2: 분석 모델은 게이트웨이 문구 그대로, 묻기 탭 질문 검색(임베딩)만 Gemini로 보낸다고 적는다
    expect(wrapper.find('[data-role="transfer-notice"]').text()).toContain('Google Gemini 임베딩')
    // UX-7 AC7: 고정 "하루 5회" 문구는 없다 (남은 횟수는 서버 값 하나, AiRemainingNote)
    expect(wrapper.text()).not.toContain('하루 5회')
    // F-26a부터 코드 파일 수로 실패하지 않는다 (#155)
    expect(wrapper.text()).toContain(
      'ZIP 10MB 이하 · 큰 프로젝트는 중요한 파일 30개를 골라 설명해요',
    )
    expect(wrapper.text()).not.toContain('코드 파일 200개')
  })

  it('AC14 파일과 동의가 모두 있어야 분석 요청 버튼이 활성화된다', async () => {
    const { wrapper } = await mountRequest()

    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await chooseFile(wrapper, zipFile())
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="consent"]').setValue(true)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
    await wrapper.find('input[name="consent"]').setValue(false)
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
  })

  it('AC14 10MB 넘는 파일을 고르면 업로드 전에 필드 아래 안내를 보여 주고 버튼을 막는다', async () => {
    const { wrapper } = await mountRequest()

    await chooseFile(wrapper, zipFile('big.zip', 10 * MB + 1))
    await wrapper.find('input[name="consent"]').setValue(true)

    expect(wrapper.find('[data-error="file"]').text()).toContain('10MB')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await submitForm(wrapper)
    expect(analysesApi.createAnalysis).not.toHaveBeenCalled()

    await chooseFile(wrapper, zipFile('ok.zip', 10 * MB))
    expect(wrapper.find('[data-error="file"]').exists()).toBe(false)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC14 202면 고른 수준으로 요청하고 /analyses/{analysisId}로 이동한다', async () => {
    const { wrapper, router } = await mountRequest()
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 42, status: 'FETCHING' })
    const file = zipFile()

    await chooseFile(wrapper, file)
    await wrapper.find('input[name="level"][value="BEGINNER"]').setValue(true)
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      {
        file,
        level: 'BEGINNER',
        consent: true,
        fullAnalysis: true,
      },
      expect.any(Object),
    )
    // 이동할 화면 청크를 불러오는 동안 기다린다 (기본 1초는 부하가 큰 pre-push에서 모자랐다, 12-08)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/analyses/42'), {
      timeout: 5000,
    })
  })

  it('UX-17 AC39 올리는 중에 다른 화면으로 떠났으면 끝나도 분석 화면으로 끌고 가지 않는다', async () => {
    const { wrapper, router } = await mountRequest()
    let finish
    analysesApi.createAnalysis.mockReturnValue(new Promise((resolve) => (finish = resolve)))
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    await router.push('/terms')
    wrapper.unmount()
    // 마운트를 내리면 라우터가 처음 위치로 돌아가므로 이동 호출로 본다
    const push = vi.spyOn(router, 'push')
    const replace = vi.spyOn(router, 'replace')
    finish({ analysisId: 42, status: 'FETCHING' })
    await flushPromises()
    expect(push).not.toHaveBeenCalled()
    expect(replace).not.toHaveBeenCalled()
  })

  it('UX-17 AC39 요청한 뒤 뒤로 가면 빈 요청 폼이 아니라 그 앞 화면이다', async () => {
    const { wrapper, router } = await mountAt(AnalysisRequestView, '/terms', {
      beforeNavigate: () => login(),
    })
    await router.push('/analyses/new')
    await flushPromises()
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 42, status: 'FETCHING' })
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/analyses/42'), {
      timeout: 5000,
    })

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/terms'))
  })

  it('WP5_AC32 중점(선택)을 적으면 다듬어 focus로 보내고, 글자 수를 n/200으로 보인다', async () => {
    const { wrapper } = await mountRequest()
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 42, status: 'FETCHING' })
    const file = zipFile()
    const input = wrapper.find('input[name="focus"]')

    expect(input.attributes('maxlength')).toBe('200')
    expect(wrapper.find('[data-role="focus-count"]').text()).toContain('0/200자')
    await input.setValue('  로그인과 JWT 인증 흐름 ')
    expect(wrapper.find('[data-role="focus-count"]').text()).toContain('17/200자')
    await chooseFile(wrapper, file)
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      { file, level: 'JUNIOR', consent: true, fullAnalysis: true, focus: '로그인과 JWT 인증 흐름' },
      expect.any(Object),
    )
  })

  it('WP5_AC32 중점이 비어 있으면 보내지 않고, 서버가 거절하면 칸 아래에 보인다', async () => {
    const { wrapper } = await mountRequest()
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { focus: '중점은 200자 이하로 적어 주세요.' },
      }),
    )
    await wrapper.find('input[name="focus"]').setValue('   ')
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis.mock.calls[0][0]).not.toHaveProperty('focus')
    expect(wrapper.find('[data-error="focus"]').text()).toBe('중점은 200자 이하로 적어 주세요.')
  })

  it('AX1_AC1·AU-1 AC61 동의 박스 제목은 한 문장이고, 모든 파일 해설 스위치(기본 켬)는 박스 밖 분석 옵션에 있다', async () => {
    const { wrapper } = await mountRequest()
    expect(wrapper.find('[data-role="transfer-flow"]').text()).toBe(
      '내 코드는 비밀값을 가린 뒤 OpenAI로 보내 설명을 만들어요',
    )
    const options = wrapper.get('[data-role="analysis-options"]')
    expect(options.get('legend').text()).toBe('분석 옵션')
    expect(options.find('input[name="fullAnalysis"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="consent-box"] input[name="fullAnalysis"]').exists()).toBe(
      false,
    )
    const toggle = wrapper.find('input[name="fullAnalysis"]')
    expect(toggle.attributes('role')).toBe('switch')
    expect(toggle.element.checked).toBe(true)
    expect(
      wrapper.find('[data-role="transfer-detail"] [data-role="transfer-notice"]').exists(),
    ).toBe(true)
    expect(wrapper.find('input[name="consent"]').exists()).toBe(true)
  })

  it('AX1_AC1 스위치를 끄면 fullAnalysis=false로 보낸다', async () => {
    const { wrapper } = await mountRequest()
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 7, status: 'QUEUED' })
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="fullAnalysis"]').setValue(false)
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)
    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      expect.objectContaining({ fullAnalysis: false }),
      expect.any(Object),
    )
  })

  it('AC14 요청 중에는 버튼이 비활성화된다', async () => {
    const { wrapper } = await mountRequest()
    let resolve
    analysesApi.createAnalysis.mockReturnValue(new Promise((r) => (resolve = r)))

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    resolve({ analysisId: 1, status: 'FETCHING' })
    await flushPromises()
  })

  it('AC14 429면 서버 message를 보여 주고 화면에 머문다', async () => {
    const { wrapper, router } = await mountRequest()
    const message = '오늘 분석 요청 횟수(5회)를 모두 사용했습니다. 내일 다시 시도해 주세요.'
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(429, { code: 'ANALYSIS_429', message, details: null }),
    )

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(wrapper.find('[role="alert"]').text()).toBe(message)
    expect(router.currentRoute.value.path).toBe('/analyses/new')
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC14 413이면 서버 message를 보여 준다', async () => {
    const { wrapper } = await mountRequest()
    const message = '업로드할 수 있는 파일 크기를 넘었습니다.'
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(413, { code: 'COMMON_413', message, details: null }),
    )

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(wrapper.find('[role="alert"]').text()).toBe(message)
  })

  it('AC14 400이면 message와 함께 details를 각 필드 아래에 보여 준다', async () => {
    const { wrapper } = await mountRequest()
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { file: 'ZIP 파일만 올릴 수 있어요.', level: '허용되지 않은 수준입니다.' },
      }),
    )

    await chooseFile(wrapper, zipFile('fake.zip'))
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(wrapper.find('[role="alert"]').text()).toBe('입력값이 올바르지 않아요.')
    expect(wrapper.find('[data-error="file"]').text()).toBe('ZIP 파일만 올릴 수 있어요.')
    expect(wrapper.find('[data-error="level"]').text()).toBe('허용되지 않은 수준입니다.')
  })
})

describe('AnalysisRequestView 저장소 주소 (F-05b AC13)', () => {
  const REPO = 'https://github.com/octo/todo-app'

  beforeEach(() => {
    vi.resetAllMocks()
  })

  async function chooseSource(wrapper, value) {
    await wrapper.find(`input[name="source"][value="${value}"]`).setValue(true)
  }

  it('AC13 입력 방식은 ZIP 업로드가 기본이고, 저장소 주소를 고르면 주소 칸과 안내를 보여 준다', async () => {
    const { wrapper } = await mountRequest()

    expect(wrapper.find('input[name="source"][value="ZIP"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="sourceUrl"]').exists()).toBe(false)
    expect(wrapper.find('input[name="file"]').exists()).toBe(true)

    await chooseSource(wrapper, 'URL')

    const input = wrapper.find('input[name="sourceUrl"]')
    expect(input.exists()).toBe(true)
    expect(input.attributes('placeholder')).toBe('https://github.com/owner/repo')
    expect(wrapper.text()).toContain(
      '공개 GitHub·GitLab(gitlab.com) 저장소의 기본 브랜치를 분석해요 (다른 브랜치·폴더는 아래 고급 칸). 저장소 주소만 입력하세요.',
    )
    expect(wrapper.text()).toContain(
      '저장소 아카이브 200MB 이하 · 큰 저장소는 중요한 파일 30개를 골라 설명해요',
    )
    expect(wrapper.text()).not.toContain('코드 파일 200개')
    expect(wrapper.find('input[name="file"]').exists()).toBe(false)
  })

  it('AC13 주소(공백 제외)와 동의가 모두 있어야 버튼이 활성화된다', async () => {
    const { wrapper } = await mountRequest()
    await chooseSource(wrapper, 'URL')
    await wrapper.find('input[name="consent"]').setValue(true)

    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="sourceUrl"]').setValue('   ')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="sourceUrl"]').setValue(REPO)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
    await wrapper.find('input[name="consent"]').setValue(false)
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
  })

  it('AC13 202면 sourceUrl만 보내고 /analyses/{analysisId}로 이동한다', async () => {
    const { wrapper, router } = await mountRequest()
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 57, status: 'FETCHING' })

    await chooseSource(wrapper, 'URL')
    await wrapper.find('input[name="sourceUrl"]').setValue(`  ${REPO}  `)
    await wrapper.find('input[name="level"][value="SENIOR"]').setValue(true)
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      {
        sourceUrl: REPO,
        level: 'SENIOR',
        consent: true,
        fullAnalysis: true,
      },
      expect.any(Object),
    )
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/analyses/57'))
  })

  it('AC13 방식을 바꾸면 다른 방식의 입력값을 비운다', async () => {
    const { wrapper } = await mountRequest()
    await wrapper.find('input[name="consent"]').setValue(true)

    await chooseFile(wrapper, zipFile())
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
    await chooseSource(wrapper, 'URL')
    await wrapper.find('input[name="sourceUrl"]').setValue(REPO)
    await chooseSource(wrapper, 'ZIP')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()

    await chooseSource(wrapper, 'URL')
    expect(wrapper.find('input[name="sourceUrl"]').element.value).toBe('')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
  })

  // 형식이 맞아도 서버가 거부할 수 있다 (WP-4 AC13부터 /tree/… 같은 형식 위반은 화면에서 먼저 막는다)
  it('AC13 400의 details.sourceUrl을 주소 칸 아래에 보여 준다', async () => {
    const { wrapper } = await mountRequest()
    const message = '저장소 주소 형식이 올바르지 않아요. 예: https://github.com/owner/repo'
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { sourceUrl: message },
      }),
    )

    await chooseSource(wrapper, 'URL')
    await wrapper.find('input[name="sourceUrl"]').setValue(REPO)
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(wrapper.find('[data-error="sourceUrl"]').text()).toBe(message)
    expect(wrapper.find('input[name="sourceUrl"]').attributes('aria-invalid')).toBe('true')
  })
})

describe('AnalysisRequestView 프로젝트 새 버전 (P-1a AC15)', () => {
  const urlProject = {
    id: 12,
    name: 'todo-app',
    sourceType: 'URL',
    sourceUrl: 'https://github.com/octo/todo-app',
    createdAt: '2026-11-27T10:00:00+09:00',
    versions: [],
    analyses: [],
  }
  const zipProject = { ...urlProject, id: 13, name: 'shop.zip', sourceType: 'ZIP', sourceUrl: null }

  async function mountWithProject(projectId, level) {
    const mounted = await mountAt(AnalysisRequestView, `/analyses/new?projectId=${projectId}`, {
      beforeNavigate: () => login(level),
    })
    await flushPromises()
    return mounted
  }

  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC15 저장소 프로젝트면 입력 방식을 저장소 주소로, 주소를 그 프로젝트 주소로 고정한다', async () => {
    projectsApi.fetchProject.mockResolvedValue(urlProject)

    const { wrapper } = await mountWithProject(12)

    expect(projectsApi.fetchProject).toHaveBeenCalledWith(12, expect.anything())
    expect(wrapper.find('[data-section="project"]').text()).toContain('todo-app')
    expect(wrapper.find('input[name="source"][value="URL"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="source"][value="ZIP"]').attributes()).toHaveProperty(
      'disabled',
    )
    const url = wrapper.find('input[name="sourceUrl"]')
    expect(url.element.value).toBe('https://github.com/octo/todo-app')
    expect(url.attributes()).toHaveProperty('readonly')
  })

  it('AC15 저장소 프로젝트로 요청하면 projectId를 함께 보낸다', async () => {
    projectsApi.fetchProject.mockResolvedValue(urlProject)
    analysesApi.createAnalysis.mockResolvedValue({
      analysisId: 128,
      status: 'FETCHING',
      projectId: 12,
    })

    const { wrapper, router } = await mountWithProject(12, 'SENIOR')
    await wrapper.find('input[name="consent"]').setChecked(true)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      {
        sourceUrl: 'https://github.com/octo/todo-app',
        level: 'SENIOR',
        consent: true,
        fullAnalysis: true,
        projectId: 12,
      },
      expect.any(Object),
    )
    expect(router.currentRoute.value.fullPath).toBe('/analyses/128')
  })

  it('AC15 ZIP 프로젝트면 입력 방식을 ZIP으로 고정하고 파일과 projectId를 보낸다', async () => {
    projectsApi.fetchProject.mockResolvedValue(zipProject)
    analysesApi.createAnalysis.mockResolvedValue({
      analysisId: 141,
      status: 'FETCHING',
      projectId: 13,
    })

    const { wrapper } = await mountWithProject(13)

    expect(wrapper.find('input[name="source"][value="ZIP"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="source"][value="URL"]').attributes()).toHaveProperty(
      'disabled',
    )
    const file = zipFile('shop.zip')
    await chooseFile(wrapper, file)
    await wrapper.find('input[name="consent"]').setChecked(true)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      {
        file,
        level: 'JUNIOR',
        consent: true,
        fullAnalysis: true,
        projectId: 13,
      },
      expect.any(Object),
    )
  })

  it('AC15 프로젝트를 찾을 수 없으면 안내를 보여 주고 요청 버튼을 막는다', async () => {
    projectsApi.fetchProject.mockRejectedValue(
      apiError(404, { code: 'PROJECT_404', message: '프로젝트를 찾을 수 없어요.' }),
    )

    const { wrapper } = await mountWithProject(99)
    await wrapper.find('input[name="consent"]').setChecked(true)

    expect(wrapper.find('[data-section="project"]').text()).toContain('프로젝트를 찾을 수 없어요')
    expect(submitButton(wrapper).attributes()).toHaveProperty('disabled')
  })

  it('AC13 프로젝트를 못 찾거나 못 불러오면 소스·동의를 채워도 빠진 것 목록에 이유를 쓴다 (리뷰 반영)', async () => {
    projectsApi.fetchProject.mockRejectedValue(
      apiError(404, { code: 'PROJECT_404', message: '프로젝트를 찾을 수 없어요.' }),
    )
    const { wrapper } = await mountWithProject(99)
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setChecked(true)
    expect(submitButton(wrapper).attributes()).toHaveProperty('disabled')
    expect(wrapper.find('[data-section="missing"]').text()).toContain('프로젝트를 찾을 수 없어요')

    projectsApi.fetchProject.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '오류' }),
    )
    const second = (await mountWithProject(98)).wrapper
    await chooseFile(second, zipFile())
    await second.find('input[name="consent"]').setChecked(true)
    expect(second.find('[data-section="missing"]').text()).toContain('프로젝트를 불러오지 못했어요')
  })

  it('AC15 projectId 없이 다시 들어오면 고정을 풀고 처음 상태로 돌아간다', async () => {
    projectsApi.fetchProject.mockResolvedValue(urlProject)

    const { wrapper, router } = await mountWithProject(12)
    await router.push('/analyses/new')
    await flushPromises()

    expect(wrapper.find('[data-section="project"]').exists()).toBe(false)
    expect(wrapper.find('input[name="source"][value="ZIP"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="source"][value="URL"]').attributes()).not.toHaveProperty(
      'disabled',
    )
  })

  it('AC15 projectId가 없으면 프로젝트를 부르지 않고 projectId도 보내지 않는다', async () => {
    analysesApi.createAnalysis.mockResolvedValue({
      analysisId: 1,
      status: 'FETCHING',
      projectId: 3,
    })

    const { wrapper } = await mountRequest()
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setChecked(true)
    await submitForm(wrapper)

    expect(projectsApi.fetchProject).not.toHaveBeenCalled()
    expect(analysesApi.createAnalysis.mock.calls[0][0]).not.toHaveProperty('projectId')
  })
})

describe('AnalysisRequestView 프로젝트 오류 (P-1a AC5)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC5 400 details.projectId를 폼 위에 보여 준다', async () => {
    projectsApi.fetchProject.mockResolvedValue({
      id: 12,
      name: 'todo-app',
      sourceType: 'URL',
      sourceUrl: 'https://github.com/octo/todo-app',
      createdAt: '2026-11-27T10:00:00+09:00',
      versions: [],
      analyses: [],
    })
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { projectId: '이 프로젝트의 저장소 주소와 다릅니다.' },
      }),
    )

    const { wrapper } = await mountAt(AnalysisRequestView, '/analyses/new?projectId=12', {
      beforeNavigate: () => login(),
    })
    await flushPromises()
    await wrapper.find('input[name="consent"]').setChecked(true)
    await submitForm(wrapper)

    expect(wrapper.find('[data-error="projectId"]').text()).toBe(
      '이 프로젝트의 저장소 주소와 다릅니다.',
    )
  })
})

describe('AnalysisRequestView 프로젝트 조회 실패 (P-1a AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC15 404가 아닌 오류면 메시지와 다시 시도를 보여 주고, 다시 시도하면 고정한다', async () => {
    projectsApi.fetchProject
      .mockRejectedValueOnce(
        apiError(503, { code: 'COMMON_503', message: '잠시 후 다시 시도해 주세요.' }),
      )
      .mockResolvedValueOnce({
        id: 12,
        name: 'todo-app',
        sourceType: 'URL',
        sourceUrl: 'https://github.com/octo/todo-app',
        createdAt: '2026-11-27T10:00:00+09:00',
        versions: [],
        analyses: [],
      })

    const { wrapper } = await mountAt(AnalysisRequestView, '/analyses/new?projectId=12', {
      beforeNavigate: () => login(),
    })
    await flushPromises()

    expect(wrapper.find('[data-section="project"]').text()).toContain('잠시 후 다시 시도해 주세요.')
    await wrapper.find('[data-action="retry-project"]').trigger('click')
    await flushPromises()

    expect(projectsApi.fetchProject).toHaveBeenCalledTimes(2)
    expect(wrapper.find('input[name="sourceUrl"]').element.value).toBe(
      'https://github.com/octo/todo-app',
    )
  })
})

describe('AnalysisRequestView ?sourceUrl= (T-1a AC16)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  async function mountWith(query) {
    const mounted = await mountAt(AnalysisRequestView, `/analyses/new?${query}`, {
      beforeNavigate: () => login('BEGINNER'),
    })
    await flushPromises()
    return mounted
  }

  it('AC16 저장소 주소 방식을 고르고 주소를 채우지만 동의 전에는 요청하지 않는다', async () => {
    const { wrapper } = await mountWith(
      `sourceUrl=${encodeURIComponent('https://github.com/demo/study-mate')}`,
    )

    expect(wrapper.find('input[name="source"][value="URL"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="sourceUrl"]').element.value).toBe(
      'https://github.com/demo/study-mate',
    )
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    expect(analysesApi.createAnalysis).not.toHaveBeenCalled()
  })

  it('AU-1 AC18 advanced=1이면 주소를 채운 채 고급 설정(하위 폴더)을 펼친다', async () => {
    const { wrapper } = await mountWith(
      `sourceUrl=${encodeURIComponent('https://github.com/demo/study-mate')}&advanced=1`,
    )

    expect(wrapper.find('input[name="sourceUrl"]').element.value).toBe(
      'https://github.com/demo/study-mate',
    )
    expect(wrapper.find('input[name="subdir"]').exists()).toBe(true)
  })

  it('AC16 500자를 넘거나 http로 시작하지 않으면 무시한다', async () => {
    const { wrapper } = await mountWith('sourceUrl=javascript:alert(1)')

    expect(wrapper.find('input[name="source"][value="ZIP"]').element.checked).toBe(true)
    expect(wrapper.find('input[name="sourceUrl"]').exists()).toBe(false)
  })

  it('AC16 projectId가 함께 있으면 projectId가 먼저다', async () => {
    projectsApi.fetchProject.mockResolvedValue({
      id: 12,
      name: 'todo-app',
      sourceType: 'URL',
      sourceUrl: 'https://github.com/octo/todo-app',
    })
    const { wrapper } = await mountWith(
      `projectId=12&sourceUrl=${encodeURIComponent('https://github.com/demo/study-mate')}`,
    )

    expect(wrapper.find('input[name="sourceUrl"]').element.value).toBe(
      'https://github.com/octo/todo-app',
    )
  })
})

describe('AnalysisRequestView 남은 분석 횟수 (F-28a AC11)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC11 남은 분석 횟수를 제출 버튼 근처에 보인다', async () => {
    const { wrapper } = await mountRequest()
    expect(wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe(
      '오늘 분석 2회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
    )
  })

  it('AC11 0회면 안내를 보이고 입력을 채워도 제출할 수 없다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ analysis: 0 }))
    const { wrapper } = await mountRequest()

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)

    expect(wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe(
      '오늘 분석 횟수를 모두 썼어요. 내일 다시 요청할 수 있어요.',
    )
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    await submitForm(wrapper)
    expect(analysesApi.createAnalysis).not.toHaveBeenCalled()
  })

  it('AC11 202·429 뒤 사용량을 다시 불러오고 429는 서버 문구를 보인다', async () => {
    const { wrapper } = await mountRequest()
    const calls = () => vi.mocked(aiUsageApi.fetchAiUsage).mock.calls.length
    const before = calls()
    const message = '오늘 분석 요청 횟수(5회)를 모두 사용했습니다. 내일 다시 시도해 주세요.'
    analysesApi.createAnalysis.mockRejectedValue(apiError(429, { code: 'ANALYSIS_429', message }))

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(wrapper.text()).toContain(message)
    expect(calls()).toBe(before + 1)

    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 42, status: 'FETCHING' })
    await submitForm(wrapper)
    expect(calls()).toBe(before + 2)
  })

  it('AC11 다른 화면에서 받은 "다 썼음" 값이 남아 있어도 들어올 때 다시 불러와 막지 않는다 (리뷰 반영)', async () => {
    // 5번째 요청 뒤 0회로 받아 두었는데 그 분석이 실패해(FAILED는 세지 않음) 서버는 1회 남았다고 한다
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ analysis: 1 }))
    const { wrapper } = await mountAt(AnalysisRequestView, '/analyses/new', {
      beforeNavigate: () => {
        login()
        useAiUsageStore().usage = usage({ analysis: 0 })
      },
    })
    await flushPromises()

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)

    expect(wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe(
      '오늘 분석 1회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
    )
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC11 남은 횟수 줄은 라이브 영역이고 제출 버튼이 그 줄을 설명으로 가리킨다 (리뷰 반영)', async () => {
    const { wrapper } = await mountRequest()
    const note = wrapper.find('[data-remaining="ANALYSIS"]')
    expect(note.attributes('role')).toBe('status')
    expect(submitButton(wrapper).attributes('aria-describedby').split(' ')).toContain(
      note.attributes('id'),
    )
  })

  it('AC11 사용량을 못 불러오면 남은 횟수 줄만 비우고 제출은 막지 않는다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockRejectedValue(apiError(500, { message: '오류' }))
    const { wrapper } = await mountRequest()

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)

    expect(wrapper.find('[data-remaining="ANALYSIS"]').text()).toBe('')
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })
})

describe('AnalysisRequestView 빠진 것·업로드 진행률·지원 스택 (WP-4 AC10·AC13)', () => {
  const REPO = 'https://github.com/octo/todo-app'
  // UC-5 N1: 목록은 늘 있고 남은 줄(□)만 센다
  const missing = (wrapper) =>
    wrapper
      .findAll('[data-section="missing"] li[data-done="false"]')
      .map((li) => li.text().replace(/^남음: /, ''))

  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('AC13 버튼이 비활성이면 빠진 것만 목록으로 보이고 버튼이 그 목록을 가리키며, 다 채우면 사라진다', async () => {
    const { wrapper } = await mountRequest()

    expect(missing(wrapper)).toEqual([
      'ZIP 파일을 고르거나 저장소 주소를 입력하세요',
      '외부 AI 전송에 동의해 주세요',
    ])
    expect(submitButton(wrapper).attributes('aria-describedby').split(' ')).toContain(
      'missing-list',
    )
    expect(wrapper.find('#missing-list').exists()).toBe(true)

    await chooseFile(wrapper, zipFile())
    expect(missing(wrapper)).toEqual(['외부 AI 전송에 동의해 주세요'])
    const before = wrapper.findAll('[data-section="missing"] li').length
    await wrapper.find('input[name="consent"]').setValue(true)
    expect(missing(wrapper)).toEqual([])
    // UC-5 AC11: 동의를 눌러도 줄 수가 그대로다 (■로 바뀔 뿐)
    expect(wrapper.findAll('[data-section="missing"] li')).toHaveLength(before)
    expect(
      wrapper
        .find('[data-section="missing"] li[data-done="true"] [data-state-icon="done"]')
        .exists(),
    ).toBe(true)
    expect(submitButton(wrapper).attributes('aria-describedby')).toBe('ai-remaining-analysis')
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC13 저장소 주소 형식이 아니면 버튼을 막고 형식 안내를 보인다 (BE RepositoryUrl과 같은 규칙)', async () => {
    const { wrapper } = await mountRequest()
    await wrapper.find('input[name="source"][value="URL"]').setValue(true)
    await flushPromises()
    await wrapper.find('input[name="consent"]').setValue(true)

    await wrapper.find('input[name="sourceUrl"]').setValue(`${REPO}/tree/dev`)
    expect(missing(wrapper)).toEqual([
      '저장소 주소 형식이 아니에요 (예: https://github.com/owner/repo)',
    ])
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    // UX-17: 칸을 떠나면 입력칸 바로 아래에도 알리고, 고치기 시작하면 사라진다
    expect(wrapper.find('[data-error="sourceUrl"]').exists()).toBe(false)
    await wrapper.find('input[name="sourceUrl"]').trigger('blur')
    expect(wrapper.get('[data-error="sourceUrl"]').text()).toContain('저장소 주소 형식이 아니에요')

    await wrapper.find('input[name="sourceUrl"]').setValue(REPO)
    expect(wrapper.find('[data-error="sourceUrl"]').exists()).toBe(false)
    expect(missing(wrapper)).toEqual([])
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('AC13 오늘 분석 횟수를 다 썼으면 그 이유를 목록에 보인다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ analysis: 0 }))
    const { wrapper } = await mountRequest()
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)

    expect(missing(wrapper)).toEqual(['오늘 분석 횟수를 모두 썼어요 (KST 자정에 다시 열려요)'])
  })

  it('AC10 ZIP을 올리는 동안 버튼 글자에 진행률을 보인다', async () => {
    const { wrapper } = await mountRequest()
    let report
    let resolve
    analysesApi.createAnalysis.mockImplementation((_, { onUploadProgress }) => {
      report = onUploadProgress
      return new Promise((r) => (resolve = r))
    })
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    await submitForm(wrapper)

    expect(submitButton(wrapper).text()).toContain('요청 중…')
    report(45)
    await flushPromises()
    expect(submitButton(wrapper).text()).toContain('올리는 중 45%')
    expect(missing(wrapper)).toEqual([])
    resolve({ analysisId: 7, status: 'QUEUED', projectId: 1 })
    await flushPromises()
  })

  it('AC13 "분석할 수 있는 코드"를 펼치면 공통 supportedStacks 값을 보인다', async () => {
    const { wrapper } = await mountRequest()
    const section = wrapper.find('[data-section="supported-stacks"]')
    await section.find('button').trigger('click')
    await flushPromises()

    const text = wrapper.find('[data-section="supported-stacks"]').text()
    expect(text).toContain('Java · Spring Boot')
    expect(text).toContain('MyBatis XML 매퍼')
    expect(text).toContain('build.gradle')
    expect(text).toContain('그 밖의 언어(Python·Go 등)는 아직 읽지 않아요.')
    expect(text).toContain('ZIP 10MB 이하')
    expect(text).toContain('github.com·gitlab.com')
    expect(text).toContain('비공개 저장소는 주소로 받을 수 없어요')
  })
})

describe('AnalysisRequestView 나중 항목 (WP-4 AC20·AC21·AC24·AC26)', () => {
  const REPO = 'https://github.com/octo/todo-app'
  const project = {
    id: 12,
    name: 'todo-app',
    sourceType: 'URL',
    sourceUrl: REPO,
    sourceRef: null,
    sourceSubdir: null,
    createdAt: '2026-12-01T10:00:00+09:00',
    versions: [
      { id: 5, number: 2, commitSha: 'abc1234', createdAt: '2026-12-02T10:00:00+09:00' },
      { id: 4, number: 1, commitSha: 'old0000', createdAt: '2026-12-01T10:00:00+09:00' },
    ],
    analyses: [
      {
        id: 41,
        versionId: 5,
        level: 'JUNIOR',
        status: 'DONE',
        createdAt: '2026-12-02T10:00:00+09:00',
      },
      {
        id: 30,
        versionId: 4,
        level: 'JUNIOR',
        status: 'DONE',
        createdAt: '2026-12-01T10:00:00+09:00',
      },
    ],
  }

  beforeEach(() => {
    vi.resetAllMocks()
  })

  async function chooseUrl(wrapper) {
    await wrapper.find('input[name="source"][value="URL"]').setValue(true)
  }

  async function openAdvanced(wrapper) {
    await wrapper.find('[data-section="advanced-scope"] button').trigger('click')
    await flushPromises()
  }

  async function mountWithProject(p, level = 'JUNIOR') {
    projectsApi.fetchProject.mockResolvedValue(p)
    const mounted = await mountAt(AnalysisRequestView, `/analyses/new?projectId=${p.id}`, {
      beforeNavigate: () => login(level),
    })
    await flushPromises()
    return mounted
  }

  it('AC21 예상 시간이 있으면 "보통 약 n분 걸려요"를 보이고 null이면 보이지 않는다', async () => {
    analysesApi.fetchAnalysisEstimate.mockResolvedValue({ typicalSeconds: 210, sampleSize: 20 })
    const { wrapper } = await mountRequest()
    expect(wrapper.find('[data-message="estimate"]').text()).toBe('보통 약 4분 걸려요')

    analysesApi.fetchAnalysisEstimate.mockResolvedValue({ typicalSeconds: null, sampleSize: 2 })
    const second = await mountRequest()
    expect(second.wrapper.find('[data-message="estimate"]').exists()).toBe(false)
  })

  it('AC21 예상 조회가 실패해도 화면은 그대로다', async () => {
    analysesApi.fetchAnalysisEstimate.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '오류' }),
    )
    const { wrapper } = await mountRequest()

    expect(wrapper.find('[data-message="estimate"]').exists()).toBe(false)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })

  it('AC26 ZIP 방식이면 팀 프로젝트에 연결되지 않는다고 알리고, 저장소 주소면 알리지 않는다', async () => {
    const { wrapper } = await mountRequest()
    expect(wrapper.find('[data-message="zip-team"]').text()).toBe(
      'ZIP 분석은 팀 프로젝트에 연결되지 않아요. 팀과 함께 보려면 저장소 주소로 분석하세요.',
    )

    await chooseUrl(wrapper)
    expect(wrapper.find('[data-message="zip-team"]').exists()).toBe(false)
  })

  it('AC24 저장소 주소 방식에서 "고급: 브랜치·하위 폴더"를 펼치면 두 칸이 보이고 ZIP이면 없다', async () => {
    const { wrapper } = await mountRequest()
    expect(wrapper.find('[data-section="advanced-scope"]').exists()).toBe(false)

    await chooseUrl(wrapper)
    const section = wrapper.find('[data-section="advanced-scope"]')
    expect(section.text()).toContain('고급: 브랜치·하위 폴더')
    await openAdvanced(wrapper)

    expect(wrapper.find('input[name="branch"]').exists()).toBe(true)
    expect(wrapper.find('input[name="subdir"]').exists()).toBe(true)
  })

  it('AC24 형식이 틀리면 칸 아래에 알리고 버튼을 막으며, 맞으면 정리한 값을 보낸다', async () => {
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 9, status: 'QUEUED', projectId: 1 })
    const { wrapper } = await mountRequest()
    await chooseUrl(wrapper)
    await wrapper.find('input[name="sourceUrl"]').setValue(REPO)
    await wrapper.find('input[name="consent"]').setChecked(true)
    await openAdvanced(wrapper)

    await wrapper.find('input[name="branch"]').setValue('dev..x')
    await wrapper.find('input[name="subdir"]').setValue('../etc')
    expect(wrapper.find('[data-error="branch"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="subdir"]').exists()).toBe(true)
    expect(submitButton(wrapper).attributes()).toHaveProperty('disabled')
    expect(wrapper.find('[data-section="missing"]').text()).toContain('브랜치·폴더 형식')

    await wrapper.find('input[name="branch"]').setValue(' dev ')
    await wrapper.find('input[name="subdir"]').setValue('/backend/')
    expect(wrapper.find('[data-error="branch"]').exists()).toBe(false)
    await submitForm(wrapper)

    expect(analysesApi.createAnalysis).toHaveBeenCalledWith(
      {
        sourceUrl: REPO,
        level: 'JUNIOR',
        consent: true,
        fullAnalysis: true,
        branch: 'dev',
        subdir: 'backend',
      },
      expect.any(Object),
    )
  })

  it('AC24 서버가 details.branch를 주면 그 칸 아래에 보인다', async () => {
    analysesApi.createAnalysis.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { branch: '브랜치 이름 형식이 올바르지 않아요.' },
      }),
    )
    const { wrapper } = await mountRequest()
    await chooseUrl(wrapper)
    await wrapper.find('input[name="sourceUrl"]').setValue(REPO)
    await wrapper.find('input[name="consent"]').setChecked(true)
    await openAdvanced(wrapper)
    await wrapper.find('input[name="branch"]').setValue('dev')
    await submitForm(wrapper)

    expect(wrapper.find('[data-error="branch"]').text()).toBe('브랜치 이름 형식이 올바르지 않아요.')
  })

  it('AC24 ?projectId= 프로젝트의 조합을 읽기 전용으로 보이고 그대로 보낸다', async () => {
    analysesApi.createAnalysis.mockResolvedValue({ analysisId: 9, status: 'QUEUED', projectId: 12 })
    const scoped = { ...project, name: 'todo-app (dev)', sourceRef: 'dev', sourceSubdir: 'backend' }
    const { wrapper } = await mountWithProject(scoped)

    expect(wrapper.find('[data-section="project"]').text()).toContain(
      'dev 브랜치의 최신 커밋을 받아요.',
    )
    await openAdvanced(wrapper)
    const branch = wrapper.find('input[name="branch"]')
    expect(branch.element.value).toBe('dev')
    expect(branch.attributes()).toHaveProperty('readonly')
    expect(wrapper.find('input[name="subdir"]').element.value).toBe('backend')

    await wrapper.find('input[name="consent"]').setChecked(true)
    await submitForm(wrapper)
    expect(analysesApi.createAnalysis.mock.calls[0][0]).toEqual({
      sourceUrl: REPO,
      level: 'JUNIOR',
      consent: true,
      fullAnalysis: true,
      projectId: 12,
      branch: 'dev',
      subdir: 'backend',
    })
  })

  it('AC20 프로젝트가 최신 커밋을 이미 같은 수준으로 분석했으면 요청 전에 안내와 그 분석 링크를 보인다', async () => {
    projectsApi.fetchLatestCommit.mockResolvedValue({
      status: 'UP_TO_DATE',
      latest: { sha: 'abc1234', message: null, committedAt: null },
      analyzedSha: 'abc1234',
      checkedAt: null,
    })
    const { wrapper } = await mountWithProject(project, 'JUNIOR')

    const note = wrapper.find('[data-message="same-commit"]')
    expect(note.text()).toContain(
      '이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 지금 요청해도 이전 설명을 다시 써요',
    )
    expect(note.find('a').attributes('href')).toBe('/analyses/41')

    // 수준을 바꾸면 안내가 사라진다 (분석은 막지 않는다)
    await wrapper.find('input[name="level"][value="SENIOR"]').setValue(true)
    expect(wrapper.find('[data-message="same-commit"]').exists()).toBe(false)
  })

  it('AC20 새 커밋이 있으면 안내가 없다', async () => {
    projectsApi.fetchLatestCommit.mockResolvedValue({
      status: 'NEW_COMMIT',
      latest: { sha: 'new9999', message: null, committedAt: null },
      analyzedSha: 'abc1234',
      checkedAt: null,
    })
    const { wrapper } = await mountWithProject(project, 'JUNIOR')

    expect(wrapper.find('[data-message="same-commit"]').exists()).toBe(false)
  })
})

describe('AnalysisRequestView 물음길 (NU-1e AC-E6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('NU1e AC-E6 입력 방식·설명 수준은 고르는 카드형 라디오이고, 수준 카드는 이름과 설명을 함께 보인다', async () => {
    const { wrapper } = await mountRequest('JUNIOR')

    const sources = wrapper.findAll('input[type="radio"][name="source"]')
    expect(sources).toHaveLength(2)
    const levels = wrapper.findAll('input[type="radio"][name="level"]')
    expect(levels).toHaveLength(3)
    for (const input of [...sources, ...levels]) {
      // 카드 = 라디오를 감싼 label (누르는 곳이 카드 전체)
      expect(input.element.closest('label')).not.toBeNull()
    }
    const junior = wrapper.get('input[name="level"][value="JUNIOR"]').element.closest('label')
    expect(junior.querySelector('b').textContent).toBe('주니어')
    expect(junior.querySelector('small').textContent.trim()).not.toBe('')
    // 고른 카드는 checked로 모양이 바뀐다 (has-[:checked])
    expect(junior.className).toContain('has-[:checked]:border-evidence')
  })

  it('NU1e AC-E6 오른쪽 열에 "요청 전에 확인" 목록과 "분석할 수 있는 코드"를 두고, 버튼은 그 목록을 가리킨다 (NU-3 AC25: 좁으면 목록이 버튼 바로 위)', async () => {
    const { wrapper } = await mountRequest()

    const aside = wrapper.get('aside[aria-labelledby="request-check-heading"]')
    expect(aside.get('h2').text()).toBe('요청 전에 확인')
    expect(aside.find('#missing-list[data-section="missing"]').exists()).toBe(true)
    // UX-17 시안 Analyze: 왼쪽 고르기, 오른쪽 짙은 판에서 동의·빠진 것·요청까지 끝낸다. 좁으면 이 순서로 쌓인다
    expect(wrapper.get('form').classes()).toContain('lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)]')
    expect(aside.find('input[name="consent"]').exists()).toBe(true)
    expect(aside.element.contains(submitButton(wrapper).element)).toBe(true)
    const order = wrapper
      .get('form')
      .findAll(':scope > *')
      .map((el) => el.element)
    const stacks = wrapper.get('[data-section="supported-stacks"]').element.closest('section')
    expect(order.indexOf(aside.element)).toBe(1)
    expect(order.indexOf(stacks)).toBe(2)
    expect(submitButton(wrapper).attributes('aria-describedby').split(' ')).toContain(
      'missing-list',
    )
  })

  it('UX-5 파일 칸은 영어 기본 모양 대신 한국어 버튼이고, 고르면 파일 이름·크기를 보인다', async () => {
    const { wrapper } = await mountRequest()
    const button = wrapper.get('[data-role="file-button"]')

    expect(button.text()).toBe('ZIP 파일 고르기')
    expect(button.find('input[name="file"]').classes()).toContain('opacity-0')
    // 보이는 글은 입력의 이름에 겹쳐 읽히지 않는다
    expect(button.get('span[aria-hidden="true"]').text()).toBe('ZIP 파일 고르기')
    expect(wrapper.get('[data-field="file-name"]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.get('[data-field="file-name"]').text()).toBe('아직 고른 파일이 없어요')

    await chooseFile(wrapper, zipFile('todo-app.zip', 3 * 1024 * 1024))
    expect(button.text()).toBe('다른 파일 고르기')
    expect(wrapper.get('[data-field="file-name"]').text()).toBe('todo-app.zip · 3.0MB')

    await chooseFile(wrapper, zipFile('tiny.zip', 2048))
    expect(wrapper.get('[data-field="file-name"]').text()).toBe('tiny.zip · 2KB')
  })

  it('NU1e AC-E6 장면 2 선택자(파일 칸·동의·"분석 요청" 버튼)를 그대로 둔다', async () => {
    const { wrapper } = await mountRequest()

    expect(wrapper.find('input[name="file"][type="file"]').exists()).toBe(true)
    expect(wrapper.find('input[name="consent"][type="checkbox"]').exists()).toBe(true)
    expect(submitButton(wrapper).text()).toBe('분석 요청')
  })
})

describe('AnalysisRequestView NU-3 (AC23·AC25)', () => {
  const rows = (wrapper) =>
    wrapper.findAll('[data-section="missing"] li').map((li) => li.attributes('data-row'))

  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('NU3_AC23 팀이 없는 회원은 ZIP을 골라도 팀 프로젝트 연결 안내를 보지 않는다', async () => {
    vi.mocked(teamsApi.fetchMyTeams).mockResolvedValue([])
    const { wrapper } = await mountRequest()

    expect(teamsApi.fetchMyTeams).toHaveBeenCalledTimes(1)
    await chooseFile(wrapper, zipFile())
    expect(wrapper.find('[data-message="zip-team"]').exists()).toBe(false)
  })

  it('NU3_AC23 팀 목록을 불러오는 동안에는 안내를 그리지 않는다 (팀 없는 회원에게 잠깐 보였다 사라지지 않게)', async () => {
    let resolve
    vi.mocked(teamsApi.fetchMyTeams).mockReturnValue(new Promise((r) => (resolve = r)))
    const { wrapper } = await mountRequest()
    expect(wrapper.find('[data-message="zip-team"]').exists()).toBe(false)

    resolve([{ id: 3, name: '스터디' }])
    await flushPromises()
    expect(wrapper.find('[data-message="zip-team"]').exists()).toBe(true)
  })

  it('NU3_AC23 팀이 있는 회원은 지금처럼 ZIP 방식에서 안내를 본다', async () => {
    vi.mocked(teamsApi.fetchMyTeams).mockResolvedValue([{ id: 3, name: '스터디' }])
    const { wrapper } = await mountRequest()

    expect(wrapper.find('[data-message="zip-team"]').text()).toContain(
      'ZIP 분석은 팀 프로젝트에 연결되지 않아요',
    )
  })

  it('NU3_AC23 팀 목록을 못 불러오면 안내를 그대로 보인다 (안전한 쪽)', async () => {
    vi.mocked(teamsApi.fetchMyTeams).mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '오류' }),
    )
    const { wrapper } = await mountRequest()

    expect(wrapper.find('[data-message="zip-team"]').exists()).toBe(true)
  })

  it('NU3_AC25 "요청 전에 확인"은 코드 위치 · 설명 수준 · 코드 전송 동의 순서이고, 모두 ■이면 "요청할 수 있어요"를 보인다', async () => {
    const { wrapper } = await mountRequest('JUNIOR')

    expect(rows(wrapper)).toEqual(['source', 'level', 'consent'])
    const level = wrapper.get('[data-section="missing"] li[data-row="level"]')
    expect(level.attributes('data-done')).toBe('true')
    expect(level.text()).toContain('설명 수준: 주니어')
    expect(wrapper.find('[data-message="ready"]').exists()).toBe(false)

    await wrapper.find('input[name="level"][value="SENIOR"]').setValue(true)
    expect(wrapper.get('li[data-row="level"]').text()).toContain('설명 수준: 숙련')

    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)
    expect(wrapper.get('[data-message="ready"]').text()).toBe('요청할 수 있어요')
    // 목록 아래에 온다
    const list = wrapper.get('#missing-list').element
    expect(list.nextElementSibling).toBe(wrapper.get('[data-message="ready"]').element)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })

  it('NU3_AC25 고른 수준이 목록에 없는 값이면 설명 수준 줄이 □이고 버튼을 막는다', async () => {
    const { wrapper } = await mountRequest('UNKNOWN')
    await chooseFile(wrapper, zipFile())
    await wrapper.find('input[name="consent"]').setValue(true)

    const level = wrapper.get('li[data-row="level"]')
    expect(level.attributes('data-done')).toBe('false')
    expect(level.text()).toContain('설명 수준을 골라 주세요')
    expect(submitButton(wrapper).attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="ready"]').exists()).toBe(false)

    await wrapper.find('input[name="level"][value="BEGINNER"]').setValue(true)
    expect(submitButton(wrapper).attributes('disabled')).toBeUndefined()
  })
})

describe('AnalysisRequestView 전송 범위 문구 (#544)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('#544 동의 안내는 실제 전송 범위대로 선정 파일(설정 파일 포함)은 비밀 값만 가린 원문, 모든 파일 해설의 값 제거 대상·Gemini 미리 임베딩, 끈 뒤에도 나가는 경로, 읽지 않는 파일을 밝힌다', async () => {
    const { wrapper } = await mountRequest()
    const notice = wrapper.get('[data-role="transfer-notice"]')
    const text = notice.text()
    // 훑기 쉽게 항목으로 나눈다 (분석 · 모든 파일 해설 · 묻기·AI 설명 받기 · 읽지 않는 것 · 장애 때)
    expect(notice.findAll('li').length).toBeGreaterThanOrEqual(5)

    // 자세히 설명할 파일: 설정 파일도 포함될 수 있고 비밀로 보이는 값만 가린다
    expect(text).toContain('선정한 주요 파일이 외부 AI 모델(OpenAI)로 전송돼요')
    expect(text).toContain(
      'application.yml·build.gradle·package.json 같은 설정 파일도 포함될 수 있어요',
    )
    expect(text).toContain('비밀로 보이는 값만 가린 원문')
    // 모든 파일 해설: 나머지 파일, 값을 모두 지우는 것은 정해진 형식뿐, 분석 뒤 Gemini 임베딩
    expect(text).toContain('모든 파일 해설을 켜면 나머지 코드 파일도')
    expect(text).toContain(
      'yml·yaml·properties·application*.json 파일과 vite.config.js처럼 이름에 .config.가 든 파일은 값을 모두 지우고 키 이름만 보내요',
    )
    expect(text).toContain('그 밖의 파일(package.json·build.gradle 등)은 비밀로 보이는 값만 가려요')
    expect(text).toContain(
      '설정 파일을 뺀 코드 조각과 파일 요약을 Google Gemini 임베딩으로 미리 보내요',
    )
    // 꺼도 나가는 경로: 묻기 탭 답변·AI 설명 받기
    expect(text).toContain('묻기 탭 답변')
    expect(text).toContain('AI 설명 받기')
    // 아예 읽지 않는 것
    expect(text).toContain('.env·키 파일(.pem 등)·숨은 폴더는 아예 읽지 않아요')
    // 넓게 읽히던 예전 문장은 없다
    expect(text).not.toContain('설정 파일은 값을 지운 채 이름만 보내요')
  })

  it('#544 모든 파일 해설을 끈 안내는 "분석 때는" 선정 파일만 보낸다고 범위를 한정한다', async () => {
    const { wrapper } = await mountRequest()
    await wrapper.find('input[name="fullAnalysis"]').setValue(false)
    const hint = wrapper.text()
    expect(hint).toContain('분석 때는 자세히 설명할 파일만 보내요')
  })
})
