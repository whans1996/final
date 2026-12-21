import { afterEach, describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'

const EVIDENCE = {
  path: 'src/main/java/com/studymate/study/StudyService.java',
  quote: 'studyMapper.insert(study);',
  fileId: 412,
  startLine: 31,
  endLine: 33,
}

const wrappers = []
afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
})

function mountLink(props) {
  const wrapper = mount(EvidenceLink, {
    props: { analysisId: 42, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  wrappers.push(wrapper)
  return wrapper
}

describe('EvidenceLink 내 코드 근거 링크 (NU-3 AC4)', () => {
  it('AC4 근거가 있으면 "내 코드에서 확인 · 파일이름:a–b" 링크가 그 분석 파일 탭의 줄로 가고 전체 경로는 title이다', () => {
    const wrapper = mountLink({ evidence: EVIDENCE })
    const link = wrapper.get('[data-action="open-evidence"]')
    expect(link.text()).toMatch(/^내 코드에서 확인\s*·\s*StudyService\.java:31–33$/)
    expect(link.attributes('title')).toBe(EVIDENCE.path)
    expect(wrapper.getComponent(RouterLinkStub).props('to')).toBe(
      '/analyses/42/map?tab=files&file=412&lines=31-33',
    )
  })

  it('AC4 인용문은 링크 아래 코드 글꼴로 보이고 5줄까지만 보인다', () => {
    const quote = ['a1', 'a2', 'a3', 'a4', 'a5', 'a6'].join('\n')
    const wrapper = mountLink({ evidence: { ...EVIDENCE, quote } })
    const pre = wrapper.get('[data-part="evidence-quote"]')
    expect(pre.classes()).toContain('font-mono')
    expect(pre.text()).toBe('a1\na2\na3\na4\na5')
  })

  it('AC4 인용을 원문에서 못 찾아 줄이 없으면 파일까지만 가고 이름에 줄이 없다', () => {
    const wrapper = mountLink({ evidence: { ...EVIDENCE, startLine: null, endLine: null } })
    expect(wrapper.get('[data-action="open-evidence"]').text()).toMatch(/StudyService\.java$/)
    expect(wrapper.getComponent(RouterLinkStub).props('to')).toBe(
      '/analyses/42/map?tab=files&file=412',
    )
  })

  it('AC4 개념 등장 위치(대체)는 같은 주소 규칙에 "개념이 나온 줄"이라고 적고 인용이 없다', () => {
    const wrapper = mountLink({
      evidence: { fileId: 9, filePath: 'src/auth/JwtProvider.java', startLine: 24, endLine: 40 },
      note: '개념이 나온 줄',
    })
    expect(wrapper.get('[data-role="evidence-note"]').text()).toBe('개념이 나온 줄')
    expect(wrapper.get('[data-action="open-evidence"]').text()).toContain('JwtProvider.java:24–40')
    expect(wrapper.getComponent(RouterLinkStub).props('to')).toBe(
      '/analyses/42/map?tab=files&file=9&lines=24-40',
    )
    expect(wrapper.find('[data-part="evidence-quote"]').exists()).toBe(false)
  })

  it('AC4 파일이 없거나 분석 ID가 없으면 링크가 없다', () => {
    expect(
      mountLink({ evidence: { ...EVIDENCE, fileId: null } })
        .find('[data-action="open-evidence"]')
        .exists(),
    ).toBe(false)
    expect(
      mountLink({ analysisId: null, evidence: EVIDENCE })
        .find('[data-action="open-evidence"]')
        .exists(),
    ).toBe(false)
  })

  it('AC6 action·label을 바꿔 다른 자리(오늘 복습 뒷면)에서도 같은 주소로 쓴다', () => {
    const wrapper = mountLink({
      evidence: { fileId: 9, filePath: 'a/B.java', startLine: 2, endLine: 2 },
      label: '내 코드에서 보기',
      action: 'open-my-code',
    })
    const link = wrapper.get('[data-action="open-my-code"]')
    expect(link.text()).toMatch(/^내 코드에서 보기\s*·\s*B\.java:2$/)
    expect(wrapper.getComponent(RouterLinkStub).props('to')).toBe(
      '/analyses/42/map?tab=files&file=9&lines=2',
    )
  })
})
