import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import AnalysisFilesTab from '@/components/analysis/AnalysisFilesTab.vue'
import * as analysesApi from '@/api/analyses'
import { apiError, deferred } from '@/views/__tests__/viewTestUtils'
import { createPinia, setActivePinia } from 'pinia'
import * as aiUsageApi from '@/api/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'
import * as levelApi from '@/api/analysisExplanations'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { explanationsResponse, fileExplanation, levelsResponse, showLevel } from './levelFixtures'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'

vi.mock('@/api/analyses')
vi.mock('@/api/aiUsage')
vi.mock('@/api/analysisExplanations')

const files = [
  {
    id: 101,
    path: 'src/TodoController.java',
    layer: 'controller',
    role: '할 일 API 컨트롤러',
    summary: '설명',
  },
  { id: 102, path: 'src/TodoService.java', layer: 'service', role: '업무 규칙', summary: '설명' },
  { id: 108, path: 'frontend/src/stores/todo.js', layer: 'js', role: null, summary: null },
  { id: 109, path: 'frontend/src/App.vue', layer: 'vue', role: '최상위 화면', summary: '설명' },
]

function file(partial) {
  return {
    id: 101,
    path: 'src/TodoController.java',
    layer: 'controller',
    role: '할 일 API 컨트롤러',
    summary: '@RestController가 붙어 있어 반환값이 JSON으로 응답돼요.',
    content: 'package todo;\n\nclass TodoController {}\n',
    ...partial,
  }
}

async function mountTab(props = {}) {
  const wrapper = mount(AnalysisFilesTab, {
    props: { analysisId: 42, selectedFileId: null, ...props },
  })
  await flushPromises()
  return wrapper
}

describe('AnalysisFilesTab (F-06 AC14·AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC14 파일 목록을 레이어별로 묶어(선별 우선순위 순) 경로·역할을 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)

    const wrapper = await mountTab()

    expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledWith(42)
    const groups = wrapper.findAll('[data-layer]')
    expect(groups.map((g) => g.attributes('data-layer'))).toEqual([
      'controller',
      'service',
      'vue',
      'js',
    ])
    expect(groups[0].text()).toContain('API 입구')
    expect(groups[0].text()).toContain('TodoController.java')
    expect(groups[0].find('[title="src/TodoController.java"]').exists()).toBe(true)
    expect(groups[0].text()).toContain('할 일 API 컨트롤러')
    expect(groups[2].text()).toContain('화면')
  })

  it('UX-2 목록 항목은 파일 이름을 첫 줄에, 폴더를 흐린 둘째 줄에 두고 전체 경로는 툴팁으로 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)

    const wrapper = await mountTab()

    const item = wrapper.get('[data-file-id="108"]')
    expect(item.get('[data-field="file-name"]').text()).toBe('todo.js')
    expect(item.get('[data-field="file-dir"]').text()).toBe('frontend/src/stores')
    expect(item.attributes('title')).toBe('frontend/src/stores/todo.js')
  })

  it('AC14 파일을 누르면 select 이벤트로 파일 id를 알린다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    const wrapper = await mountTab()

    await wrapper.find('[data-file-id="102"]').trigger('click')

    expect(wrapper.emitted('select')).toEqual([[102]])
  })

  it('AC14 선택된 파일은 단건을 불러와 설명과 줄 번호가 붙은 코드를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())

    const wrapper = await mountTab({ selectedFileId: 101 })

    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(42, 101)
    expect(wrapper.find('[data-file-id="101"]').attributes('aria-current')).toBe('true')
    const detail = wrapper.find('[data-section="file-detail"]')
    expect(detail.text()).toContain('src/TodoController.java')
    expect(detail.text()).toContain('@RestController가 붙어 있어')
    // WP-5 AC8: 파일 설명은 □ AI 해석
    expect(detail.get('[data-e2e="summary-grade"]').text()).toContain('□')
    const lines = detail.findAll('[data-line]')
    expect(lines.map((l) => l.attributes('data-line'))).toEqual(['1', '2', '3'])
    expect(lines[2].text()).toContain('class TodoController {}')
  })

  it('TR-1 AC7 설명 속 이름이 코드에 없으면 설명은 두고 "추정"과 그 이름을 보인다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({
        summary: '`TodoController`가 `sendMail()`을 불러요.',
        // Helper는 다른 수준 설명에만 있는 이름이라 지금 글에는 알리지 않는다
        unverifiedNames: ['sendMail', 'Helper'],
      }),
    )

    const wrapper = await mountTab({ selectedFileId: 101 })

    const detail = wrapper.get('[data-section="file-detail"]')
    expect(detail.text()).toContain('을 불러요.')
    expect(detail.get('[data-badge="guess"]').text()).toBe('추정')
    const note = detail.get('[data-message="unverified-names"]').text()
    expect(note).toContain('sendMail')
    expect(note).not.toContain('Helper')
  })

  it('TR-1 AC7 파일을 연 뒤에 만든 수준 설명에도 "추정"이 붙는다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ unverifiedNames: [] }))
    const wrapper = await mountTab({ selectedFileId: 101 })
    const store = useAnalysisExplanationsStore()
    await showLevel(levelApi, store, {
      levels: levelsResponse({ statuses: { SENIOR: ['RUNNING', {}] } }),
      explanations: explanationsResponse('SENIOR', { status: 'RUNNING', files: [] }),
    })
    await flushPromises()
    expect(wrapper.find('[data-badge="guess"]').exists()).toBe(false)

    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ unverifiedNames: ['sendMail'] }))
    store.reset?.()
    await showLevel(levelApi, store, {
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', {}] } }),
      explanations: explanationsResponse('SENIOR', {
        files: [fileExplanation(101, 'SENIOR', { summary: { text: '`sendMail()`을 불러요.' } })],
      }),
    })
    await flushPromises()

    expect(wrapper.get('[data-message="unverified-names"]').text()).toContain('sendMail')
  })

  it('TR-1 AC7 주인이 틀린 이름을 고치면 "추정"이 사라진다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ summary: '`sendMail()`을 불러요.', unverifiedNames: ['sendMail'] }),
    )
    const wrapper = await mountTab({ selectedFileId: 101 })
    expect(wrapper.find('[data-badge="guess"]').exists()).toBe(true)

    await showLevel(levelApi, useAnalysisExplanationsStore(), {
      level: 'JUNIOR',
      levels: levelsResponse(),
      explanations: explanationsResponse('JUNIOR', {
        files: [
          fileExplanation(101, 'JUNIOR', {
            summary: { text: '알림을 보내요.', edited: true, aiText: '`sendMail()`을 불러요.' },
          }),
        ],
      }),
    })
    await flushPromises()

    expect(wrapper.find('[data-badge="guess"]').exists()).toBe(false)
  })

  it('TR-1 AC7 고친 글에서 "원본 보기"로 바꾸면 "추정"도 지금 보이는 글을 따른다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ summary: '`sendMail()`을 불러요.', unverifiedNames: ['sendMail'] }),
    )
    const wrapper = await mountTab({ selectedFileId: 101 })
    await showLevel(levelApi, useAnalysisExplanationsStore(), {
      level: 'JUNIOR',
      levels: levelsResponse(),
      explanations: explanationsResponse('JUNIOR', {
        files: [
          fileExplanation(101, 'JUNIOR', {
            summary: { text: '알림을 보내요.', edited: true, aiText: '`sendMail()`을 불러요.' },
          }),
        ],
      }),
    })
    await flushPromises()
    const toggle = wrapper.findAll('button').find((b) => b.text() === '원본 보기')

    await toggle.trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-message="unverified-names"]').text()).toContain('sendMail')

    await toggle.trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-badge="guess"]').exists()).toBe(false)
  })

  it('TR-1 AC7 글을 고치면 고친 글로 다시 확인한 이름을 받는다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ summary: '알림을 보내요.', unverifiedNames: [] }),
    )
    const wrapper = await mountTab({ selectedFileId: 101 })
    const store = useAnalysisExplanationsStore()
    const edited = { text: '`sendMailTypo()`를 불러요.', edited: true, aiText: '알림을 보내요.' }
    await showLevel(levelApi, store, {
      level: 'JUNIOR',
      levels: levelsResponse(),
      explanations: explanationsResponse('JUNIOR', {
        files: [fileExplanation(101, 'JUNIOR', { summary: { text: '알림을 보내요.' } })],
      }),
    })
    await flushPromises()
    const before = analysesApi.fetchAnalysisFile.mock.calls.length

    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ unverifiedNames: ['sendMailTypo'] }))
    levelApi.saveExplanationNote.mockResolvedValue(edited)
    await store.saveNote(
      { targetType: 'FILE', targetId: 101, field: 'summary' },
      { text: edited.text },
    )
    await flushPromises()

    expect(analysesApi.fetchAnalysisFile.mock.calls.length).toBe(before + 1)
    expect(wrapper.get('[data-message="unverified-names"]').text()).toContain('sendMailTypo')
  })

  it('TR-1 AC7 모두 코드에 있는 이름이면 "추정"이 없다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ unverifiedNames: [] }))

    const wrapper = await mountTab({ selectedFileId: 101 })

    expect(wrapper.find('[data-badge="guess"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="unverified-names"]').exists()).toBe(false)
  })

  it('AC14 선택이 바뀌면 새 파일을 불러온다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockImplementation(async (_, id) => file({ id, path: `p${id}` }))
    const wrapper = await mountTab({ selectedFileId: 101 })

    await wrapper.setProps({ selectedFileId: 102 })
    await flushPromises()

    expect(analysesApi.fetchAnalysisFile).toHaveBeenLastCalledWith(42, 102)
    expect(wrapper.find('[data-section="file-detail"]').text()).toContain('p102')
  })

  it('AC14 summary가 NULL이면 "이 파일은 설명을 만들지 못했어요."를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ id: 108, path: 'frontend/src/stores/todo.js', role: null, summary: null }),
    )

    const wrapper = await mountTab({ selectedFileId: 108 })

    expect(wrapper.find('[data-section="file-detail"]').text()).toContain(
      '이 파일은 설명을 만들지 못했어요.',
    )
    expect(wrapper.find('[data-line="1"]').exists()).toBe(true)
  })

  it('AC15 목록을 불러오는 동안 로딩 문구를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockReturnValue(new Promise(() => {}))

    const wrapper = mount(AnalysisFilesTab, { props: { analysisId: 42, selectedFileId: null } })

    expect(wrapper.text()).toContain('불러오는 중')
  })

  it('AC15 목록이 실패하면 서버 message와 "다시 시도" 버튼을 보여 주고, 누르면 다시 불러온다', async () => {
    const message = '서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
    analysesApi.fetchAnalysisFiles
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message }))
      .mockResolvedValue(files)

    const wrapper = await mountTab()
    expect(wrapper.find('[role="alert"]').text()).toBe(message)

    await wrapper.find('[data-action="retry-files"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-file-id]')).toHaveLength(4)
  })

  it('AC15 파일 단건이 ANALYSIS_001이면 "파일을 찾을 수 없어요."를 보여 주고 목록은 그대로 둔다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_001', message: '파일을 찾을 수 없어요.' }),
    )

    // 주인 기준 (WP-1 AC6부터 남·비회원은 "공개 범위 밖 파일이에요")
    const wrapper = await mountTab({ selectedFileId: 999, mine: true })

    expect(wrapper.find('[data-section="file-detail"]').text()).toContain('파일을 찾을 수 없어요.')
    expect(wrapper.find('[data-action="retry-file"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-file-id]')).toHaveLength(4)
  })

  it('WP-1 AC6 남·비회원이 ANALYSIS_001을 받으면 "공개 범위 밖 파일이에요"를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_001', message: '파일을 찾을 수 없어요.' }),
    )

    const wrapper = await mountTab({ selectedFileId: 999, mine: false })

    expect(wrapper.find('[data-message="file-outside"]').text()).toBe('공개 범위 밖 파일이에요')
    expect(wrapper.find('[data-section="file-detail"]').text()).not.toContain(
      '파일을 찾을 수 없어요.',
    )
  })

  it('AC15 파일 단건이 그 밖의 이유로 실패하면 message와 "다시 시도" 버튼을 보여 준다', async () => {
    const message = '서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.'
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message }))
      .mockResolvedValue(file())

    const wrapper = await mountTab({ selectedFileId: 101 })
    expect(wrapper.find('[data-section="file-detail"] [role="alert"]').text()).toBe(message)

    await wrapper.find('[data-action="retry-file"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-section="file-detail"]').text()).toContain('@RestController')
  })

  it('AC15 저장된 파일이 없으면 빈 목록 안내를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue([])

    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('저장된 파일이 없어요')
  })
  it('I-1a AC15 highlight 범위를 코드에서 강조하고, 파일 목록이 그려진 뒤에 그 줄로 스크롤한다', async () => {
    const scroll = vi.fn()
    Element.prototype.scrollIntoView = scroll
    const list = deferred()
    analysesApi.fetchAnalysisFiles.mockReturnValue(list.promise)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())

    const wrapper = await mountTab({ selectedFileId: 101, highlight: { start: 2, end: 3 } })

    // 모바일에서는 목록이 코드 위에 쌓이므로 목록보다 먼저 스크롤하면 코드가 아래로 밀려난다
    expect(
      wrapper.findAll('[data-highlighted="true"]').map((l) => l.attributes('data-line')),
    ).toEqual(['2', '3'])
    expect(scroll).not.toHaveBeenCalled()

    list.resolve(files)
    await flushPromises()

    expect(scroll).toHaveBeenCalledTimes(1)
    expect(scroll.mock.contexts[0].getAttribute('data-line')).toBe('2')
  })
})

