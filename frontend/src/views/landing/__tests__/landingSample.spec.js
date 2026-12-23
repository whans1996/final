import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, h } from 'vue'
import { flushPromises, mount } from '@vue/test-utils'
import sample from '../sample.json'

// Shiki는 불러오지 않고 평문으로 그린다 (줄 구조·형광펜은 같다)
vi.mock('@/composables/useShiki', () => ({ useShiki: () => ({ tokenize: async () => null }) }))

const reduced = { value: false }
vi.mock('@/composables/useReducedMotion', () => ({ useReducedMotion: () => reduced }))

const { default: LandingSample } = await import('../LandingSample.vue')

// 구조 그래프(Vue Flow)는 넘긴 값만 보이고 open-file을 낼 수 있는 가짜로 바꾼다
const GraphStub = defineComponent({
  name: 'StructureGraphLoader',
  props: { structure: Object, openableFileIds: Array },
  emits: ['open-file'],
  setup(props) {
    return () =>
      h('div', {
        'data-role': 'graph-stub',
        'data-nodes': props.structure.nodes.length,
        'data-edges': props.structure.edges.length,
        'data-openable': JSON.stringify(props.openableFileIds),
      })
  },
})

const stubs = {
  StructureGraphLoader: GraphStub,
  LandingQuiz: { template: '<div data-role="quiz-stub" />' },
  RouterLink: { props: ['to'], template: '<a :href="to"><slot /></a>' },
}

function mountSample(props = {}) {
  return mount(LandingSample, { props, global: { stubs }, attachTo: document.body })
}

const codeBox = (w) => w.get('[data-code-box]')
const highlightedLines = (w) =>
  w
    .findAll('[data-code-box] [data-highlighted="true"]')
    .map((l) => Number(l.attributes('data-line')))
const shownFileId = (w) => Number(w.get('[data-role="code"]').attributes('data-file-id'))
const levelText = (w) => w.get('[data-role="overview"]').text()

let scrollIntoView
beforeEach(() => {
  reduced.value = false
  scrollIntoView = vi.fn()
  Element.prototype.scrollIntoView = scrollIntoView
  Element.prototype.scrollTo = vi.fn()
})
afterEach(() => {
  delete Element.prototype.scrollIntoView
  delete Element.prototype.scrollTo
  document.body.innerHTML = ''
})

describe('LandingSample 체험 진입 (FR-1b AC15)', () => {
  it('FR-1b AC15 "샘플 흐름 따라가 보기" 링크가 체험 화면(trial)으로 간다', async () => {
    const wrapper = mount(LandingSample, {
      global: {
        stubs: {
          ...stubs,
          RouterLink: {
            props: ['to'],
            template: '<a :data-to="JSON.stringify(to)"><slot /></a>',
          },
        },
      },
    })
    await flushPromises()
    const link = wrapper.get('[data-action="trial"]')
    expect(link.text()).toContain('샘플 흐름 따라가 보기')
    expect(JSON.parse(link.attributes('data-to'))).toEqual({ name: 'trial' })
    wrapper.unmount()
  })
})

describe('LandingSample 수준 탭 (LP-1 AC4)', () => {
  it('AC4 기본은 주니어 탭이고 그 수준의 요약·기술·레이어 역할·파일 역할·읽기 순서 이유를 보인다', async () => {
    const w = mountSample()
    await flushPromises()

    const junior = sample.levels.JUNIOR
    expect(w.get('[role="tab"][aria-selected="true"]').text()).toBe('주니어')
    expect(levelText(w)).toContain(junior.overview.summary)
    expect(levelText(w)).toContain(junior.overview.techStack[0])
    expect(levelText(w)).toContain(junior.overview.layers[0].role)
    expect(w.get('[data-role="file-list"]').text()).toContain(junior.files[0].role)
    expect(w.get('[data-role="reading-order"]').text()).toContain(
      junior.overview.readingOrder[0].reason,
    )
  })

  it('AC4 탭을 바꾸면 설명만 바뀌고 개념·지금 파일·형광펜은 그대로다', async () => {
    const w = mountSample()
    await flushPromises()
    const before = { file: shownFileId(w), lines: highlightedLines(w) }

    const tab = w.findAll('[role="tab"]').find((t) => t.text() === '입문')
    await tab.trigger('mousedown', { button: 0 })
    await flushPromises()

    const beginner = sample.levels.BEGINNER
    expect(w.get('[role="tab"][aria-selected="true"]').text()).toBe('입문')
    expect(levelText(w)).toContain(beginner.overview.summary)
    expect(w.get('[data-role="file-list"]').text()).toContain(beginner.files[0].role)
    expect(w.get('[data-role="reading-order"]').text()).toContain(
      beginner.overview.readingOrder[0].reason,
    )
    expect(w.get('[data-role="file-summary"]').text()).toContain(
      beginner.files.find((f) => f.id === before.file).summary,
    )
    expect(shownFileId(w)).toBe(before.file)
    expect(highlightedLines(w)).toEqual(before.lines)
    expect(w.findAll('[data-concept-index]')).toHaveLength(sample.concepts.items.length)
  })
})

