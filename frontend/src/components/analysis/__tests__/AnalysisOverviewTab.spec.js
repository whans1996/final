import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import { routes } from '@/router'
import AnalysisOverviewTab from '@/components/analysis/AnalysisOverviewTab.vue'
import * as levelApi from '@/api/analysisExplanations'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { explanationsResponse, levelsResponse, showLevel } from './levelFixtures'
import * as analysesApi from '@/api/analyses'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'

vi.mock('@/api/analysisExplanations')
vi.mock('@/api/analyses')

const overview = {
  summary: '할 일을 등록하고 완료 표시하는 Todo 웹 서비스입니다.',
  techStack: ['Spring Boot', 'MyBatis', 'Vue 3'],
  layers: [
    { layer: 'vue', role: '목록·입력 화면을 그려요.' },
    { layer: 'controller', role: 'HTTP 요청을 받습니다.' },
    { layer: 'mapper', role: 'SQL로 todos 테이블을 읽고 씁니다.' },
  ],
  readingOrder: [
    { fileId: 101, path: 'src/TodoController.java', reason: '어떤 API가 있는지 먼저 봐요.' },
    { fileId: 102, path: 'src/TodoService.java', reason: '처리 흐름을 봐요.' },
  ],
  apis: [
    { method: 'GET', path: '/api/todos', fileId: 101 },
    { method: 'POST', path: '/api/todos', fileId: 101 },
  ],
}

async function mountTab(props) {
  setActivePinia(createPinia())
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push('/analyses/42')
  await router.isReady()
  const wrapper = mount(AnalysisOverviewTab, { props, global: { plugins: [router] } })
  return { wrapper, router }
}