describe('AnalysisFilesTab 학습 필드 (F-27b AC6)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
  })

  it('AC6 두 필드가 있으면 설명 아래에 "왜 이렇게 썼나요"·"흔한 오해"를 순서대로 보여 준다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({
        whyThisWay: '읽기와 쓰기를 나눴습니다.\n대신 서비스가 둘입니다.',
        commonMisconception: '로그인하지 않으면 null이 들어옵니다.',
      }),
    )

    const wrapper = await mountTab({ selectedFileId: 101 })

    const detail = wrapper.find('[data-section="file-detail"]')
    const why = detail.find('[data-section="why-this-way"]')
    const misconception = detail.find('[data-section="common-misconception"]')
    expect(why.find('h4').text()).toBe('왜 이렇게 썼나요')
    expect(why.text()).toContain('읽기와 쓰기를 나눴습니다.')
    expect(misconception.find('h4').text()).toBe('흔한 오해')
    expect(misconception.text()).toContain('로그인하지 않으면 null이 들어옵니다.')
    const html = detail.html()
    const order = [
      html.indexOf('@RestController가 붙어 있어'),
      html.indexOf('data-section="why-this-way"'),
      html.indexOf('data-section="common-misconception"'),
      html.indexOf('data-line="1"'),
    ]
    expect(order.every((v) => v >= 0)).toBe(true)
    expect([...order].sort((a, b) => a - b)).toEqual(order)
  })

  it('AC6 null인 칸은 소제목까지 숨긴다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ whyThisWay: '이유입니다.', commonMisconception: null }),
    )

    const wrapper = await mountTab({ selectedFileId: 101 })

    expect(wrapper.find('[data-section="why-this-way"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="common-misconception"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('흔한 오해')
  })

  it('AC6 둘 다 null이거나 필드가 없으면(V21 이전 분석) 지금 화면과 같다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())

    const wrapper = await mountTab({ selectedFileId: 101 })

    expect(wrapper.find('[data-section="why-this-way"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="common-misconception"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="file-detail"]').text()).toContain(
      '@RestController가 붙어 있어',
    )
  })
})