describe('LandingSample 코드 상자 (LP-1 AC5·AC6)', () => {
  it('AC6 첫 개념이 고른 상태로 시작해 그 파일과 lineHint 범위를 형광펜으로 보인다', async () => {
    const w = mountSample()
    await flushPromises()

    const first = sample.concepts.items[0]
    expect(shownFileId(w)).toBe(first.fileId)
    expect(highlightedLines(w)).toEqual([25, 26, 27, 28, 29, 30])
    expect(w.get('[data-concept-index="0"]').attributes('aria-pressed')).toBe('true')
    expect(w.find('[data-code-box] .replay-sweep').exists()).toBe(false)
  })

  it('AC6 첫 화면에서 페이지를 스크롤하지 않는다 (scrollIntoView를 부르지 않음)', async () => {
    mountSample()
    await flushPromises()

    expect(scrollIntoView).not.toHaveBeenCalled()
  })

  it('AC5 머리 주석(headerLines)을 접고 원문 줄 번호를 쓴다, 파일 목록 3개에 경로·레이어가 있다', async () => {
    const w = mountSample()
    await flushPromises()

    const file = sample.files.find((f) => f.id === sample.concepts.items[0].fileId)
    expect(w.get('[data-action="toggle-fold"]').text()).toContain(
      `라이선스 머리 주석 ${file.headerLines}줄`,
    )
    expect(codeBox(w).find('[data-line]').attributes('data-line')).toBe(
      String(file.headerLines + 1),
    )
    const rows = w.findAll('[data-role="file-list"] [data-file-id]')
    expect(rows).toHaveLength(3)
    expect(rows[0].text()).toContain('SampleXmlApplication.java')
  })

  it('AC5 파일 목록에서 파일을 고르면 그 파일을 형광펜 없이 보인다', async () => {
    const w = mountSample()
    await flushPromises()

    await w.get('[data-role="file-list"] [data-file-id="7"]').trigger('click')
    await flushPromises()

    expect(shownFileId(w)).toBe(7)
    expect(highlightedLines(w)).toEqual([])
    expect(w.get('[data-role="file-list"] [data-file-id="7"]').attributes('aria-pressed')).toBe(
      'true',
    )
    expect(w.get('[data-concept-index="0"]').attributes('aria-pressed')).toBe('false')
  })
})

describe('LandingSample 개념 (LP-1 AC7)', () => {
  it('AC7 개념을 누르면 그 파일로 바꾸고 lineHint를 형광펜으로 칠한다 (animate)', async () => {
    const w = mountSample()
    await flushPromises()

    await w.get('[data-concept-index="2"]').trigger('click') // L22-L25, CityMapper.xml
    await flushPromises()

    expect(shownFileId(w)).toBe(12)
    expect(highlightedLines(w)).toEqual([22, 23, 24, 25])
    expect(w.find('[data-code-box] .replay-sweep').exists()).toBe(true)
    expect(w.get('[data-concept-index="2"]').attributes('aria-pressed')).toBe('true')
    expect(w.get('[data-concept-index="0"]').attributes('aria-pressed')).toBe('false')
    expect(w.get('[data-role="concept-note"]').text()).toBe(sample.concepts.items[2].contextNote)

    await w.get('[data-concept-index="1"]').trigger('click') // L24
    await flushPromises()
    expect(highlightedLines(w)).toEqual([24])
  })

  it('AC7 reduced-motion이면 칠하는 연출 없이 칠한다', async () => {
    reduced.value = true
    const w = mountSample()
    await flushPromises()

    await w.get('[data-concept-index="2"]').trigger('click')
    await flushPromises()

    expect(highlightedLines(w)).toEqual([22, 23, 24, 25])
    expect(w.find('[data-code-box] .replay-sweep').exists()).toBe(false)
  })

  it('AC7 개념마다 "카드 보기" 링크가 /concepts?keyword=<이름>(URL 인코딩)이다', async () => {
    const w = mountSample()
    await flushPromises()

    const links = w.findAll('[data-action="concept-card"]')
    expect(links).toHaveLength(sample.concepts.items.length)
    expect(links[1].attributes('href')).toBe(
      `/concepts?keyword=${encodeURIComponent(sample.concepts.items[1].concept.name)}`,
    )
    expect(links[1].text()).toContain('카드 보기')
  })

  it.each([
    ['읽을 수 없으면', 'line 3'],
    ['파일 줄 수를 넘으면', 'L900-L905'],
  ])('AC7 lineHint를 %s 파일만 바꾸고 형광펜은 칠하지 않는다', async (_, lineHint) => {
    const items = [sample.concepts.items[0], { ...sample.concepts.items[1], lineHint }]
    const w = mountSample({ sample: { ...sample, concepts: { ...sample.concepts, items } } })
    await flushPromises()

    await w.get('[data-concept-index="1"]').trigger('click')
    await flushPromises()

    expect(shownFileId(w)).toBe(12)
    expect(highlightedLines(w)).toEqual([])
  })
})

