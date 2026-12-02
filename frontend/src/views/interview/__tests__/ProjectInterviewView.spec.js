import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ProjectInterviewView from '@/views/interview/ProjectInterviewView.vue'
import * as projectsApi from '@/api/projects'
import * as interviewsApi from '@/api/interviews'
import { useAuthStore } from '@/stores/auth'
import { apiError, mountAt, untilAborted } from '@/views/__tests__/viewTestUtils'
import { projectDetail } from '@/views/project/__tests__/fixtures'
import { doneInterview } from '@/components/interview/__tests__/fixtures'

vi.mock('@/api/projects')
vi.mock('@/api/interviews')

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

async function mountView(path = '/projects/12/interview') {
  const mounted = await mountAt(ProjectInterviewView, path, { beforeNavigate: login })
  await flushPromises()
  return mounted
}

const analysis = (id, versionId, level, status, createdAt) => ({
  id,
  versionId,
  level,
  status,
  quizStatus: null,
  title: 'todo-app',
  createdAt,
})

/** 버전 3(DONE JUNIOR, DONE SENIOR — SENIOR가 나중), 버전 2(DONE BEGINNER), 버전 3의 FAILED (AC17). */
const threeVersions = () =>
  projectDetail({
    versions: [
      { id: 33, number: 3, commitSha: null, commitMessage: null, committedAt: null, createdAt: '' },
      { id: 32, number: 2, commitSha: null, commitMessage: null, committedAt: null, createdAt: '' },
    ],
    analyses: [
      analysis(201, 33, 'JUNIOR', 'DONE', '2026-12-01T10:00:00+09:00'),
      analysis(202, 33, 'SENIOR', 'DONE', '2026-12-01T11:00:00+09:00'),
      analysis(203, 33, 'BEGINNER', 'FAILED', '2026-12-01T12:00:00+09:00'),
      analysis(190, 32, 'BEGINNER', 'DONE', '2026-11-30T10:00:00+09:00'),
    ],
  })

describe('ProjectInterviewView (I-1b AC17)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
  })

  it('AC17 DONE 분석 중 버전이 가장 크고 나중에 요청한 분석을 기본으로 골라 그 면접 준비를 보인다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView()

    expect(projectsApi.fetchProject).toHaveBeenCalledWith(12, { signal: expect.any(AbortSignal) })
    expect(wrapper.find('h1').text()).toBe('todo-app 면접 준비')
    const select = wrapper.find('[data-select="analysis"]')
    expect(select.findAll('option').map((o) => [o.attributes('value'), o.text()])).toEqual([
      ['202', 'v3 · 숙련'],
      ['201', 'v3 · 주니어'],
      ['190', 'v2 · 입문'],
    ])
    expect(select.element.value).toBe('202')
    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(202, {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.find('[data-action="analysis"]').attributes('href')).toBe('/analyses/202')
    expect(wrapper.find('[data-action="project"]').attributes('href')).toBe('/projects/12')
  })

  it('AC17 분석을 바꾸면 주소 analysisId가 바뀌고 그 분석의 면접 준비를 연다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper, router } = await mountView()

    await wrapper.find('[data-select="analysis"]').setValue('190')
    await flushPromises()

    expect(router.currentRoute.value.query.analysisId).toBe('190')
    expect(interviewsApi.fetchInterview).toHaveBeenLastCalledWith(190, {
      signal: expect.any(AbortSignal),
    })
    // 근거 칩은 분석 파일 탭으로 간다
    expect(wrapper.find('[data-evidence]').attributes('href')).toBe(
      '/analyses/190?tab=files&file=101&lines=12-30',
    )
  })

  it('AC17 주소의 analysisId가 이 프로젝트의 DONE 분석이면 유지하고 아니면 기본값이다', async () => {
    projectsApi.fetchProject.mockResolvedValue(threeVersions())
    const { wrapper } = await mountView('/projects/12/interview?analysisId=201')
    expect(wrapper.find('[data-select="analysis"]').element.value).toBe('201')

    const { wrapper: failed } = await mountView('/projects/12/interview?analysisId=203')
    expect(failed.find('[data-select="analysis"]').element.value).toBe('202')

    const { wrapper: others } = await mountView('/projects/12/interview?analysisId=999')
    expect(others.find('[data-select="analysis"]').element.value).toBe('202')
  })

  it('AC17 DONE 분석이 없으면 안내와 프로젝트 링크를 보인다', async () => {
    projectsApi.fetchProject.mockResolvedValue(
      projectDetail({
        analyses: [analysis(301, 31, 'JUNIOR', 'EXPLAINING', '2026-12-01T10:00:00+09:00')],
      }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-message="no-done"]').text()).toContain('아직 완료된 분석이 없어요')
    expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()
  })

  it('AC17 없는 프로젝트면 "프로젝트를 찾을 수 없어요"', async () => {
    projectsApi.fetchProject.mockRejectedValue(
      apiError(404, { code: 'PROJECT_404', message: '프로젝트를 찾을 수 없습니다.' }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-message="not-found"]').text()).toBe('프로젝트를 찾을 수 없어요.')
  })

  it('AC17 다른 프로젝트로 옮기면 이전 조회를 취소하고 늦은 응답을 버린다', async () => {
    projectsApi.fetchProject
      .mockImplementationOnce(untilAborted)
      .mockResolvedValue(projectDetail({ id: 13, name: 'shop' }))
    const { wrapper, router } = await mountView()

    await router.push('/projects/13/interview')
    await flushPromises()

    expect(projectsApi.fetchProject.mock.calls[0][1].signal.aborted).toBe(true)
    expect(wrapper.find('h1').text()).toBe('shop 면접 준비')
  })
})