describe('AnalysisFilesTab focusLayer (T-1a AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC15 그 레이어 묶음으로 스크롤하고 묶음 제목을 강조한다', async () => {
    const scrolled = []
    const original = Element.prototype.scrollIntoView
    Element.prototype.scrollIntoView = function () {
      scrolled.push(this.getAttribute('data-layer'))
    }
    try {
      analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
      const wrapper = await mountTab({ focusLayer: 'service' })

      expect(scrolled).toContain('service')
      expect(wrapper.find('[data-layer="service"]').attributes('data-focused')).toBe('true')
      expect(wrapper.find('[data-layer="controller"]').attributes('data-focused')).toBeUndefined()
    } finally {
      Element.prototype.scrollIntoView = original
    }
  })

  it('AC15 없는 레이어면 아무 일도 하지 않는다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    const wrapper = await mountTab({ focusLayer: 'mapper' })

    expect(wrapper.find('[data-focused]').exists()).toBe(false)
  })
})

const unselected = [
  {
    id: 301,
    path: 'app/apiClient.js',
    layer: 'js',
    role: null,
    summary: null,
    selected: false,
    explainStatus: null,
  },
  {
    id: 302,
    path: 'app/Util.java',
    layer: 'other',
    role: '도우미',
    summary: '설명',
    selected: false,
    explainStatus: 'DONE',
  },
  {
    id: 303,
    path: 'db/V1__init.sql',
    layer: 'migration',
    role: null,
    summary: null,
    selected: false,
    explainStatus: null,
  },
  {
    id: 304,
    path: 'src/test/java/TodoTest.java',
    layer: 'test',
    role: null,
    summary: null,
    selected: false,
    explainStatus: null,
  },
  {
    id: 305,
    path: 'README.md',
    layer: 'doc',
    role: null,
    summary: null,
    selected: false,
    explainStatus: null,
  },
]

describe('AnalysisFilesTab 선별 밖 파일·요청 시 설명 (F-28b AC11~AC13)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 13 }))
    analysesApi.fetchAnalysisFiles.mockImplementation((id, options) =>
      Promise.resolve(options?.selected === false ? unselected : files),
    )
  })

  const toggle = (wrapper) => wrapper.find('[data-action="toggle-unselected"]')

  it('AC11 접힌 영역에 개수를 보이고 처음 펼칠 때만 선별 밖 목록을 부른다', async () => {
    const wrapper = await mountTab({ unselectedCount: 5 })

    expect(toggle(wrapper).text()).toContain('분석에서 고르지 않은 파일 5개')
    expect(toggle(wrapper).attributes('aria-expanded')).toBe('false')
    expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledTimes(1)

    await toggle(wrapper).trigger('click')
    await flushPromises()
    expect(analysesApi.fetchAnalysisFiles).toHaveBeenLastCalledWith(42, { selected: false })
    expect(toggle(wrapper).attributes('aria-expanded')).toBe('true')
    const layers = wrapper.findAll('[data-unselected-layer]')
    expect(layers.map((g) => g.attributes('data-unselected-layer'))).toEqual([
      'js',
      'other',
      'test',
      'migration',
      'doc',
    ])
    expect(layers[2].text()).toContain('테스트')
    expect(layers[3].text()).toContain('마이그레이션')
    expect(layers[4].text()).toContain('문서')
    expect(wrapper.find('[data-unselected-layer="other"] [data-badge="explained"]').text()).toBe(
      '설명 있음',
    )
    expect(wrapper.findAll('[data-badge="explained"]')).toHaveLength(1)

    await toggle(wrapper).trigger('click')
    await toggle(wrapper).trigger('click')
    await flushPromises()
    expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledTimes(2)
  })

  it('AC11 개수가 null이거나 0이면 영역이 없다', async () => {
    const legacy = await mountTab({ unselectedCount: null })
    expect(toggle(legacy).exists()).toBe(false)
    const none = await mountTab({ unselectedCount: 0 })
    expect(toggle(none).exists()).toBe(false)
  })

  it('AC11 경로로 찾기는 대소문자를 무시한 부분 일치다', async () => {
    const wrapper = await mountTab({ unselectedCount: 5 })
    await toggle(wrapper).trigger('click')
    await flushPromises()

    await wrapper.find('[data-input="unselected-query"]').setValue('APP/')
    const ids = wrapper
      .findAll('[data-section="unselected-files"] [data-file-id]')
      .map((b) => b.attributes('data-file-id'))
    expect(ids).toEqual(['301', '302'])

    await wrapper.find('[data-input="unselected-query"]').setValue('없는경로')
    expect(wrapper.text()).toContain('맞는 파일이 없어요.')
  })

  it('AC11 목록을 못 불러오면 에러와 다시 시도를 보인다', async () => {
    analysesApi.fetchAnalysisFiles.mockImplementation((id, options) =>
      options?.selected === false
        ? Promise.reject(apiError(500, { message: '서버 오류' }))
        : Promise.resolve(files),
    )
    const wrapper = await mountTab({ unselectedCount: 5 })
    await toggle(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-section="unselected-files"] [role="alert"]').text()).toBe(
      '서버 오류',
    )
    analysesApi.fetchAnalysisFiles.mockResolvedValue(unselected)
    await wrapper.find('[data-action="retry-unselected"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-unselected-layer]')).toHaveLength(5)
  })

  it('AC11 항목을 누르면 select를 알린다', async () => {
    const wrapper = await mountTab({ unselectedCount: 5 })
    await toggle(wrapper).trigger('click')
    await flushPromises()

    await wrapper.find('[data-section="unselected-files"] [data-file-id="303"]').trigger('click')
    expect(wrapper.emitted('select')).toEqual([[303]])
  })

  it('AC12 내 분석의 설명 없는 선별 밖 파일은 안내와 AI 설명 받기를 보인다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({
        id: 301,
        path: 'app/apiClient.js',
        summary: null,
        role: null,
        selected: false,
        explainStatus: null,
      }),
    )
    const wrapper = await mountTab({ selectedFileId: 301, mine: true, unselectedCount: 5 })

    expect(wrapper.find('[data-state="no-summary"]').text()).toBe(
      '분석 때 설명하지 않은 파일이에요.',
    )
    expect(wrapper.find('[data-action="request-explanation"]').text()).toBe('AI 설명 받기')
    expect(wrapper.find('[data-remaining="FILE_EXPLANATION"]').text()).toBe(
      '오늘 파일 설명 13회 남음 · 실패하거나 서버 오류면 차감하지 않아요',
    )
  })

  it('AC12 선별됐지만 설명이 실패한 파일도 주인에게 버튼을 보인다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ summary: null, selected: true }))
    const wrapper = await mountTab({ selectedFileId: 101, mine: true })

    expect(wrapper.find('[data-state="no-summary"]').text()).toBe(
      '이 파일은 설명을 만들지 못했어요.',
    )
    expect(wrapper.find('[data-action="request-explanation"]').exists()).toBe(true)
  })

  it('AC12 남의 분석이면 안내만 보이고 버튼·남은 횟수가 없다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ id: 301, summary: null, role: null, selected: false }),
    )
    const wrapper = await mountTab({ selectedFileId: 301, mine: false, unselectedCount: 5 })

    expect(wrapper.find('[data-state="no-summary"]').text()).toBe(
      '분석 때 설명하지 않은 파일이에요.',
    )
    expect(wrapper.find('[data-action="request-explanation"]').exists()).toBe(false)
    expect(wrapper.find('[data-remaining]').exists()).toBe(false)
  })

  it('AC13 설명이 끝나면 상세에 설명을 보이고 목록 항목에 역할·설명 있음을 고친다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      const pending = file({
        id: 301,
        path: 'app/apiClient.js',
        summary: null,
        role: null,
        selected: false,
        explainStatus: null,
      })
      analysesApi.fetchAnalysisFile.mockResolvedValueOnce(pending)
      analysesApi.requestFileExplanation.mockResolvedValue({ ...pending, explainStatus: 'PENDING' })
      const refreshOriginal = vi
        .spyOn(useAnalysisExplanationsStore(), 'refreshOriginal')
        .mockResolvedValue()
      const wrapper = await mountTab({ selectedFileId: 301, mine: true, unselectedCount: 5 })
      await toggle(wrapper).trigger('click')
      await flushPromises()

      analysesApi.fetchAnalysisFile.mockResolvedValue({
        ...pending,
        role: 'API 호출 도우미',
        summary: 'axios로 API를 부릅니다.',
        explainStatus: 'DONE',
      })
      await wrapper.find('[data-action="request-explanation"]').trigger('click')
      await flushPromises()
      await vi.advanceTimersByTimeAsync(3000)

      expect(wrapper.find('[data-section="file-detail"]').text()).toContain(
        'axios로 API를 부릅니다.',
      )
      expect(wrapper.find('[data-section="file-explain-request"]').exists()).toBe(false)
      const item = wrapper.find('[data-section="unselected-files"] [data-file-id="301"]')
      expect(item.text()).toContain('API 호출 도우미')
      expect(item.find('[data-badge="explained"]').exists()).toBe(true)
      expect(wrapper.find('[data-notice="explained"]').text()).toBe('AI 설명을 받았어요.')
      expect(wrapper.emitted('explained')[0][0]).toMatchObject({ id: 301, explainStatus: 'DONE' })
      // 새 문단에 고치기·신고가 붙게 원래 수준 설명을 다시 읽는다 (WP-6 PR② Codex)
      expect(refreshOriginal).toHaveBeenCalledWith(42)
    } finally {
      vi.useRealTimers()
    }
  })
})

