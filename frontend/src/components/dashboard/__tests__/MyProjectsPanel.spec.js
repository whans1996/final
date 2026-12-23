import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import MyProjectsPanel from '@/components/dashboard/MyProjectsPanel.vue'
import * as usersApi from '@/api/users'
import * as analysesApi from '@/api/analyses'
import { resetJourneys } from '@/composables/useJourney'

vi.mock('@/api/users')
vi.mock('@/api/analyses')

function journey(next, done = {}) {
  return {
    read: { done: !!done.read },
    organize: { done: !!done.organize },
    solve: { done: !!done.solve },
    speak: { done: !!done.speak },
    next,
  }
}

function project(projectId, partial = {}) {
  return {
    projectId,
    projectName: `project${projectId}`,
    analysisId: 100 + projectId,
    analysisStatus: 'DONE',
    questionCount: 8,
    answeredCount: 5,
    goodCount: 2,
    ...partial,
  }
}

async function mountPanel() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: { render: () => null } },
      { path: '/:p(.*)*', component: { render: () => null } },
    ],
  })
  await router.push('/dashboard')
  await router.isReady()
  const wrapper = mount(MyProjectsPanel, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

function apiError(message) {
  return Object.assign(new Error('fail'), {
    response: { status: 500, data: { code: 'COMMON_500', message } },
  })
}

describe('MyProjectsPanel (NU-3 C3 내 프로젝트)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    resetJourneys()
    analysesApi.fetchJourney.mockRejectedValue(apiError('진행 없음'))
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [
        project(1),
        project(2, {
          analysisStatus: 'EXPLAINING',
          questionCount: 0,
          answeredCount: 0,
          goodCount: 0,
        }),
        project(3, { analysisStatus: 'FAILED' }),
      ],
    })
  })

  it('AC17 설명 준비도를 한 번(limit 10, UX-17 AC35) 불러 최근 프로젝트 최대 3개를 행으로 보인다', async () => {
    const wrapper = await mountPanel()

    expect(usersApi.fetchInterviewReadiness).toHaveBeenCalledTimes(1)
    expect(usersApi.fetchInterviewReadiness.mock.calls[0][0]).toEqual({ limit: 10 })
    expect(wrapper.get('h2').text()).toBe('내 프로젝트')
    const rows = wrapper.findAll('[data-project-row]')
    expect(rows.map((r) => r.attributes('data-project-row'))).toEqual(['1', '2', '3'])
    expect(rows[0].text()).toContain('project1')
  })

  it('AC17 행마다 최근 분석 상태가 분석 결과 링크로 보인다', async () => {
    const wrapper = await mountPanel()
    const rows = wrapper.findAll('[data-project-row]')

    const status = rows[0].get('[data-action="open-analysis"]')
    expect(status.attributes('href')).toBe('/analyses/101')
    expect(status.text()).toContain('분석 완료')
    expect(rows[1].get('[data-action="open-analysis"]').text()).toContain('설명 생성 중')
    expect(rows[2].get('[data-action="open-analysis"]').text()).toContain('분석 실패')
  })

  it('AC17 설명 준비도는 "질문 n · 답한 질문 m · 잘 답한 질문 k"와 막대 하나, "면접 연습 →"이다', async () => {
    const wrapper = await mountPanel()
    const row = wrapper.findAll('[data-project-row]')[0]

    expect(row.get('[data-role="readiness"]').text()).toBe('질문 8 · 답한 질문 5 · 잘 답한 질문 2')
    const bars = row.findAll('[role="progressbar"]')
    expect(bars).toHaveLength(1)
    expect(bars[0].attributes('aria-valuemax')).toBe('8')
    expect(bars[0].attributes('aria-valuenow')).toBe('2')
    expect(bars[0].attributes('aria-valuetext')).toBe('질문 8개 중 답한 질문 5개, 잘 답한 질문 2개')
    expect(row.get('[data-role="answered-fill"]').attributes('style')).toContain('width: 63%')
    expect(row.get('[data-role="good-fill"]').attributes('style')).toContain('width: 25%')

    const practice = row.get('[data-action="practice-interview"]')
    expect(practice.text()).toBe('면접 연습 →')
    expect(practice.attributes('href')).toBe('/projects/1/interview')
  })

  it('AC17 질문이 없는 끝난 프로젝트는 막대 없이 "면접 준비 →"다 (AU-1 AC58)', async () => {
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [project(2, { questionCount: 0 })],
    })
    const wrapper = await mountPanel()
    const row = wrapper.get('[data-project-row]')

    expect(row.find('[role="progressbar"]').exists()).toBe(false)
    expect(row.find('[data-action="practice-interview"]').exists()).toBe(false)
    const make = row.get('[data-action="make-questions"]')
    expect(make.text()).toBe('면접 준비 →')
    expect(make.attributes('href')).toBe('/projects/2/interview')
  })

  it('AU-1 AC59 진행 중이거나 실패한 분석에는 면접 준비 링크가 없다', async () => {
    const wrapper = await mountPanel()
    const rows = wrapper.findAll('[data-project-row]')
    for (const row of rows.slice(1)) {
      expect(row.find('[data-action="make-questions"]').exists()).toBe(false)
      expect(row.find('[data-action="practice-interview"]').exists()).toBe(false)
    }
  })

  it('AC17 분석이 없는 프로젝트는 상태 링크 대신 "분석 없음"', async () => {
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [project(4, { analysisId: null, analysisStatus: null })],
    })
    const wrapper = await mountPanel()
    const row = wrapper.get('[data-project-row]')

    expect(row.find('[data-action="open-analysis"]').exists()).toBe(false)
    expect(row.text()).toContain('분석 없음')
  })

  it('AC17 "내 프로젝트 전체" 링크는 /analyses다', async () => {
    const wrapper = await mountPanel()

    const all = wrapper.get('[data-action="all-projects"]')
    expect(all.text()).toBe('내 프로젝트 전체')
    expect(all.attributes('href')).toBe('/analyses')
  })

  it('AC17 프로젝트가 없으면 "첫 분석을 요청해 보세요"와 분석 요청 링크', async () => {
    usersApi.fetchInterviewReadiness.mockResolvedValue({ projects: [] })
    const wrapper = await mountPanel()

    expect(wrapper.findAll('[data-project-row]')).toHaveLength(0)
    const empty = wrapper.get('[data-message="projects-empty"]')
    expect(empty.text()).toContain('첫 분석을 요청해 보세요')
    expect(empty.get('a').attributes('href')).toBe('/analyses/new')
    // 주 버튼(BaseButton)이 아니라 글자 링크다 (AC15 주 버튼은 오늘의 길 하나)
    expect(empty.find('[data-variant]').exists()).toBe(false)
  })

  it('AC17 불러오는 동안 글자 한 줄을 보인다', async () => {
    usersApi.fetchInterviewReadiness.mockReturnValue(new Promise(() => {}))
    const wrapper = await mountPanel()

    expect(wrapper.get('[role="status"]').text()).toBe('불러오는 중…')
  })

  it('AC17 실패하면 이 구역에만 오류와 다시 시도가 보이고, 누르면 다시 부른다', async () => {
    usersApi.fetchInterviewReadiness
      .mockRejectedValueOnce(apiError('준비도 오류'))
      .mockResolvedValueOnce({ projects: [project(1)] })
    const wrapper = await mountPanel()

    expect(wrapper.get('[role="alert"]').text()).toBe('준비도 오류')
    await wrapper.get('[data-action="retry-projects"]').trigger('click')
    await flushPromises()

    expect(usersApi.fetchInterviewReadiness).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-project-row]')).toHaveLength(1)
  })

  it('UX-7 AC63 끝난 분석 행은 학습 길 지금 단계와 다음 할 일 링크를 보인다', async () => {
    analysesApi.fetchJourney.mockImplementation(async (id) =>
      id === 101
        ? journey({ kind: 'FILE', targetId: 31, name: 'src/AuthController.java' })
        : journey({ kind: 'QUIZ' }, { read: true, organize: true }),
    )
    usersApi.fetchInterviewReadiness.mockResolvedValue({
      projects: [project(1), project(2), project(3, { analysisStatus: 'FAILED' })],
    })
    const wrapper = await mountPanel()
    const rows = wrapper.findAll('[data-project-row]')

    // DONE 분석만 부른다 (실패한 행은 부르지 않는다)
    expect(analysesApi.fetchJourney.mock.calls.map((c) => c[0]).sort()).toEqual([101, 102])
    expect(rows[0].get('[data-role="journey-step"]').text()).toBe('지금 단계: 읽기')
    const next = rows[0].get('[data-action="journey-next"]')
    expect(next.text()).toBe('AuthController.java 읽기 →')
    expect(next.attributes('href')).toBe('/analyses/101/map?tab=files&file=31')
    expect(rows[1].get('[data-role="journey-step"]').text()).toBe('지금 단계: 풀어 보기')
    expect(rows[1].get('[data-action="journey-next"]').attributes('href')).toBe(
      '/analyses/102/learn?tab=quiz',
    )
    expect(rows[2].find('[data-role="journey-line"]').exists()).toBe(false)
    expect(wrapper.emitted('loaded')[0][0]).toHaveLength(3)
  })

  it('UX-7 AC63 학습 길을 못 불러오면 그 줄만 숨기고 행은 그대로다', async () => {
    const wrapper = await mountPanel()
    const rows = wrapper.findAll('[data-project-row]')

    expect(rows).toHaveLength(3)
    expect(wrapper.find('[data-role="journey-line"]').exists()).toBe(false)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(rows[0].get('[data-role="readiness"]').exists()).toBe(true)
  })
})
