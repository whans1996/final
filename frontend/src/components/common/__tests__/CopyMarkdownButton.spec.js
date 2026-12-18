import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import CopyMarkdownButton from '@/components/common/CopyMarkdownButton.vue'
import { apiError } from '@/views/__tests__/viewTestUtils'

const REPO = 'https://github.com/whans/todo-app'
const MD = `# todo\n\n- 저장소: ${REPO} · 수준: 주니어\n- 근거: [a.js#L1](${REPO}/blob/abc/a.js#L1)`

let writeText
beforeEach(() => {
  writeText = vi.fn().mockResolvedValue(undefined)
  vi.stubGlobal('navigator', { clipboard: { writeText } })
})
afterEach(() => {
  vi.unstubAllGlobals()
})

function mountButton(props = {}) {
  return mount(CopyMarkdownButton, {
    props: { load: vi.fn().mockResolvedValue(MD), repoUrl: REPO, ...props },
    attachTo: document.body,
  })
}
const open = async (w) => {
  await w.get('[data-action="copy-markdown"]').trigger('click')
}
const checkbox = (w) => w.get('input[type="checkbox"][name="include-links"]')

describe('CopyMarkdownButton (NU-3 AC36·AC37)', () => {
  it('AC36 "Markdown 복사"를 누르면 확인 칸이 열리고 "저장소 링크 넣기"는 includeLinks 기본값을 따른다', async () => {
    const off = mountButton()
    expect(off.find('[data-role="copy-markdown-panel"]').exists()).toBe(false)
    expect(off.get('[data-action="copy-markdown"]').attributes('aria-expanded')).toBe('false')
    await open(off)
    expect(off.get('[data-action="copy-markdown"]').attributes('aria-expanded')).toBe('true')
    expect(off.get('[data-role="copy-markdown-panel"]').text()).toContain('저장소 링크 넣기')
    expect(checkbox(off).element.checked).toBe(false)

    const on = mountButton({ includeLinks: true })
    await open(on)
    expect(checkbox(on).element.checked).toBe(true)
  })

  it('AC36 링크를 끈 채 복사하면 저장소 주소 조각·링크를 빼고 넣고 role=status로 알린다', async () => {
    const load = vi.fn().mockResolvedValue(MD)
    const w = mountButton({ load })
    await open(w)

    await w.get('[data-action="copy-markdown-confirm"]').trigger('click')
    await flushPromises()

    expect(load).toHaveBeenCalledTimes(1)
    expect(writeText).toHaveBeenCalledWith('# todo\n\n- 수준: 주니어\n- 근거: a.js#L1')
    expect(w.get('[role="status"]').text()).toBe('복사했어요. 노션에 붙여 넣으세요')
    expect(w.find('[data-role="copy-markdown-panel"]').exists()).toBe(false)
  })

  it('AC36 링크를 켜면 받은 Markdown 그대로 넣는다', async () => {
    const w = mountButton()
    await open(w)
    await checkbox(w).setValue(true)

    await w.get('[data-action="copy-markdown-confirm"]').trigger('click')
    await flushPromises()

    expect(writeText).toHaveBeenCalledWith(MD)
  })

  it('AC37 클립보드를 쓸 수 없으면 실패를 알리고 내려받기 버튼을 안내한다 (오류를 삼키지 않는다)', async () => {
    vi.stubGlobal('navigator', {})
    const w = mountButton()
    await open(w)

    await w.get('[data-action="copy-markdown-confirm"]').trigger('click')
    await flushPromises()

    const alert = w.get('[role="alert"]')
    expect(alert.text()).toContain('클립보드를 쓸 수 없어요')
    expect(alert.text()).toContain('Markdown 내보내기')
    expect(w.get('[role="status"]').text()).toBe('')
  })

  it('AC37 권한이 거부되어도 실패를 알린다', async () => {
    writeText.mockRejectedValue(Object.assign(new Error('denied'), { name: 'NotAllowedError' }))
    const w = mountButton({ downloadLabel: 'Markdown으로 내보내기' })
    await open(w)

    await w.get('[data-action="copy-markdown-confirm"]').trigger('click')
    await flushPromises()

    expect(w.get('[role="alert"]').text()).toContain('클립보드에 넣지 못했어요')
    expect(w.get('[role="alert"]').text()).toContain('Markdown으로 내보내기')
  })

  it('AC36 Markdown을 받지 못하면 서버 문구를 보이고 클립보드에 넣지 않는다', async () => {
    const load = vi
      .fn()
      .mockRejectedValue(apiError(409, { code: 'ANALYSIS_031', message: '분석이 끝나지 않았어요' }))
    const w = mountButton({ load })
    await open(w)

    await w.get('[data-action="copy-markdown-confirm"]').trigger('click')
    await flushPromises()

    expect(writeText).not.toHaveBeenCalled()
    expect(w.get('[role="alert"]').text()).toContain('분석이 끝나지 않았어요')
  })

  it('AC36 disabled면 누를 수 없다', async () => {
    const w = mountButton({ disabled: true })

    expect(w.get('[data-action="copy-markdown"]').attributes('disabled')).toBeDefined()
  })

  it('AC36 Esc나 "닫기"로 확인 칸을 닫고 버튼으로 포커스를 돌린다', async () => {
    const w = mountButton()
    await open(w)

    await w.get('[data-role="copy-markdown-panel"]').trigger('keydown', { key: 'Escape' })

    expect(w.find('[data-role="copy-markdown-panel"]').exists()).toBe(false)
    expect(document.activeElement).toBe(w.get('[data-action="copy-markdown"]').element)
    w.unmount()
  })
})