describe('AnalysisFilesTab 목록에서 고른 파일 상세로 스크롤 (F-28b ui 점검)', () => {
  let scrolled
  let original
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ id: 102 }))
    scrolled = []
    original = Element.prototype.scrollIntoView
    Element.prototype.scrollIntoView = function () {
      scrolled.push(this.getAttribute('data-section'))
    }
  })
  afterEach(() => {
    Element.prototype.scrollIntoView = original
    vi.unstubAllGlobals()
  })

  async function pick(wrapper, id) {
    await wrapper.find(`[data-file-id="${id}"]`).trigger('click')
    await wrapper.setProps({ selectedFileId: wrapper.emitted('select').at(-1)[0] })
    await flushPromises()
  }

  it('UC-5 AC1 640px 미만이면 목록에서 고른 뒤 상세로 스크롤한다', async () => {
    const wrapper = await mountTab()
    await pick(wrapper, 102)
    expect(scrolled).toContain('file-detail')
  })

  it('UC-5 AC1 640px 이상이면 2단이라 스크롤하지 않는다', async () => {
    vi.stubGlobal('matchMedia', (q) => ({ matches: q === '(min-width: 640px)' }))
    const wrapper = await mountTab()
    await pick(wrapper, 102)
    expect(scrolled).not.toContain('file-detail')
  })

  it('UC-5 AC1 상세의 "↑ 목록으로"를 누르면 목록으로 스크롤한다', async () => {
    const wrapper = await mountTab()
    await pick(wrapper, 102)
    await wrapper.find('[data-action="back-to-list"]').trigger('click')
    expect(scrolled.at(-1)).toBe('file-list')
  })

  it('AU-1 AC29 주소로 연 파일(목록 접힘)에서 "↑ 목록으로"를 누르면 목록을 펼친 뒤 스크롤한다 (Codex #549)', async () => {
    const wrapper = await mountTab({ selectedFileId: 102 })
    expect(wrapper.get('[data-action="toggle-file-list"]').attributes('aria-expanded')).toBe(
      'false',
    )

    await wrapper.find('[data-action="back-to-list"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-action="toggle-file-list"]').attributes('aria-expanded')).toBe('true')
    expect(wrapper.get('[data-section="file-list"]').isVisible()).toBe(true)
    expect(scrolled.at(-1)).toBe('file-list')
  })

  it('주소로 바로 연 파일은 스크롤하지 않는다', async () => {
    await mountTab({ selectedFileId: 102 })
    expect(scrolled).not.toContain('file-detail')
  })
})

describe('AnalysisFilesTab 수준 전환 (WP-6 AC13·AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ whyThisWay: '원래 왜', commonMisconception: '원래 오해' }),
    )
  })

  afterEach(() => {
    useAnalysisExplanationsStore().leave()
  })

  async function mountLeveled({ levels, explanations }) {
    await showLevel(levelApi, useAnalysisExplanationsStore(), { levels, explanations })
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/analyses/42?tab=files&file=101&level=SENIOR')
    await router.isReady()
    const wrapper = mount(AnalysisFilesTab, {
      props: { analysisId: 42, selectedFileId: 101 },
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it('AC13 만든 수준이면 선택 파일의 역할·요약·왜·오해를 그 수준 글로 바꾸고 코드는 그대로다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3 }] } }),
      explanations: explanationsResponse('SENIOR', {
        files: [
          fileExplanation(101, 'SENIOR', {
            whyThisWay: { text: '숙련 왜' },
            commonMisconception: null,
          }),
        ],
      }),
    })
    const detail = wrapper.find('[data-section="file-detail"]')
    expect(detail.text()).toContain('SENIOR 역할')
    expect(detail.text()).toContain('SENIOR 파일 101 요약')
    expect(detail.find('[data-section="why-this-way"]').text()).toContain('숙련 왜')
    expect(detail.find('[data-section="common-misconception"]').exists()).toBe(false)
    expect(detail.text()).toContain('class TodoController')
    expect(detail.find('[data-message="level-missing"]').exists()).toBe(false)
  })

  it('AC13 만드는 중이고 아직 없는 파일은 원래 글을 흐리게 둔다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['RUNNING', { totalUnits: 4 }] } }),
      explanations: explanationsResponse('SENIOR', { status: 'RUNNING', overview: null }),
    })
    const detail = wrapper.find('[data-section="file-detail"]')
    expect(detail.text()).toContain('@RestController가 붙어 있어')
    expect(detail.find('[data-state="level-pending"]').exists()).toBe(true)
    expect(detail.find('[data-section="why-this-way"]').classes()).toContain('opacity-60')
  })

  it('AC14 끝난 수준에 빠진 파일이면 안내와 "원래 수준으로 보기"(level만 지움)를 보인다', async () => {
    const wrapper = await mountLeveled({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 2, failedUnits: 1 }] } }),
      explanations: explanationsResponse('SENIOR', { files: [fileExplanation(102, 'SENIOR')] }),
    })
    const note = wrapper.find('[data-message="level-missing"]')
    expect(note.text()).toContain('이 수준 설명이 없어요')
    expect(note.find('[data-action="level-original"]').attributes('href')).toBe(
      '/analyses/42/map?tab=files&file=101',
    )
  })
})

describe('AnalysisFilesTab 직무 배지 (WP-8 AC24)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC24 내 직무와 이어지는 파일 행에만 "내 직무" 배지를 붙인다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)

    const wrapper = await mountTab({ jobFileIds: [102] })

    expect(wrapper.find('[data-file-id="102"] [data-job-badge]').text()).toContain('내 직무')
    expect(wrapper.find('[data-file-id="101"] [data-job-badge]').exists()).toBe(false)
    expect(wrapper.findAll('[data-job-badge]')).toHaveLength(1)
  })
})