describe('LandingSample 읽기 순서 (LP-1 AC8)', () => {
  it('AC8 읽기 순서 5개를 순서대로 보이고, 샘플에 있는 파일(3·7·12)만 버튼이다', async () => {
    const w = mountSample()
    await flushPromises()

    const steps = w.findAll('[data-role="reading-order"] li')
    const order = sample.levels.JUNIOR.overview.readingOrder
    expect(steps).toHaveLength(order.length)
    steps.forEach((step, i) => expect(step.text()).toContain(order[i].path))
    const buttons = w.findAll('[data-role="reading-order"] button')
    expect(buttons.map((b) => Number(b.attributes('data-file-id')))).toEqual([7, 12, 3])
    expect(steps[0].find('button').exists()).toBe(false) // City.java(5)
    expect(steps[4].find('button').exists()).toBe(false) // application.properties(9)
  })

  it('AC8 읽기 순서 버튼을 누르면 그 파일을 형광펜 없이 보인다', async () => {
    const w = mountSample()
    await flushPromises()

    await w.get('[data-role="reading-order"] button[data-file-id="12"]').trigger('click')
    await flushPromises()

    expect(shownFileId(w)).toBe(12)
    expect(highlightedLines(w)).toEqual([])
  })
})

describe('LandingSample 코드 지도 (LP-1 AC9)', () => {
  it('AC9 구조 그래프에 sample.structure와 코드를 열 수 있는 파일(3·7·12)을 넘긴다', async () => {
    const w = mountSample()
    await flushPromises()

    const graph = w.get('[data-role="graph-stub"]')
    expect(graph.attributes('data-nodes')).toBe('14')
    expect(graph.attributes('data-edges')).toBe('7')
    expect(JSON.parse(graph.attributes('data-openable'))).toEqual([3, 7, 12])
  })

  it('AC9 그래프에서 "이 파일 코드 보기"를 누르면 그 파일(형광펜 없음)로 바꾸고 코드 상자로 스크롤한다', async () => {
    const w = mountSample()
    await flushPromises()

    w.getComponent(GraphStub).vm.$emit('open-file', 7)
    await flushPromises()

    expect(shownFileId(w)).toBe(7)
    expect(highlightedLines(w)).toEqual([])
    // 코드 절이 화면에 조금 걸쳐 있어도 맨 위로 올린다 (nearest면 움직이지 않는다, ui-verifier)
    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'smooth', block: 'start' })
    expect(scrollIntoView.mock.contexts.at(-1)).toBe(w.get('[data-role="code"]').element)
    expect(document.activeElement).toBe(w.get('[data-code-box]').element)
  })

  it('AC7 개념을 누를 때 코드 상자가 화면에 다 보이면 스크롤하지 않고, 화면 밖이면 코드 절 맨 위로 올린다', async () => {
    const w = mountSample()
    await flushPromises()
    const box = w.get('[data-code-box]').element
    box.getBoundingClientRect = () => ({ top: 100, bottom: 500 })

    await w.get('[data-concept-index="1"]').trigger('click')
    await flushPromises()
    expect(scrollIntoView).not.toHaveBeenCalled()

    box.getBoundingClientRect = () => ({ top: -300, bottom: 100 })
    await w.get('[data-concept-index="2"]').trigger('click')
    await flushPromises()
    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'smooth', block: 'start' })
  })
})

describe('LandingSample 출처 (LP-1 AC11)', () => {
  it('AC11 출처 문구·원본 링크(새 탭, noopener)·사람이 다듬었다는 안내를 보인다', async () => {
    const w = mountSample()
    await flushPromises()

    const source = w.get('[data-role="source"]')
    expect(source.text()).toContain(sample.source.attribution)
    expect(source.text()).toContain('AI가 만든 결과를 사람이 다듬었어요')
    const link = source.get('a[target="_blank"]')
    expect(link.attributes('href')).toBe(sample.source.url)
    expect(link.attributes('rel')).toBe('noopener noreferrer')
  })

  it('AC11 curated가 false면 다듬었다는 안내를 보이지 않는다', async () => {
    const generatedBy = { ...sample.source.generatedBy, curated: false }
    const w = mountSample({ sample: { ...sample, source: { ...sample.source, generatedBy } } })
    await flushPromises()

    expect(w.get('[data-role="source"]').text()).not.toContain('사람이 다듬었어요')
  })
})
