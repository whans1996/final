import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import CodeEvidenceList, { evidenceForFile } from '@/components/analysis/CodeEvidenceList.vue'

const concepts = [
  {
    concept: { id: 1, name: 'JWT 인증 필터' },
    fileId: 101,
    startLine: 12,
    endLine: 20,
    grade: 'CODE',
    contextNote: '요청마다 토큰을 확인해요',
  },
  { concept: { id: 2, name: '다른 파일' }, fileId: 102, startLine: 3, endLine: 4, grade: 'CODE' },
  { concept: { id: 3, name: '줄 없음' }, fileId: 101, startLine: null, endLine: null, grade: 'AI' },
  { concept: { id: 4, name: '빈 설정' }, fileId: 101, startLine: 3, endLine: 3, grade: 'AI' },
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
        description: '토큰 검사',
        startLine: 30,
        endLine: 34,
        grade: 'CODE',
      },
      {
        no: 2,
        fileId: 102,
        title: '저장',
        description: '',
        startLine: 5,
        endLine: 6,
        grade: 'CODE',
      },
    ],
  },
  { id: 10, method: 'GET', path: '/x', status: 'PENDING', steps: null },
]

describe('CodeEvidenceList (NU-1e AC-E2)', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('NU1e AC-E2 개념 위치·흐름 단계 중 지금 파일이고 줄 범위가 있는 것만 줄 순서로 모은다', () => {
    const items = evidenceForFile(101, concepts, flows)
    expect(items.map((i) => i.name)).toEqual(['빈 설정', 'JWT 인증 필터', '출입증 확인'])
    expect(items[2]).toMatchObject({
      kind: '흐름 1단계 · POST /api/articles',
      startLine: 30,
      endLine: 34,
      grade: 'CODE',
    })
    expect(evidenceForFile(null, concepts, flows)).toEqual([])
    expect(evidenceForFile(101, undefined, null)).toEqual([])
  })

  it('NU1e AC-E2 등급은 ■ 코드로 확인(실선)·□ AI 해석(점선)으로 모양과 글자가 함께 갈린다', () => {
    const wrapper = mount(CodeEvidenceList, {
      props: { items: evidenceForFile(101, concepts, flows) },
    })
    expect(wrapper.find('h4').text()).toBe('코드 줄로 확인한 설명')
    const code = wrapper.find('[data-grade="CODE"]')
    const ai = wrapper.find('[data-grade="AI"]')
    expect(code.classes()).toContain('border-solid')
    expect(code.text()).toContain('■')
    expect(code.text()).toContain('코드로 확인')
    expect(ai.classes()).toContain('border-dashed')
    expect(ai.text()).toContain('□')
    expect(ai.text()).toContain('AI 해석')
    expect(code.find('[data-role="lines"]').text()).toBe('12–20줄')
  })

  it('NU1e AC-E3 포인터·포커스는 preview·leave, 누르면 pin을 내고 고정 항목은 aria-pressed다', async () => {
    const items = evidenceForFile(101, concepts, flows)
    const wrapper = mount(CodeEvidenceList, {
      props: { items, pinnedKey: items[1].key, activeKey: items[1].key },
      attachTo: document.body,
    })
    const buttons = wrapper.findAll('[data-evidence]')
    expect(buttons[1].attributes('aria-pressed')).toBe('true')
    expect(buttons[1].attributes('data-on')).toBe('true')
    expect(buttons[0].attributes('aria-pressed')).toBe('false')
    await buttons[0].trigger('focus')
    await buttons[0].trigger('blur')
    await buttons[2].trigger('pointerenter')
    await buttons[2].trigger('click')
    expect(wrapper.emitted('preview').map(([i]) => i.key)).toEqual([items[0].key, items[2].key])
    expect(wrapper.emitted('leave')[0][0].key).toBe(items[0].key)
    expect(wrapper.emitted('pin')[0][0].key).toBe(items[2].key)
    expect(wrapper.vm.itemEl(items[2].key)).toBe(buttons[2].element)
  })

  it('NU1e AC-E2 이 파일을 가리키는 항목이 없으면 AI 해석만이라는 안내를 보인다', () => {
    const wrapper = mount(CodeEvidenceList, { props: { items: [] } })
    expect(wrapper.find('[data-message="no-evidence"]').text()).toContain('AI 해석만으로 쓴 글')
  })
})