describe('AnalysisFilesTab 앞부분만 읽음 (WP-4 AC18)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC18 truncated인 파일은 목록에 "앞부분만 읽음" 배지가 있고 아닌 파일은 없다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue([
      { ...files[0], truncated: true, aiReadChars: 6000 },
      { ...files[1], truncated: false, aiReadChars: null },
    ])

    const wrapper = await mountTab()

    expect(wrapper.find('[data-file-id="101"] [data-badge="truncated"]').text()).toBe(
      '앞부분만 읽음',
    )
    expect(wrapper.find('[data-file-id="102"] [data-badge="truncated"]').exists()).toBe(false)
  })

  it('AC18·AU-1 AC12 truncated인 파일 상세는 배지와 "AI는 import를 빼고 본문 앞 6,000자만 읽고 설명했어요"를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ truncated: true, aiReadChars: 6000 }))

    const wrapper = await mountTab({ selectedFileId: 101 })

    const detail = wrapper.find('[data-section="file-detail"]')
    expect(detail.find('[data-badge="truncated"]').text()).toBe('앞부분만 읽음')
    expect(detail.find('[data-notice="truncated"]').text()).toBe(
      'AI는 import를 빼고 본문 앞 6,000자만 읽고 설명했어요',
    )
  })

  it('AC18 잘리지 않은 파일 상세에는 안내가 없다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ truncated: false, aiReadChars: null }))

    const wrapper = await mountTab({ selectedFileId: 101 })

    expect(wrapper.find('[data-notice="truncated"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="file-detail"] [data-badge="truncated"]').exists()).toBe(
      false,
    )
  })
})

describe('AnalysisFilesTab 분석에 넣기·빼기 (WP-5 AC30·AC31)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ file: 13 }))
    analysesApi.fetchAnalysisFiles.mockImplementation((id, options) =>
      Promise.resolve(options?.selected === false ? unselected : files),
    )
  })

  async function openUnselected(wrapper) {
    await wrapper.find('[data-action="toggle-unselected"]').trigger('click')
    await flushPromises()
  }

  it('WP5_AC30 고르지 않은 파일의 "분석에 넣기"는 PATCH(true) 뒤 목록을 다시 불러 그 파일을 열고 selection-changed를 낸다', async () => {
    const updated = { ...unselected[0], selected: true, explainStatus: 'PENDING' }
    analysesApi.updateFileSelected.mockResolvedValue(updated)
    const wrapper = await mountTab({ unselectedCount: 5, mine: true })
    await openUnselected(wrapper)
    const before = analysesApi.fetchAnalysisFiles.mock.calls.length

    await wrapper.find('[data-include-file="301"]').trigger('click')
    await flushPromises()

    expect(analysesApi.updateFileSelected).toHaveBeenCalledWith(42, 301, true)
    expect(analysesApi.fetchAnalysisFiles.mock.calls.length).toBe(before + 1)
    expect(analysesApi.fetchAnalysisFiles).toHaveBeenLastCalledWith(42)
    expect(wrapper.emitted('select')).toEqual([[301]])
    expect(wrapper.emitted('selection-changed')).toEqual([[updated]])
  })

  it('WP5_AC30 넣기가 거절되면(30개·하루 한도) 서버 메시지를 보이고 목록은 그대로다', async () => {
    analysesApi.updateFileSelected.mockRejectedValue(
      apiError(409, {
        code: 'ANALYSIS_025',
        message: '분석 파일은 30개까지 고를 수 있어요. 다른 파일을 먼저 빼 주세요.',
      }),
    )
    const wrapper = await mountTab({ unselectedCount: 5, mine: true })
    await openUnselected(wrapper)

    await wrapper.find('[data-include-file="301"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="include"]').text()).toBe(
      '분석 파일은 30개까지 고를 수 있어요. 다른 파일을 먼저 빼 주세요.',
    )
    expect(wrapper.find('[data-include-file="301"]').exists()).toBe(true)
    expect(wrapper.emitted('selection-changed')).toBeUndefined()
  })

  it('WP5_AC31 분석에 든 파일의 "분석에서 빼기"는 확인 창 뒤 PATCH(false)하고 목록을 다시 불러 selection-changed를 낸다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ selected: true }))
    analysesApi.updateFileSelected.mockResolvedValue({ ...files[0], selected: false })
    const wrapper = await mountTab({ selectedFileId: 101, mine: true, unselectedCount: 5 })
    const dialog = wrapper.findComponent({ name: 'ConfirmDialog' })

    await wrapper.find('[data-action="exclude-file"]').trigger('click')
    expect(dialog.props('open')).toBe(true)
    expect(analysesApi.updateFileSelected).not.toHaveBeenCalled()
    dialog.vm.$emit('confirm')
    await flushPromises()

    expect(analysesApi.updateFileSelected).toHaveBeenCalledWith(42, 101, false)
    expect(analysesApi.fetchAnalysisFiles).toHaveBeenCalledTimes(2)
    expect(wrapper.emitted('selection-changed')).toHaveLength(1)
    expect(dialog.props('open')).toBe(false)
    expect(wrapper.find('[data-action="exclude-file"]').exists()).toBe(false)
  })

  it('WP5_AC31 마지막 1개면 서버 메시지를 보인다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ selected: true }))
    analysesApi.updateFileSelected.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_026', message: '분석 파일을 모두 뺄 수는 없어요.' }),
    )
    const wrapper = await mountTab({ selectedFileId: 101, mine: true })

    await wrapper.find('[data-action="exclude-file"]').trigger('click')
    wrapper.findComponent({ name: 'ConfirmDialog' }).vm.$emit('confirm')
    await flushPromises()

    expect(wrapper.find('[data-error="exclude"]').text()).toBe('분석 파일을 모두 뺄 수는 없어요.')
  })

  it('WP5_AC36 내 분석의 설명 없는 파일에는 목록에 "설명 없음"을 단다', async () => {
    const mineTab = await mountTab({ mine: true })
    const others = await mountTab({ mine: false })

    expect(mineTab.findAll('[data-badge="no-summary"]')).toHaveLength(1)
    expect(mineTab.find('[data-file-id="108"] [data-badge="no-summary"]').text()).toBe('설명 없음')
    expect(others.find('[data-badge="no-summary"]').exists()).toBe(false)
  })

  it('WP5_AC36 방금 넣어 설명을 만드는 중(PENDING)인 파일에는 "설명 없음"을 달지 않는다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(
      files.map((f) => (f.id === 108 ? { ...f, explainStatus: 'PENDING' } : f)),
    )
    const mineTab = await mountTab({ mine: true })

    expect(mineTab.find('[data-badge="no-summary"]').exists()).toBe(false)
  })

  it('WP5_AC31 남의 분석이거나 고르지 않은 파일에는 "분석에서 빼기"가 없다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ selected: true }))
    const others = await mountTab({ selectedFileId: 101, mine: false })
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ id: 301, selected: false }))
    const outside = await mountTab({ selectedFileId: 301, mine: true })

    expect(others.find('[data-action="exclude-file"]').exists()).toBe(false)
    expect(outside.find('[data-action="exclude-file"]').exists()).toBe(false)
  })
})