describe('AnalysisOverviewTab (F-06 AC13)', () => {
  it('AC13 요약과 기술 스택 칩을 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview })

    expect(wrapper.find('[data-section="summary"]').text()).toContain('Todo 웹 서비스')
    // WP-5 AC8: 개요는 □ AI 해석
    expect(wrapper.get('[data-e2e="summary-grade"]').text()).toContain('□')
    const chips = wrapper.findAll('[data-section="tech-stack"] li').map((li) => li.text())
    expect(chips).toEqual(['Spring Boot', 'MyBatis', 'Vue 3'])
  })

  it('AS-1 AC1 스택마다 어디까지 읽었는지 글자로 보여 준다', async () => {
    const { wrapper } = await mountTab({
      overview,
      stackDepths: [
        { name: 'Java', files: 12, reached: 8, depth: 'FLOW' },
        { name: 'React', files: 3, reached: 1, depth: 'ROUTE' },
        { name: 'TypeScript', files: 4, reached: 4, depth: 'STRUCTURE' },
        { name: 'Python', files: 5, reached: 0, depth: 'NOT_READ' },
      ],
    })

    const rows = wrapper
      .findAll('[data-stack-depth]')
      .map((li) => [li.attributes('data-stack-depth'), li.text().replace(/\s+/g, ' ')])
    expect(rows).toEqual([
      ['FLOW', expect.stringMatching(/^Java\s*파일 12개\s*흐름까지\s*요청이 지나가는 파일 8개/)],
      ['ROUTE', expect.stringMatching(/^React\s*파일 3개\s*라우트까지\s*파일 1개에서 API/)],
      ['STRUCTURE', expect.stringMatching(/^TypeScript\s*파일 4개\s*구조만/)],
      ['NOT_READ', expect.stringMatching(/^Python\s*파일 5개\s*읽지 않음/)],
    ])
  })

  it('AS-1 AC5 실행·배포 구성의 사실을 적힌 줄 링크와 함께 보여 준다', async () => {
    const { wrapper } = await mountTab({
      overview,
      deployConfigs: [
        {
          fileId: 7,
          path: 'Dockerfile',
          kind: 'DOCKERFILE',
          facts: [{ label: '실행 이미지', value: 'eclipse-temurin:21-jre', line: 6 }],
        },
        { fileId: 8, path: 'compose.yml', kind: 'COMPOSE', facts: [] },
      ],
    })

    const docker = wrapper.get('[data-deploy-kind="DOCKERFILE"]')
    expect(docker.text()).toContain('실행 이미지')
    expect(docker.text()).toContain('eclipse-temurin:21-jre')
    const link = docker.get('dd a')
    expect(link.text()).toBe('L6')
    expect(link.attributes('href')).toContain('file=7')
    expect(link.attributes('href')).toContain('lines=6')
    expect(wrapper.get('[data-deploy-kind="COMPOSE"]').text()).toContain('해석하지 못했어요')
  })

  it('AS-1 AC5 구성 파일이 없으면 그 절을 그리지 않는다', async () => {
    const { wrapper } = await mountTab({ overview })
    expect(wrapper.find('[data-section="deploy-config"]').exists()).toBe(false)
  })

  it('AS-1 AC1 깊이 정보가 없으면 그 절을 그리지 않는다', async () => {
    const { wrapper } = await mountTab({ overview, stackDepths: [] })
    expect(wrapper.find('[data-section="stack-depth"]').exists()).toBe(false)
  })

  it('AC13 레이어별 역할을 한국어 라벨로, 선별 우선순위 순서로 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview })

    const rows = wrapper.findAll('[data-section="layers"] li').map((li) => li.text())
    expect(rows).toHaveLength(3)
    expect(rows[0]).toContain('API 입구')
    expect(rows[0]).toContain('HTTP 요청을 받습니다.')
    expect(rows[1]).toContain('데이터 접근')
    expect(rows[2]).toContain('화면')
  })

  it('AC13 읽는 순서를 누르면 파일 탭에서 그 파일을 선택한다', async () => {
    const { wrapper, router } = await mountTab({ overview })

    const links = wrapper.findAll('[data-section="reading-order"] a')
    expect(links).toHaveLength(2)
    expect(links[0].text()).toContain('src/TodoController.java')
    expect(wrapper.find('[data-section="reading-order"]').text()).toContain(
      '어떤 API가 있는지 먼저 봐요.',
    )

    await links[1].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'files', file: '102' })
  })

  it('AC13 API 표에 메서드 배지·경로·파일 링크를 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview })

    const rows = wrapper.findAll('[data-section="apis"] tbody tr')
    expect(rows).toHaveLength(2)
    expect(rows[0].find('[data-method]').text()).toBe('GET')
    expect(rows[0].text()).toContain('/api/todos')
    expect(rows[1].find('[data-method]').text()).toBe('POST')
    expect(rows[0].find('a').attributes('href')).toBe('/analyses/42?tab=files&file=101')
  })

  it('F-26b AC13 선별 밖 파일의 API는 링크 대신 "설명 대상 아님"을 보여 준다', async () => {
    const { wrapper } = await mountTab({
      overview: {
        ...overview,
        apis: [
          { method: 'GET', path: '/api/todos', fileId: 101, fileSelected: true },
          { method: 'POST', path: '/api/admin/notices', fileId: 233, fileSelected: false },
          { method: 'DELETE', path: '/api/todos/{id}', fileId: 101 },
        ],
      },
    })

    const rows = wrapper.findAll('[data-section="apis"] tbody tr')
    expect(rows[0].find('a').attributes('href')).toBe('/analyses/42?tab=files&file=101')
    expect(rows[1].find('a').exists()).toBe(false)
    expect(rows[1].text()).toContain('설명 대상 아님')
    // fileSelected가 없는 옛 개요는 선별 파일로 본다
    expect(rows[2].find('a').attributes('href')).toBe('/analyses/42?tab=files&file=101')
    expect(rows[2].text()).not.toContain('설명 대상 아님')
  })

  it('이슈 468 주인에게는 선별 밖 파일의 API도 "코드 보기" 링크다', async () => {
    const { wrapper } = await mountTab({
      mine: true,
      overview: {
        ...overview,
        apis: [{ method: 'POST', path: '/api/admin/notices', fileId: 233, fileSelected: false }],
      },
    })

    const row = wrapper.find('[data-section="apis"] tbody tr')
    expect(row.find('a').attributes('href')).toBe('/analyses/42?tab=files&file=233')
    expect(row.text()).not.toContain('설명 대상 아님')
  })

  it('AC13 API가 비면 "탐지된 API가 없어요"를 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview: { ...overview, apis: [] } })

    expect(wrapper.find('[data-section="apis"] table').exists()).toBe(false)
    expect(wrapper.find('[data-section="apis"]').text()).toContain('탐지된 API가 없어요')
  })

  it('AC13 개요가 없으면 안내 문구를 보여 준다', async () => {
    const { wrapper } = await mountTab({ overview: null })

    expect(wrapper.text()).toContain('개요가 아직 없어요')
  })
})

