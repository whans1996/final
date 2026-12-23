import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import JobFocusNote from '@/components/job/JobFocusNote.vue'
import JobPostingSkills from '@/components/job/JobPostingSkills.vue'
import { EMPTY_FOCUS, jobFocus, jobs } from './fixtures'

const Blank = { template: '<div />' }

function skill(partial = {}) {
  return {
    keyword: 'Spring Boot',
    conceptId: 35,
    name: '스프링 부트 자동 구성',
    evidence: [
      { fileId: 41, path: 'src/main/java/app/TodoApplication.java', startLine: 12, endLine: 30 },
    ],
    understood: true,
    explained: true,
    learned: false,
    gap: false,
    cards: [],
    flowUnits: [],
    ...partial,
  }
}

const GAP_WITH_UNIT = skill({
  keyword: 'JWT',
  conceptId: 12,
  name: 'JWT 인증',
  evidence: [{ fileId: 43, path: 'src/main/java/app/JwtFilter.java', startLine: 8, endLine: 8 }],
  understood: false,
  explained: false,
  gap: true,
  cards: [{ id: 12, name: 'JWT 인증' }],
  flowUnits: [
    { id: 7, title: '로그인 흐름' },
    { id: 9, title: '토큰 재발급 흐름' },
  ],
})
const GAP_NO_CODE = skill({
  keyword: 'Redis',
  conceptId: 51,
  name: '캐시',
  evidence: [],
  understood: false,
  explained: false,
  gap: true,
  cards: [{ id: 51, name: '캐시' }],
  flowUnits: [],
})

async function mountAt(component, props, path = '/analyses/42/map?tab=structure&level=JUNIOR') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id/map', name: 'analysis-map', component: Blank },
      { path: '/analyses/:id/learn/:unitId', name: 'analysis-learn-unit', component: Blank },
      { path: '/dashboard', component: Blank },
    ],
  })
  await router.push(path)
  await router.isReady()
  return mount(component, { props, global: { plugins: [router] } })
}

const href = (el) => el.attributes('href')

describe('JobPostingSkills 공고 요구 스킬 ↔ 내 코드 (FR-1f AC70·AC71)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('AC70 스킬마다 내 코드 근거(파일:줄)·이해도(설명 통과·퀴즈)·빈칸 여부를 보인다', async () => {
    const wrapper = await mountAt(JobPostingSkills, {
      skills: [skill(), GAP_WITH_UNIT, GAP_NO_CODE],
    })

    expect(wrapper.get('[data-role="posting-skills-title"]').text()).toBe(
      '목표 공고가 요구하는 스킬 3개 · 빈칸 2개',
    )
    const known = wrapper.get('[data-skill="Spring Boot"]')
    expect(known.get('[data-role="skill-state"]').text()).toBe('이해함')
    const evidence = known.get('[data-action="open-skill-evidence"]')
    expect(evidence.text()).toBe('TodoApplication.java:12–30')
    expect(href(evidence)).toBe('/analyses/42/map?tab=files&file=41&lines=12-30')
    expect(known.get('[data-explained]').text()).toBe('내 말로 설명 통과')
    expect(known.get('[data-learned]').text()).toBe('퀴즈·복습 전')
    // 빈칸이 아니면 추천·채우러 가기는 없다
    expect(known.find('[data-role="skill-fill"]').exists()).toBe(false)

    const noCode = wrapper.get('[data-skill="Redis"]')
    expect(noCode.get('[data-role="skill-state"]').text()).toBe('빈칸 · 내 코드에 없음')
    expect(noCode.get('[data-role="skill-evidence"]').text()).toContain('없음')
    expect(wrapper.get('[data-skill="JWT"] [data-role="skill-state"]').text()).toBe(
      '빈칸 · 아직 설명 전',
    )
  })

  it('AC70 빈칸이면 볼 개념 카드와 배울 흐름 단원을 추천한다', async () => {
    const wrapper = await mountAt(JobPostingSkills, { skills: [GAP_WITH_UNIT] })

    const row = wrapper.get('[data-skill="JWT"]')
    expect(row.findAll('[data-action="open-skill-unit"]').map((a) => a.text())).toEqual([
      '로그인 흐름',
      '토큰 재발급 흐름',
    ])
    expect(row.findAll('[data-action="open-skill-card"]').map((a) => a.text())).toEqual([
      'JWT 인증',
    ])
  })

  it('AC71 "채우러 가기"는 배울 단원이 있으면 배우기 방 그 단원으로, 없으면 지금 방의 서랍 카드로 간다', async () => {
    const wrapper = await mountAt(JobPostingSkills, { skills: [GAP_WITH_UNIT, GAP_NO_CODE] })

    // 설명 수준은 이어 주고 지도 탭 쿼리는 가져가지 않는다
    expect(href(wrapper.get('[data-skill="JWT"] [data-action="fill-skill"]'))).toBe(
      '/analyses/42/learn/7?level=JUNIOR',
    )
    const drawer = href(wrapper.get('[data-skill="Redis"] [data-action="fill-skill"]'))
    expect(drawer.startsWith('/analyses/42/map?')).toBe(true)
    const query = new URLSearchParams(drawer.split('?')[1])
    expect(Object.fromEntries(query)).toEqual({
      tab: 'structure',
      level: 'JUNIOR',
      drawer: 'card',
      card: '51',
    })
    // 추천 카드 링크도 서랍 카드다
    expect(href(wrapper.get('[data-skill="Redis"] [data-action="open-skill-card"]'))).toBe(drawer)
  })

  it('AC70 공고에서 카드와 이어지는 스킬이 없으면 안내 한 줄만 보인다', async () => {
    const wrapper = await mountAt(JobPostingSkills, { skills: [] })

    expect(wrapper.get('[data-role="posting-skills-empty"]').text()).toContain(
      '스킬을 찾지 못했어요',
    )
    expect(wrapper.find('[data-skill]').exists()).toBe(false)
  })

  it('AC70 직무 한 줄(JobFocusNote)은 목표 공고가 있을 때만 스킬 대조를 붙인다', async () => {
    const without = await mountAt(JobFocusNote, { focus: jobFocus(), jobs: jobs() })
    expect(without.find('[data-section="job-posting-skills"]').exists()).toBe(false)

    const withPosting = await mountAt(JobFocusNote, {
      focus: jobFocus({ hasPosting: true, skills: [GAP_NO_CODE] }),
      jobs: jobs(),
    })
    expect(withPosting.find('[data-skill="Redis"]').exists()).toBe(true)

    // 희망 직무가 없어도 공고가 있으면 대조는 보인다
    const noJob = await mountAt(JobFocusNote, {
      focus: { ...EMPTY_FOCUS, hasPosting: true, skills: [skill()] },
      jobs: [],
    })
    expect(noJob.find('[data-skill="Spring Boot"]').exists()).toBe(true)
  })
})