describe('AnalysisFilesTab 코드 줄 근거 (NU-1e AC-E2·AC-E3)', () => {
  const content = Array.from({ length: 40 }, (_, i) => `line ${i + 1}`).join('\n')
  const conceptItems = [
    {
      concept: { id: 1, name: 'JWT 인증 필터' },
      fileId: 101,
      startLine: 12,
      endLine: 14,
      grade: 'CODE',
      contextNote: null,
    },
    { concept: { id: 2, name: '다른 파일' }, fileId: 102, startLine: 1, endLine: 2, grade: 'AI' },
  ]
  const flows = [
    {
      id: 9,
      method: 'POST',
      path: '/api/articles',
      status: 'DONE',
      steps: [
        {
          no: 1,
          fileId: 101,
          title: '출입증 확인',
          description: '',
          startLine: 30,
          endLine: 31,
          grade: 'AI',
        },
      ],
    },
  ]

  async function mountWithEvidence(props = {}) {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ content }))
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: conceptItems, pendingCount: 0 })
    analysesApi.fetchAnalysisFlows.mockResolvedValue(flows)
    const wrapper = mount(AnalysisFilesTab, {
      props: { analysisId: 42, selectedFileId: 101, ...props },
      attachTo: document.body,
    })
    await flushPromises()
    return wrapper
  }

  const highlightedLines = (w) =>
    w
      .findAll('[data-section="file-detail"] [data-highlighted="true"]')
      .map((l) => Number(l.attributes('data-line')))

  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  afterEach(() => {
    vi.useRealTimers()
    delete window.matchMedia
    document.body.innerHTML = ''
  })

  it('NU1e AC-E2 지금 파일의 개념 위치·흐름 단계만 근거 목록에 보인다 (새 API 없이 개념·흐름 조회)', async () => {
    const wrapper = await mountWithEvidence()
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledWith(42)
    expect(analysesApi.fetchAnalysisFlows).toHaveBeenCalledWith(42)
    const items = wrapper.findAll('[data-section="code-evidence"] [data-evidence]')
    expect(items.map((i) => i.text())).toEqual([
      expect.stringContaining('JWT 인증 필터'),
      expect.stringContaining('출입증 확인'),
    ])
  })

  it('NU1e AC-E3 항목에 포인터를 두면 근거선을 그리고 0.42초 뒤 그 줄을 칠한다. 떠나면 지운다', async () => {
    const wrapper = await mountWithEvidence()
    vi.useFakeTimers()
    const item = wrapper.find('[data-evidence^="c-1-"]')
    await item.trigger('pointerenter')
    await flushPromises()
    expect(wrapper.find('[data-section="file-body"] [data-role="evidence-path"]').exists()).toBe(
      true,
    )
    expect(highlightedLines(wrapper)).toEqual([])
    vi.advanceTimersByTime(420)
    await flushPromises()
    expect(highlightedLines(wrapper)).toEqual([12, 13, 14])
    expect(item.attributes('data-on')).toBe('true')
    await item.trigger('pointerleave')
    await flushPromises()
    expect(highlightedLines(wrapper)).toEqual([])
    expect(wrapper.find('[data-role="evidence-path"]').exists()).toBe(false)
  })

  it('NU1e AC-E3 3,000줄을 넘는 파일에서 그리지 않은 줄의 근거를 미리 보면 그 줄 창을 그려 칠한다 (Codex #525)', async () => {
    const long = Array.from({ length: 5000 }, (_, i) => `line ${i + 1}`).join('\n')
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ content: long }))
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        {
          concept: { id: 7, name: '먼 곳' },
          fileId: 101,
          startLine: 4000,
          endLine: 4002,
          grade: 'CODE',
        },
      ],
      pendingCount: 0,
    })
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const wrapper = mount(AnalysisFilesTab, {
      props: { analysisId: 42, selectedFileId: 101 },
      attachTo: document.body,
    })
    await flushPromises()
    expect(wrapper.find('[data-line="4000"]').exists()).toBe(false)
    vi.useFakeTimers()
    await wrapper.find('[data-evidence^="c-7-"]').trigger('pointerenter')
    await flushPromises()
    expect(wrapper.find('[data-line="4000"]').exists()).toBe(true)
    vi.advanceTimersByTime(420)
    await flushPromises()
    expect(highlightedLines(wrapper)).toEqual([4000, 4001, 4002])
  })

  it('NU1e AC-E2 개념 연결이 바뀌면(evidenceVersion) 근거 목록을 다시 불러온다 (Codex #525)', async () => {
    const wrapper = await mountWithEvidence({ evidenceVersion: 0 })
    expect(wrapper.findAll('[data-evidence^="c-"]')).toHaveLength(1)
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [], pendingCount: 0 })
    await wrapper.setProps({ evidenceVersion: 1 })
    await flushPromises()
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledTimes(2)
    expect(wrapper.findAll('[data-evidence^="c-"]')).toHaveLength(0)
    expect(wrapper.findAll('[data-evidence^="f-"]')).toHaveLength(1)
  })

  it('NU1e AC-E3 항목을 누르면 그 줄 범위로 고정하도록 select(파일, lines)를 내고, 고정된 항목은 aria-pressed다', async () => {
    const wrapper = await mountWithEvidence()
    await wrapper.find('[data-evidence^="f-9-"]').trigger('click')
    expect(wrapper.emitted('select').at(-1)).toEqual([101, '30-31'])
    await wrapper.setProps({ highlight: { start: 30, end: 31 } })
    await flushPromises()
    expect(wrapper.find('[data-evidence^="f-9-"]').attributes('aria-pressed')).toBe('true')
    expect(highlightedLines(wrapper)).toEqual([30, 31])
  })

  it('NU1e AC-E3 고정한 근거에서 다른 근거를 미리 보고 떠나면 고정한 범위로 코드 상자를 다시 옮긴다 (Codex #525)', async () => {
    // jsdom은 배치를 하지 않으므로 줄 위치를 줄 번호 × 20px로 둔다
    const proto = HTMLElement.prototype
    const saved = ['offsetTop', 'offsetHeight', 'clientHeight'].map((k) => [
      k,
      Object.getOwnPropertyDescriptor(proto, k),
    ])
    Object.defineProperty(proto, 'offsetTop', {
      configurable: true,
      get() {
        return this.dataset?.line ? Number(this.dataset.line) * 20 : 0
      },
    })
    Object.defineProperty(proto, 'offsetHeight', { configurable: true, get: () => 20 })
    Object.defineProperty(proto, 'clientHeight', { configurable: true, get: () => 100 })
    try {
      const wrapper = await mountWithEvidence({ highlight: { start: 30, end: 31 } })
      const box = wrapper.get('[data-line="30"]').element.closest('[data-section="file-body"] *')
      const scroller = () =>
        [...wrapper.element.querySelectorAll('*')].find((el) => el.scrollTop > 0) ?? box
      const item = wrapper.find('[data-evidence^="c-1-"]')
      await item.trigger('pointerenter')
      await flushPromises()
      const previewTop = scroller().scrollTop
      expect(previewTop).toBe(220)
      await item.trigger('pointerleave')
      await flushPromises()
      expect(scroller().scrollTop).toBe(570)
      // 미리 보던 항목을 누르면 예전 고정(30줄)으로 튀지 않고 미리 본 자리에 머문다
      await item.trigger('pointerenter')
      await flushPromises()
      expect(scroller().scrollTop).toBe(220)
      await item.trigger('click')
      await flushPromises()
      expect(scroller().scrollTop).toBe(220)
    } finally {
      for (const [k, d] of saved) {
        if (d) Object.defineProperty(proto, k, d)
        else delete proto[k]
      }
    }
  })

  it('NU1e AC-G3 동작 줄이기면 선과 형광펜이 같은 틱에 보인다', async () => {
    window.matchMedia = vi.fn((query) => ({
      matches: query === '(prefers-reduced-motion: reduce)',
      media: query,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    }))
    const wrapper = await mountWithEvidence()
    await wrapper.find('[data-evidence^="c-1-"]').trigger('focus')
    await flushPromises()
    expect(highlightedLines(wrapper)).toEqual([12, 13, 14])
    expect(wrapper.find('[data-role="glow-dot"]').exists()).toBe(false)
  })

  it('NU1e AC-E3 좁은 화면 순서는 요약 → 근거 목록 → 코드 → 왜·오해다 (order)', async () => {
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [] })
    const wrapper = await mountWithEvidence()
    const body = wrapper.find('[data-section="file-body"]')
    expect(body.find('[data-paragraph="summary"]').element.closest('.order-1')).not.toBeNull()
    expect(body.find('[data-section="code-evidence"]').classes()).toContain('order-2')
    expect(body.find('[role="region"]').element.closest('.order-3')).not.toBeNull()
  })
})

