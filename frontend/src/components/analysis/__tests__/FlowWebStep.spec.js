import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import FlowWebStep from '@/components/analysis/FlowWebStep.vue'
import { webStepText } from '@/utils/webLayerTemplates'

function step(partial) {
  return {
    key: 'DISPATCHER',
    evidence: [{ fileId: 101, path: 'src/main/java/todo/TodoController.java', line: 12 }],
    moreEvidence: 0,
    concepts: [
      { id: 158, name: 'DispatcherServlet 요청 처리 흐름' },
      { id: 168, name: '@RestController와 요청 매핑' },
    ],
    ...partial,
  }
}

function render(props) {
  return mount(FlowWebStep, {
    props: { step: step(), ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('FlowWebStep (W-1 AC11)', () => {
  it('AC11 지금 수준의 고정 글과 근거 경로:줄, 카드 링크를 보인다', () => {
    const wrapper = render({ level: 'SENIOR' })

    expect(wrapper.text()).toContain('웹 바깥 층')
    expect(wrapper.text()).toContain('DispatcherServlet이 컨트롤러를 찾음')
    expect(wrapper.find('[data-web-text]').text()).toBe(
      webStepText('DISPATCHER', 'SENIOR').description,
    )
    expect(wrapper.find('[data-action="open-evidence"]').text()).toContain(':12')
    const links = wrapper.findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.props('to'))).toEqual(['/concepts/158', '/concepts/168'])
    expect(links[0].text()).toBe('DispatcherServlet 요청 처리 흐름')
  })

  it('AC11 fileId가 있는 근거를 누르면 select-file, 선별 밖(null)은 글자만', async () => {
    const wrapper = render({
      step: step({
        evidence: [
          { fileId: 101, path: 'A.java', line: 3 },
          { fileId: null, path: 'Outside.java', line: 7 },
        ],
        moreEvidence: 2,
      }),
    })

    await wrapper.find('[data-action="open-evidence"]').trigger('click')
    // WP-5 AC10: 근거 줄까지 간다
    expect(wrapper.emitted('select-file')).toEqual([[101, '3']])
    expect(wrapper.findAll('[data-action="open-evidence"]')).toHaveLength(1)
    expect(wrapper.find('[data-evidence-outside]').text()).toContain('Outside.java:7')
    expect(wrapper.find('[data-more-evidence]').text()).toBe('외 2곳')
  })

  it('AC13 근거 경로는 flex 줄 안에서도 줄어들고 아무 데서나 줄바꿈된다 (375px, `/` 없는 긴 파일 이름)', () => {
    const wrapper = render({
      step: step({
        evidence: [
          { fileId: 101, path: 'AnalysisExplanationLevelController.java', line: 123 },
          { fileId: null, path: 'OutsideVeryLongFileNameWithoutSlash.java', line: 7 },
        ],
      }),
    })

    for (const el of [
      wrapper.find('[data-action="open-evidence"]'),
      wrapper.find('[data-evidence-outside]'),
    ]) {
      expect(el.classes()).toEqual(expect.arrayContaining(['min-w-0', 'wrap-anywhere']))
    }
  })

  it('AC11 카드가 없으면 칩 목록이 없고, 모르는 key는 그리지 않는다', () => {
    expect(
      render({ step: step({ concepts: [] }) })
        .find('ul')
        .exists(),
    ).toBe(false)
    expect(
      render({ step: step({ key: 'NEW_KIND' }) })
        .find('li')
        .exists(),
    ).toBe(false)
  })

  it('WP5_AC2 웹 단계는 언제나 ■ 코드로 확인이다', () => {
    const mark = render().get('[data-e2e="grade-mark"]')
    expect(mark.attributes('data-grade')).toBe('CODE')
    expect(mark.text()).toContain('■')
  })
})
