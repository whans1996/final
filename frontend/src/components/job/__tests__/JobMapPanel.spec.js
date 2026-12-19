import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import JobMapPanel from '@/components/job/JobMapPanel.vue'
import * as jobsApi from '@/api/jobs'
import * as usersApi from '@/api/users'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as conceptsApi from '@/api/concepts'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { EMPTY_MAP, jobMap, jobs, postings, recommendations } from './fixtures'

vi.mock('@/api/jobs')
vi.mock('@/api/users')
vi.mock('@/api/reviewPlans')
vi.mock('@/api/concepts')

function stubWide() {
  vi.stubGlobal(
    'matchMedia',
    vi.fn((query) => ({
      matches: true,
      media: query,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    })),
  )
}

let wrapper
async function mountPanel(path = '/dashboard') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<div />' } }],
  })
  await router.push(path)
  wrapper = mount(JobMapPanel, { attachTo: document.body, global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

const panel = () => document.querySelector('[data-popover-panel]')

async function openStation(code) {
  await wrapper.find(`[data-station="${code}"] button[data-action="open-station"]`).trigger('click')
  await flushPromises()
  await nextTick()
}

async function openPostings() {
  await wrapper.find('[data-section="job-postings"] button').trigger('click')
  await flushPromises()
}

describe('JobMapPanel 직무 역량 지도 (WP-8 AC22·AC23·AC26)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    stubWide()
    jobsApi.fetchJobs.mockResolvedValue(jobs())
    jobsApi.fetchJobMap.mockResolvedValue(jobMap())
    jobsApi.fetchJobRecommendations.mockResolvedValue(recommendations())
    jobsApi.fetchJobPostings.mockResolvedValue(postings())
  })
  afterEach(() => {
    wrapper?.unmount()
    vi.unstubAllGlobals()
    document.body.innerHTML = ''
  })

  it('AC22 희망 직무 지도를 불러와 역을 순서대로 점으로 그리고 상태를 모양과 글자로 보인다', async () => {
    await mountPanel()

    expect(jobsApi.fetchJobMap).toHaveBeenCalledWith(undefined, expect.anything())
    const stations = wrapper.findAll('[data-station]')
    expect(stations.map((s) => s.attributes('data-status'))).toEqual([
      'DONE',
      'IN_PROGRESS',
      'NO_CARDS',
      'NOT_STARTED',
    ])
    const shapes = wrapper
      .findAll('[data-station] [data-dot]')
      .map((d) => d.attributes('data-shape'))
    expect(shapes).toEqual(['filled', 'half', 'dashed', 'empty'])
    // 색만으로 알리지 않는다: 역마다 상태 글자가 있다
    expect(stations[0].text()).toContain('완료')
    expect(stations[1].text()).toContain('진행 중')
    expect(stations[2].text()).toContain('카드 준비 중')
    expect(stations[3].text()).toContain('시작 전')
    // 환승역은 다른 모양(두 겹 테두리)과 글자
    expect(stations[3].attributes('data-related')).toBe('true')
    expect(stations[3].find('[data-dot]').attributes('data-double')).toBe('true')
    expect(stations[3].text()).toContain('환승')
    expect(stations[0].find('[data-dot]').attributes('data-double')).toBeUndefined()
  })

  it('AC22 위에 요약 한 줄("4역 중 1역 완료 · 다음 역: SQL활용")이 있다', async () => {
    await mountPanel()

    expect(wrapper.find('[data-role="job-map-summary"]').text()).toBe(
      '4역 중 1역 완료 · 다음 역: SQL활용',
    )
    expect(wrapper.text()).toContain('DB 엔지니어')
  })

  it('AC22 역을 누르면 팝오버에 학습 수·오답 배지·카드 보기·복습 계획에 담기가 있다', async () => {
    reviewPlansApi.addNcsUnitPlans.mockResolvedValue({
      added: [{ id: 1 }, { id: 2 }],
      skippedLearned: 2,
      skippedPlanned: 1,
      remaining: 3,
    })
    await mountPanel()

    await openStation('2001020413_19v4')

    const box = panel()
    expect(box.textContent).toContain('SQL활용')
    expect(box.textContent).toContain('DB엔지니어링')
    expect(box.textContent).toContain('2/4장 학습')
    expect(box.querySelector('[data-role="wrong-badge"]').textContent).toContain('오답 2')
    expect(box.querySelector('a[data-action="open-ncs-cards"]').getAttribute('href')).toBe(
      '/concepts?ncsUnit=2001020413_19v4',
    )

    box.querySelector('button[data-action="add-ncs-plans"]').click()
    await flushPromises()

    expect(reviewPlansApi.addNcsUnitPlans).toHaveBeenCalledWith('2001020413_19v4')
    const result = panel().querySelector('[data-role="ncs-result"]').textContent
    expect(result).toContain('2장을 담았어요.')
    expect(result).toContain('학습함 2장·이미 계획 1장은 건너뛰었어요.')
    expect(result).toContain('남은 카드 3장 · 다시 누르면 이어서 담아요.')
  })

  it('AC22 복습 계획 담기가 실패하면 서버 message를 보인다', async () => {
    reviewPlansApi.addNcsUnitPlans.mockRejectedValue(
      apiError(404, { code: 'NCS_404', message: '능력단위를 찾을 수 없어요.' }),
    )
    await mountPanel()
    await openStation('2001020413_19v4')

    panel().querySelector('button[data-action="add-ncs-plans"]').click()
    await flushPromises()

    expect(panel().querySelector('[role="alert"]').textContent).toContain(
      '능력단위를 찾을 수 없어요.',
    )
  })

  it('UC-8 AC9 역을 열면 그 능력단위 카드 5장을 난이도 → 이름 순과 학습 상태 글자로 보이고, 다시 열면 다시 읽지 않는다', async () => {
    const card = (id, name, difficulty, learningStatus = null) => ({
      id,
      name,
      difficulty,
      learningStatus,
    })
    conceptsApi.fetchConcepts.mockResolvedValue({
      items: [
        card(1, '다', 'SENIOR'),
        card(2, '나', 'BEGINNER', 'LEARNED'),
        card(3, '가', 'BEGINNER'),
        card(4, '라', 'JUNIOR'),
        card(5, '마', 'JUNIOR'),
        card(6, '바', 'BEGINNER'),
      ],
      page: 1,
      size: 50,
      total: 6,
    })
    await mountPanel()

    await openStation('2001020413_19v4')

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledWith(
      expect.objectContaining({ ncsUnit: '2001020413_19v4' }),
    )
    const list = panel().querySelector('[data-role="station-cards"]')
    const names = [...list.querySelectorAll('a[data-action="open-station-card"]')].map((a) =>
      a.textContent.trim(),
    )
    expect(names).toEqual(['가', '나', '바', '라', '마'])
    expect(list.querySelector('a').getAttribute('href')).toBe('/concepts/3')
    expect(list.textContent).toContain('학습함')
    expect(panel().querySelector('[data-action="open-ncs-cards"]').textContent).toContain(
      '전체 6장',
    )

    await openStation('2001020413_19v4') // 닫기
    await openStation('2001020413_19v4') // 다시 열기
    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(1)
  })

  it('UC-8 AC9 카드를 못 읽으면 안내와 기존 카드 보기 링크만, 카드 없는 역은 읽지 않는다', async () => {
    conceptsApi.fetchConcepts.mockRejectedValue(new Error('boom'))
    await mountPanel()

    await openStation('2001020413_19v4')

    const box = panel()
    expect(box.querySelector('[data-role="station-cards-error"]').textContent).toContain(
      '카드를 불러오지 못했어요',
    )
    expect(box.querySelector('[data-role="station-cards"]')).toBeNull()
    expect(box.querySelector('a[data-action="open-ncs-cards"]')).not.toBeNull()

    await openStation('2001020413_19v4') // 닫기
    await openStation('2001020408_16v2')
    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(1)
  })

  it('UC-8 AC9 읽기에 실패한 역은 다시 열면 다시 읽는다', async () => {
    conceptsApi.fetchConcepts.mockRejectedValueOnce(new Error('boom'))
    conceptsApi.fetchConcepts.mockResolvedValueOnce({
      items: [{ id: 9, name: '조인', difficulty: 'BEGINNER', learningStatus: null }],
      page: 1,
      size: 50,
      total: 1,
    })
    await mountPanel()

    await openStation('2001020413_19v4')
    expect(panel().querySelector('[data-role="station-cards-error"]')).not.toBeNull()
    await openStation('2001020413_19v4') // 닫기
    await openStation('2001020413_19v4') // 다시 열기

    expect(conceptsApi.fetchConcepts).toHaveBeenCalledTimes(2)
    expect(panel().querySelector('[data-role="station-cards"]').textContent).toContain('조인')
  })

  it('UC-8 AC11 ?job=으로 들어오면 그 직무 지도를 그린다 (분석 개요 빈 직무 안내 링크)', async () => {
    await mountPanel('/dashboard?job=SECURITY#job-map')

    expect(jobsApi.fetchJobMap).toHaveBeenCalledWith('SECURITY', expect.anything())
  })

  it('AC22 카드 없는 역은 팝오버에 "카드 준비 중"만 보인다', async () => {
    await mountPanel()

    await openStation('2001020408_16v2')

    const box = panel()
    expect(box.textContent).toContain('데이터 전환')
    expect(box.textContent).toContain('카드 준비 중')
    expect(box.querySelector('[data-action="open-ncs-cards"]')).toBeNull()
    expect(box.querySelector('[data-action="add-ncs-plans"]')).toBeNull()
  })

  it('AC22 "다른 직무 보기"에서 고르면 ?job=으로 그 직무 지도를 다시 그린다', async () => {
    await mountPanel()
    jobsApi.fetchJobMap.mockResolvedValue(
      jobMap({ job: { code: 'UI_UX', name: '프론트엔드 개발자', subClass: 'UI/UX엔지니어링' } }),
    )

    const select = wrapper.find('select[data-role="other-job"]')
    expect(select.findAll('option').filter((o) => o.attributes('value'))).toHaveLength(6)
    await select.setValue('UI_UX')
    await flushPromises()

    expect(jobsApi.fetchJobMap).toHaveBeenLastCalledWith('UI_UX', expect.anything())
    expect(wrapper.text()).toContain('프론트엔드 개발자')
  })

  it('AC22 지도 요청이 실패하면 이 절에만 에러와 다시 시도를 보인다', async () => {
    jobsApi.fetchJobMap.mockRejectedValueOnce(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    await mountPanel()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
    await wrapper.find('[data-section="job-map"] button').trigger('click')
    await flushPromises()

    expect(jobsApi.fetchJobMap).toHaveBeenCalledTimes(2)
    expect(wrapper.findAll('[data-station]')).toHaveLength(4)
  })

  it('AC23 희망 직무가 없으면 안내와 추천 상위 3개(추천 배지·학습·내 코드 개념)를 보인다', async () => {
    jobsApi.fetchJobMap.mockResolvedValue(EMPTY_MAP)
    await mountPanel()

    expect(wrapper.text()).toContain('희망 직무를 정하면 그 직무의 능력단위 지도를 보여 드려요')
    expect(wrapper.findAll('[data-station]')).toHaveLength(0)
    const rows = wrapper.findAll('button[data-job-option]')
    expect(rows.map((r) => r.attributes('data-job-option'))).toEqual(['DB', 'APP_SW', 'SECURITY'])
    expect(rows[0].find('[data-role="recommended"]').exists()).toBe(true)
    expect(rows[1].find('[data-role="recommended"]').exists()).toBe(false)
    expect(rows[0].text()).toContain('학습 1장·내 코드 개념 4개')
    expect(rows[0].text()).toContain('DB엔지니어링 한 줄 설명')
  })

  it('AC23·AU-1 AC59 추천 직무를 누르면 저장하지 않고 그 직무 지도를 미리 보이고, 저장을 눌러야 희망 직무가 된다', async () => {
    jobsApi.fetchJobMap.mockResolvedValueOnce(EMPTY_MAP)
    usersApi.updateMe.mockResolvedValue({ id: 1, desiredJob: 'DB' })
    await mountPanel()

    await wrapper.find('button[data-job-option="DB"]').trigger('click')
    await flushPromises()

    expect(usersApi.updateMe).not.toHaveBeenCalled()
    expect(jobsApi.fetchJobMap).toHaveBeenLastCalledWith('DB', expect.anything())
    expect(wrapper.findAll('[data-station]')).toHaveLength(4)
    expect(wrapper.get('[data-role="job-preview"]').text()).toContain('미리 보는 중이에요')

    await wrapper.get('[data-action="save-job"]').trigger('click')
    await flushPromises()
    expect(usersApi.updateMe).toHaveBeenCalledWith({ desiredJob: 'DB' })
    expect(wrapper.find('[data-role="job-preview"]').exists()).toBe(false)
  })

  it('AU-1 AC59 다른 직무를 보다가 희망 직무를 다시 고르면 미리 보기가 아니다', async () => {
    await mountPanel()
    jobsApi.fetchJobMap.mockResolvedValueOnce(
      jobMap({ job: { code: 'UI_UX', name: '프론트엔드 개발자', subClass: 'UI/UX엔지니어링' } }),
    )
    await wrapper.find('select[data-role="other-job"]').setValue('UI_UX')
    await flushPromises()
    expect(wrapper.find('[data-role="job-preview"]').exists()).toBe(true)

    jobsApi.fetchJobMap.mockResolvedValueOnce(jobMap())
    await wrapper.find('select[data-role="other-job"]').setValue('DB')
    await flushPromises()

    expect(jobsApi.fetchJobMap).toHaveBeenLastCalledWith(undefined, expect.anything())
    expect(wrapper.find('[data-role="job-preview"]').exists()).toBe(false)
  })

  it('AC23 저장이 실패하면 서버 message를 보이고 미리 보기에 머문다', async () => {
    jobsApi.fetchJobMap.mockResolvedValueOnce(EMPTY_MAP)
    usersApi.updateMe.mockRejectedValue(
      apiError(400, { code: 'COMMON_400', message: '희망 직무는 6개 중 하나예요.' }),
    )
    await mountPanel()

    await wrapper.find('button[data-job-option="DB"]').trigger('click')
    await flushPromises()
    await wrapper.get('[data-action="save-job"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toContain('희망 직무는 6개 중 하나예요.')
    expect(wrapper.find('[data-role="job-preview"]').exists()).toBe(true)
  })

  it('AC23 모두 score 0이면 추천 없이 6개 직무 목록만 보인다', async () => {
    jobsApi.fetchJobMap.mockResolvedValue(EMPTY_MAP)
    jobsApi.fetchJobRecommendations.mockResolvedValue(recommendations([0, 0, 0, 0, 0, 0]))
    await mountPanel()

    const rows = wrapper.findAll('button[data-job-option]')
    expect(rows).toHaveLength(6)
    expect(rows.map((r) => r.attributes('data-job-option'))[0]).toBe('APP_SW')
    expect(wrapper.find('[data-role="recommended"]').exists()).toBe(false)
  })

  it('AC26 채용공고는 펼칠 때 한 번 부르고 제목·회사·마감과 새 탭 원문 링크, 출처·조회 시각을 보인다', async () => {
    await mountPanel()
    expect(jobsApi.fetchJobPostings).not.toHaveBeenCalled()

    await openPostings()

    expect(jobsApi.fetchJobPostings).toHaveBeenCalledWith('DB')
    const rows = wrapper.findAll('[data-posting]')
    expect(rows).toHaveLength(2)
    // 받은 값을 고치지 않는다
    expect(rows[0].find('[data-role="posting-title"]').element.textContent).toBe(
      '  2026년 하반기 신입사원 공개채용 (IT)',
    )
    expect(rows[0].text()).toContain('○○공사')
    expect(rows[0].text()).toContain('~2026.12.15 마감')
    const link = rows[0].find('a[data-action="open-posting"]')
    expect(link.attributes('href')).toBe('https://recruit.example.or.kr/notice/123')
    expect(link.attributes('target')).toBe('_blank')
    expect(link.attributes('rel')).toBe('noopener noreferrer')
    expect(rows[1].find('a[data-action="open-posting"]').exists()).toBe(false)
    const section = wrapper.find('[data-section="job-postings"]')
    expect(section.text()).toContain('출처: 고용24 공채속보 (한국고용정보원)')
    expect(section.text()).toContain('2026.12.06 10:00')
    const search = wrapper.find('a[data-action="job-search"]')
    expect(search.text()).toBe('DB 엔지니어 채용공고 더 보기 (고용24) (새 탭)')
    expect(search.attributes('href')).toBe('https://www.work24.go.kr/search?q=db')
    expect(search.attributes('target')).toBe('_blank')
    expect(search.attributes('rel')).toBe('noopener noreferrer')

    // 다시 접었다 펴도 다시 부르지 않는다
    await openPostings()
    await openPostings()
    expect(jobsApi.fetchJobPostings).toHaveBeenCalledTimes(1)
  })

  it('AC26 공고를 못 받았거나 0건이면 "지금 보여 줄 공채가 없어요"와 검색 링크만 보인다', async () => {
    jobsApi.fetchJobPostings.mockResolvedValue(postings({ available: false, items: [] }))
    await mountPanel()

    await openPostings()

    const section = wrapper.find('[data-section="job-postings"]')
    expect(section.text()).toContain('지금 보여 줄 공채가 없어요')
    expect(wrapper.findAll('[data-posting]')).toHaveLength(0)
    expect(section.text()).not.toContain('출처: 고용24 공채속보')
    expect(wrapper.find('a[data-action="job-search"]').text()).toBe(
      'DB 엔지니어 채용공고 더 보기 (고용24) (새 탭)',
    )
  })
})