describe('AnalysisFilesTab 먼저 내 말로 설명 (AX-1 AC34)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    localStorage.clear()
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisConcepts.mockResolvedValue([])
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
  })
  afterEach(() => localStorage.clear())

  it('AU-1 AC30 주인이어도 AI 설명이 바로 보이고, "내 말로 설명하기(선택)"는 그 아래에 있다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())
    const wrapper = await mountTab({ selectedFileId: 101, mine: true })

    expect(wrapper.text()).toContain('@RestController가 붙어 있어')
    expect(wrapper.find('[data-action="open-ai"]').exists()).toBe(false)
    const optional = wrapper.get('[data-section="self-explain-optional"]')
    expect(optional.text()).toContain('내 말로 설명하기')
    expect(optional.text()).toContain('(선택)')
    expect(optional.find('[data-section="self-explain"]').exists()).toBe(true)
    // 요약 문단이 선택 칸보다 앞(위)에 있다
    const summary = wrapper.get('[data-paragraph="summary"]').element
    expect(
      summary.compareDocumentPosition(optional.element) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy()
  })

  it('AC34 주인이 아니면 칸이 없고 AI 설명이 바로 보인다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())
    const wrapper = await mountTab({ selectedFileId: 101, mine: false })

    expect(wrapper.find('[data-section="self-explain"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="open-ai"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('@RestController가 붙어 있어')
  })

  it('AC34 설명이 없는 선별 밖 파일은 안내 아래에 같은 칸이 있다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ id: 301, summary: null, role: null, selected: false }),
    )
    const wrapper = await mountTab({ selectedFileId: 301, mine: true, unselectedCount: 5 })

    expect(wrapper.find('[data-state="no-summary"]').exists()).toBe(true)
    expect(wrapper.find('[data-section="self-explain"]').exists()).toBe(true)
  })

  it('AC34 전체 실행이 만든 간단 해설이 있는 선별 밖 파일은 그 해설 아래에 같은 칸이 있다 (Codex 리뷰)', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ id: 301, summary: null, role: null, selected: false }),
    )
    analysesApi.fetchFileDigest.mockResolvedValue({
      role: '태그 API 입구',
      summary: '태그 목록 요청을 받아 서비스로 넘깁니다.',
      tags: [],
      grounded: true,
      previous: null,
    })
    const wrapper = await mountTab({ selectedFileId: 301, mine: true, unselectedCount: 5 })

    expect(analysesApi.fetchFileDigest).toHaveBeenCalledWith(42, 301)
    const digest = wrapper.find('[data-section="digest-summary"]')
    expect(digest.text()).toContain('간단 해설')
    expect(digest.text()).toContain('태그 목록 요청을 받아 서비스로 넘깁니다.')
    expect(wrapper.find('[data-state="no-summary"]').exists()).toBe(false)
    expect(wrapper.find('[data-section="self-explain"]').exists()).toBe(true)
  })
})

describe('AnalysisFilesTab 파일 목록 서랍 (AU-1 AC29)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisConcepts.mockResolvedValue([])
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchFileSelfExplanations.mockResolvedValue({ items: [] })
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage())
  })

  it('AC29 파일을 고른 채 열면 목록 서랍이 접혀 있고 버튼으로 펼친다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())
    const wrapper = await mountTab({ selectedFileId: 101, mine: true })

    const toggle = wrapper.get('[data-action="toggle-file-list"]')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(wrapper.get('[data-section="file-list"]').element.style.display).toBe('none')
    await toggle.trigger('click')
    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(wrapper.get('[data-section="file-list"]').element.style.display).toBe('')
  })

  it('AC29 고른 파일이 없으면 목록이 펼쳐져 있고, 경로는 한 줄로 끝 쪽 이름을 남긴다', async () => {
    const wrapper = await mountTab({ selectedFileId: null, mine: true })
    expect(wrapper.get('[data-action="toggle-file-list"]').attributes('aria-expanded')).toBe('true')

    const long = 'backend/src/main/java/com/example/very/deep/package/name/web/TodoController.java'
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ path: long }))
    await wrapper.setProps({ selectedFileId: 101 })
    await flushPromises()
    const path = wrapper.get('[data-field="file-path"]')
    expect(path.attributes('title')).toBe(long)
    expect(path.text().startsWith('…/')).toBe(true)
    expect(path.text().endsWith('TodoController.java')).toBe(true)
  })

  it('AC32 → UX-7 AC12 "분석에서 빼기"는 "⋯ 관리" 안에 뜻 한 줄과 함께 있고 "앞부분만 읽음"에 뜻 툴팁이 있다', async () => {
    analysesApi.fetchAnalysisFile.mockResolvedValue(file({ truncated: true, aiReadChars: 1200 }))
    const wrapper = await mountTab({ selectedFileId: 101, mine: true })
    const manage = wrapper.get('details[data-fold="file-manage"]')
    expect(manage.element.open).toBe(false)
    expect(manage.get('summary').text()).toContain('관리')
    expect(manage.find('[data-action="exclude-file"]').exists()).toBe(true)
    expect(manage.text()).toContain('빼요')
    const badge = wrapper.get('[data-section="file-detail"] [data-badge="truncated"]')
    expect(badge.attributes('title')).toContain('앞부분만')
  })
})