describe('AnalysisOverviewTab 수준 전환 (WP-6 AC13)', () => {
  afterEach(() => {
    useAnalysisExplanationsStore().leave()
  })

  async function mountLeveled({ levels, explanations }) {
    setActivePinia(createPinia())
    await showLevel(levelApi, useAnalysisExplanationsStore(), { levels, explanations })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/analyses/42?level=SENIOR')
    await router.isReady()
    const wrapper = mount(AnalysisOverviewTab, {
      props: { overview, analysisId: 42 },
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it('AC13 만든 수준이면 요약·레이어 역할을 그 수준 글로, 기술 스택·API는 원래 값으로 보이고 파일 링크는 level을 남긴다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3 }] } }),
      explanations: explanationsResponse('SENIOR', {
        overview: {
          summary: { text: '숙련 개요 요약' },
          layers: [{ layer: 'service', role: '트랜잭션 경계' }],
          readingOrder: [{ fileId: 102, path: 'src/TodoService.java', reason: '규칙부터' }],
        },
      }),
    })
    expect(wrapper.find('[data-section="summary"]').text()).toContain('숙련 개요 요약')
    expect(wrapper.find('[data-section="layers"]').text()).toContain('트랜잭션 경계')
    expect(wrapper.find('[data-section="tech-stack"]').text()).toContain('Spring Boot')
    const link = wrapper.find('[data-section="reading-order"] a')
    expect(link.attributes('href')).toBe('/analyses/42?level=SENIOR&tab=files&file=102')
  })

  it('AC13 만드는 중이고 개요가 아직 없으면 원래 요약을 흐리게 둔다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['RUNNING', { totalUnits: 4 }] } }),
      explanations: explanationsResponse('SENIOR', { status: 'RUNNING', overview: null }),
    })
    const summary = wrapper.find('[data-section="summary"]')
    expect(summary.text()).toContain('Todo 웹 서비스')
    expect(summary.classes()).toContain('opacity-60')
    expect(wrapper.find('[data-state="level-pending"]').exists()).toBe(true)
  })
})

describe('AnalysisOverviewTab 프로젝트 비유 (WP-6 F2 AC17)', () => {
  const metaphor = {
    theme: '식당',
    mappings: [
      { layer: 'controller', role: '주문을 받는 직원' },
      { layer: 'service', role: '요리사' },
    ],
  }

  it('AC17 입문 개요에 비유가 있으면 요약 아래 인용 상자와 레이어 → 역할 목록을 보인다', async () => {
    const { wrapper } = await mountTab({ overview: { ...overview, metaphor } })

    const box = wrapper.find('[data-section="summary"] [data-section="metaphor"]')
    expect(box.exists()).toBe(true)
    expect(box.element.tagName).toBe('BLOCKQUOTE')
    expect(box.text()).toContain('이 프로젝트의 비유: 식당')
    const rows = box.findAll('li').map((li) => li.text())
    expect(rows[0]).toContain('API 입구')
    expect(rows[0]).toContain('→ 주문을 받는 직원')
    expect(rows[1]).toContain('요리사')
  })

  it('AC17 비유가 null이면 상자가 없다', async () => {
    const { wrapper } = await mountTab({ overview: { ...overview, metaphor: null } })
    expect(wrapper.find('[data-section="metaphor"]').exists()).toBe(false)
  })

  it('AC17 입문으로 전환한 설명을 보면 그 개요의 비유를 보인다', async () => {
    setActivePinia(createPinia())
    const store = useAnalysisExplanationsStore()
    await showLevel(levelApi, store, {
      level: 'BEGINNER',
      levels: levelsResponse({ statuses: { BEGINNER: ['DONE', { doneUnits: 3 }] } }),
      explanations: explanationsResponse('BEGINNER', {
        overview: {
          summary: { text: '입문 개요 요약' },
          layers: [],
          readingOrder: [],
          metaphor,
        },
      }),
    })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/analyses/42?level=BEGINNER')
    await router.isReady()
    const wrapper = mount(AnalysisOverviewTab, {
      props: { overview, analysisId: 42 },
      global: { plugins: [router] },
    })
    await flushPromises()

    expect(wrapper.find('[data-section="metaphor"]').text()).toContain('식당')
  })
})