describe('AnalysisFilesTab 학습 길 (UX-7 AC54~AC57)', () => {
  // 앞 테스트가 남긴 탭(분석 42)이 같은 진행 store를 보지 않게 다른 분석 id를 쓰고, 이 묶음의 탭은 테스트마다 내린다
  const ID = 77
  const opened = []
  async function mountUx(props) {
    const wrapper = await mountTab({ analysisId: ID, ...props })
    opened.push(wrapper)
    return wrapper
  }
  const javaFile = (partial = {}) =>
    file({
      summary: 'findAll()로 목록을 읽어 돌려줘요.',
      content:
        'class TodoController {\n  List<Todo> findAll() {\n    return repo.findAll();\n  }\n}\n',
      ...partial,
    })

  function login() {
    useAuthStore().setSession({
      accessToken: 'a',
      user: { id: 1, nickname: 'n', level: 'BEGINNER', role: 'USER' },
    })
  }

  async function openLevel(original) {
    levelApi.fetchLevels.mockResolvedValue(levelsResponse({ original }))
    levelApi.fetchExplanations.mockResolvedValue(
      explanationsResponse(original, { status: 'ORIGINAL', files: [] }),
    )
    await useAnalysisExplanationsStore().open(ID, { mine: true, loggedIn: true })
  }

  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    resetJourneys()
    window.localStorage.clear()
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(javaFile())
  })

  afterEach(() => {
    opened.splice(0).forEach((w) => w.unmount())
    resetJourneys()
    window.localStorage.clear()
  })

  it('UX-7 AC54 해설 끝이 보이면 안 읽은 파일을 한 번 읽음으로 남긴다', async () => {
    login()
    analysesApi.fetchJourney.mockResolvedValue({ read: { readFileIds: [] } })
    analysesApi.markJourneyFile.mockResolvedValue({ read: { readFileIds: [101] } })

    const wrapper = await mountUx({ selectedFileId: 101 })

    expect(analysesApi.fetchJourney).toHaveBeenCalledWith(ID)
    expect(wrapper.find('[data-role="explain-end"]').exists()).toBe(true)
    expect(analysesApi.markJourneyFile).toHaveBeenCalledTimes(1)
    expect(analysesApi.markJourneyFile).toHaveBeenCalledWith(ID, 101, true)
    expect(wrapper.get('[data-action="mark-read"]').text()).toContain('읽음 취소')
  })

  it('UX-7 AC54 "읽음 취소"·"읽음으로 표시"로 바꾸고, 취소한 뒤에는 다시 저절로 남기지 않는다', async () => {
    login()
    analysesApi.fetchJourney.mockResolvedValue({ read: { readFileIds: [101] } })
    analysesApi.markJourneyFile.mockImplementation(async (_, id, read) => ({
      read: { readFileIds: read ? [id] : [] },
    }))
    const wrapper = await mountUx({ selectedFileId: 101 })
    expect(analysesApi.markJourneyFile).not.toHaveBeenCalled()
    const button = () => wrapper.get('[data-action="mark-read"]')
    expect(button().attributes('aria-pressed')).toBe('true')

    await button().trigger('click')
    await flushPromises()
    expect(analysesApi.markJourneyFile).toHaveBeenLastCalledWith(ID, 101, false)
    expect(button().text()).toContain('읽음으로 표시')
    expect(button().attributes('aria-pressed')).toBe('false')
    expect(analysesApi.markJourneyFile).toHaveBeenCalledTimes(1)

    await button().trigger('click')
    await flushPromises()
    expect(analysesApi.markJourneyFile).toHaveBeenLastCalledWith(ID, 101, true)
    expect(button().text()).toContain('읽음 취소')
  })

  it('UX-7 AC54 비회원은 진행을 부르지 않고 읽음 버튼이 없다', async () => {
    const wrapper = await mountUx({ selectedFileId: 101 })

    expect(analysesApi.fetchJourney).not.toHaveBeenCalled()
    expect(wrapper.find('[data-action="mark-read"]').exists()).toBe(false)
    expect(analysesApi.markJourneyFile).not.toHaveBeenCalled()
  })

  it('UX-7 AC55 해설 끝 "다음 읽을 파일 →"은 읽는 순서의 다음 파일을 고른다', async () => {
    const wrapper = await mountUx({
      selectedFileId: 101,
      readingOrder: [{ fileId: 101 }, { fileId: 109 }],
    })

    const next = wrapper.get('[data-action="next-file"]')
    expect(next.text()).toContain('다음 읽을 파일')
    expect(next.text()).toContain('App.vue')
    await next.trigger('click')
    expect(wrapper.emitted('select')).toEqual([[109]])
  })

  it('UX-7 AC55 읽는 순서의 마지막이면 같은 층 다음 파일, 그것도 없으면 숨긴다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue([
      ...files,
      { id: 103, path: 'src/AuthController.java', layer: 'controller', summary: '설명' },
    ])
    const wrapper = await mountUx({
      analysisId: ID,
      selectedFileId: 101,
      readingOrder: [{ fileId: 101 }],
    })
    await wrapper.get('[data-action="next-file"]').trigger('click')
    expect(wrapper.emitted('select')).toEqual([[103]])

    analysesApi.fetchAnalysisFile.mockResolvedValue(javaFile({ id: 102, layer: 'service' }))
    await wrapper.setProps({ selectedFileId: 102 })
    await flushPromises()
    expect(wrapper.find('[data-action="next-file"]').exists()).toBe(false)
  })

  it('UX-7 AC56 입문·주니어 주인은 해설 전에 "먼저 내 말로 써 보기 / 바로 보기"를 고르고, "바로 보기"는 분석마다 기억한다', async () => {
    login()
    analysesApi.fetchJourney.mockResolvedValue({ read: { readFileIds: [] } })
    analysesApi.markJourneyFile.mockResolvedValue({ read: { readFileIds: [101] } })
    await openLevel('BEGINNER')
    const wrapper = await mountUx({ selectedFileId: 101, mine: true })

    expect(wrapper.find('[data-section="explain-gate"]').exists()).toBe(true)
    expect(wrapper.find('[data-paragraph="summary"]').exists()).toBe(false)
    // 접힌 해설은 끝까지 본 것이 아니라 읽음으로 남기지 않는다 (AC54)
    expect(analysesApi.markJourneyFile).not.toHaveBeenCalled()

    await wrapper.get('[data-action="show-explain"]').trigger('click')
    expect(wrapper.find('[data-paragraph="summary"]').exists()).toBe(true)
    expect(window.localStorage.getItem('vibenote.explainGate.77')).toBe('show')
    await flushPromises()
    expect(analysesApi.markJourneyFile).toHaveBeenCalledWith(ID, 101, true)

    const again = await mountUx({ selectedFileId: 101, mine: true })
    expect(again.find('[data-section="explain-gate"]').exists()).toBe(false)
    expect(again.find('[data-paragraph="summary"]').exists()).toBe(true)
  })

  it('UX-7 AC56 "먼저 내 말로 써 보기"를 고르면 내 말 칸으로 가고 해설은 "AI 해설 보기"로 접혀 있다', async () => {
    await openLevel('JUNIOR')
    const scrolled = []
    const original = Element.prototype.scrollIntoView
    Element.prototype.scrollIntoView = function () {
      scrolled.push(this.getAttribute('data-section'))
    }
    try {
      const wrapper = await mountUx({ selectedFileId: 101, mine: true })
      await wrapper.get('[data-action="self-first"]').trigger('click')
      await flushPromises()

      expect(window.localStorage.getItem('vibenote.explainGate.77')).toBe('self')
      expect(scrolled).toContain('self-explain-optional')
      expect(wrapper.find('[data-paragraph="summary"]').exists()).toBe(false)
      const reveal = wrapper.get('[data-action="reveal-explain"]')
      expect(reveal.text()).toContain('AI 해설 보기')

      await reveal.trigger('click')
      expect(wrapper.find('[data-paragraph="summary"]').exists()).toBe(true)
    } finally {
      Element.prototype.scrollIntoView = original
    }
  })

  it('UX-7 AC56 숙련 수준과 남의 분석은 바로 펼친다', async () => {
    await openLevel('SENIOR')
    const senior = await mountUx({ selectedFileId: 101, mine: true })
    expect(senior.find('[data-section="explain-gate"]').exists()).toBe(false)
    expect(senior.find('[data-paragraph="summary"]').exists()).toBe(true)

    setActivePinia(createPinia())
    await openLevel('BEGINNER')
    const others = await mountUx({ selectedFileId: 101, mine: false })
    expect(others.find('[data-section="explain-gate"]').exists()).toBe(false)
    expect(others.find('[data-paragraph="summary"]').exists()).toBe(true)
  })

  it('UX-7 AC57 해설 속 메서드 이름을 누르면 코드 그 줄을 고른다', async () => {
    const wrapper = await mountUx({ selectedFileId: 101 })

    const symbol = wrapper.get('[data-action="goto-symbol"]')
    expect(symbol.attributes('data-symbol')).toBe('findAll')
    await symbol.trigger('click')
    expect(wrapper.emitted('select')).toEqual([[101, '2']])
  })
})

describe('AnalysisFilesTab 전체 해설 배지 (UX-8 AC36)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
  })

  it('AC36 선별 밖 파일에 전체 실행(EXPLAIN) 해설이 있으면 자세한 해설과 "전체 해설" 배지, 간단 해설은 없다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(
      file({ selected: false, explanationSource: 'FULL_RUN' }),
    )
    const wrapper = await mountTab({ selectedFileId: 101 })

    const detail = wrapper.get('[data-section="file-detail"]')
    expect(detail.get('[data-badge="full-explain"]').text()).toBe('전체 해설')
    expect(detail.text()).toContain('@RestController가 붙어 있어')
    expect(detail.find('[data-section="digest-summary"]').exists()).toBe(false)
    expect(analysesApi.fetchFileDigest).not.toHaveBeenCalled()
  })

  it('AC36 해설 출처가 전체 실행이 아니면 배지가 없다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(files)
    analysesApi.fetchAnalysisFile.mockResolvedValue(file())
    const wrapper = await mountTab({ selectedFileId: 101 })

    expect(wrapper.find('[data-badge="full-explain"]').exists()).toBe(false)
  })
})