describe('AnalysisOverviewTab 감지한 스택·지원 밖 파일 (WP-4 AC19·AC25)', () => {
  it('AC25 감지한 스택 칩을 보여 준다', async () => {
    const { wrapper } = await mountTab({
      overview,
      stackSummary: 'Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트',
    })

    const section = wrapper.find('[data-section="detected-stack"]')
    // UX-7 AC9: 따로 "감지한 스택" 제목을 두지 않고 기술 스택 절 안의 한 줄이다
    expect(wrapper.findAll('h2').map((h) => h.text())).not.toContain('감지한 스택')
    expect(section.element.closest('[data-section="tech-stack"]')).not.toBeNull()
    expect(section.find('[data-chip="stack"]').text()).toBe(
      'Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트',
    )
    // NU-1e 화면 점검: 긴 요약도 좁은 화면에서 줄바꿈된다 (가로 스크롤 없음)
    expect(section.find('[data-chip="stack"]').classes()).toContain('wrap-anywhere')
    expect(section.find('[data-chip="stack"]').classes()).not.toContain('whitespace-nowrap')
  })

  it('UX-7 AC9·AC10 비유·층별 역할은 "비유로 보기" 하나로, API 목록은 개수와 함께 접혀 있다', async () => {
    const { wrapper } = await mountTab({
      overview: {
        ...overview,
        metaphor: { theme: '식당', mappings: [{ layer: 'CONTROLLER', role: '주문 받는 직원' }] },
      },
    })
    const fold = wrapper.get('details[data-fold="metaphor"]')
    expect(fold.element.open).toBe(false)
    expect(fold.get('summary').text()).toBe('비유로 보기')
    expect(fold.find('[data-section="metaphor"]').exists()).toBe(true)
    expect(fold.find('[data-section="layers"]').exists()).toBe(true)

    const apis = wrapper.get('details[data-section="apis"]')
    expect(apis.element.open).toBe(false)
    expect(apis.get('summary').text()).toContain('API 목록')
    expect(apis.get('summary').text()).toContain(`${overview.apis.length}개`)
  })

  it('AC25 스택이 없는 이전 분석이면 칩이 없다', async () => {
    const { wrapper } = await mountTab({ overview, stackSummary: null })

    expect(wrapper.find('[data-section="detected-stack"]').exists()).toBe(false)
  })

  it('AC19 지원하지 않는 파일이 있으면 개수와 확장자별 개수를 알린다', async () => {
    const { wrapper } = await mountTab({
      overview,
      unsupportedFiles: {
        count: 15,
        extensions: [
          { ext: 'py', count: 12 },
          { ext: 'go', count: 3 },
        ],
      },
    })

    expect(wrapper.find('[data-notice="unsupported"]').text()).toBe(
      '지원하지 않는 파일 15개는 읽지 않았어요 (.py 12, .go 3)',
    )
  })

  it('AC19 0개거나 값이 없으면 안내가 없다', async () => {
    const zero = await mountTab({ overview, unsupportedFiles: { count: 0, extensions: [] } })
    expect(zero.wrapper.find('[data-notice="unsupported"]').exists()).toBe(false)
    const none = await mountTab({ overview })
    expect(none.wrapper.find('[data-notice="unsupported"]').exists()).toBe(false)
  })
})

describe('AnalysisOverviewTab API 목록 (AU-1 AC27)', () => {
  it('AC27 50개 뒤는 "더 보기"로 모두 보고, 경로의 정규식은 지워 보인다', async () => {
    const apis = Array.from({ length: 60 }, (_, i) => ({
      method: 'GET',
      path: `/api/items/{id:\\d+}/x${String(i).padStart(2, '0')}`,
      fileId: 101,
    }))
    const { wrapper } = await mountTab({ overview: { ...overview, apis } })
    const rows = () => wrapper.findAll('[data-section="apis"] tbody tr')
    expect(rows()).toHaveLength(50)
    expect(rows()[0].text()).toContain('/api/items/{id}/x00')
    expect(rows()[0].text()).not.toContain('\\d+')
    const more = wrapper.get('[data-action="more-apis"]')
    expect(more.text()).toContain('10개 남음')
    await more.trigger('click')
    expect(rows()).toHaveLength(60)
    expect(wrapper.find('[data-action="more-apis"]').exists()).toBe(false)
  })

  describe('UX-7 AC54 읽는 순서의 읽음 체크', () => {
    afterEach(() => resetJourneys())

    async function mountLoggedIn(readFileIds) {
      setActivePinia(createPinia())
      useAuthStore().setSession({
        accessToken: 'a',
        user: { id: 1, nickname: 'n', level: 'BEGINNER', role: 'USER' },
      })
      analysesApi.fetchJourney.mockResolvedValue({ read: { readFileIds } })
      const router = createRouter({ history: createMemoryHistory(), routes })
      await router.push('/analyses/42')
      await router.isReady()
      const wrapper = mount(AnalysisOverviewTab, {
        props: { overview, analysisId: 42 },
        global: { plugins: [router] },
      })
      await flushPromises()
      return wrapper
    }

    it('UX-7 AC54 로그인하면 진행을 불러와 읽은 파일 옆에 체크와 "읽음" 글자를 보인다', async () => {
      const wrapper = await mountLoggedIn([101])

      expect(analysesApi.fetchJourney).toHaveBeenCalledWith(42)
      const marks = wrapper.findAll('[data-section="reading-order"] [data-role="read-mark"]')
      expect(marks.map((m) => m.attributes('data-read'))).toEqual(['true', 'false'])
      expect(marks[0].find('[data-state-icon="done"]').exists()).toBe(true)
      expect(marks[0].text()).toBe('읽음')
      expect(marks[1].find('[data-state-icon="todo"]').exists()).toBe(true)
      expect(marks[1].text()).toBe('안 읽음')
    })

    it('UX-7 AC54 비회원은 진행을 부르지 않고 체크도 없다', async () => {
      analysesApi.fetchJourney.mockReset()
      const { wrapper } = await mountTab({ overview, analysisId: 42 })
      await flushPromises()

      expect(analysesApi.fetchJourney).not.toHaveBeenCalled()
      expect(wrapper.find('[data-role="read-mark"]').exists()).toBe(false)
    })
  })
})
