import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import CodeQaThreadList from '@/components/analysis/CodeQaThreadList.vue'
import panelSource from '@/components/analysis/CodeQaPanel.vue?raw'
import listSource from '@/components/analysis/CodeQaThreadList.vue?raw'

const items = [
  {
    conversationId: 81,
    title: '롤백은 언제 되나요?',
    turns: 3,
    lastAskedAt: '2026-12-11T14:05:40',
  },
  {
    conversationId: 77,
    title: '주문 저장은 어디서?',
    turns: 1,
    lastAskedAt: '2026-12-11T09:00:00',
  },
]

function mountList(props = {}) {
  return mount(CodeQaThreadList, { props: { items, selectedId: null, ...props } })
}

describe('CodeQaThreadList (WP-15 AC15·AC16)', () => {
  it('AC15 대화를 최신순 행으로 보이고 고른 대화에 aria-current를 단다', () => {
    const wrapper = mountList({ selectedId: 77 })

    const rows = wrapper.findAll('[data-conversation]')
    expect(rows.map((r) => r.attributes('data-conversation'))).toEqual(['81', '77'])
    expect(rows[0].text()).toContain('롤백은 언제 되나요?')
    expect(rows[0].text()).toContain('3턴 · 12월 11일 14:05')
    expect(rows[1].find('[aria-current="true"]').exists()).toBe(true)
    expect(rows[0].find('[aria-current]').exists()).toBe(false)
  })

  it('AC15 행·선택 상자로 고르고, 새 대화·지우기를 알린다', async () => {
    const wrapper = mountList({ selectedId: 81 })

    await wrapper.findAll('[data-action="select-conversation"]')[1].trigger('click')
    await wrapper.find('[data-control="thread-select"]').setValue('')
    await wrapper.find('[data-action="new-conversation"]').trigger('click')
    await wrapper.findAll('[data-action="delete-conversation"]')[0].trigger('click')
    await wrapper.find('[data-action="delete-selected"]').trigger('click')

    expect(wrapper.emitted('select')).toEqual([[77]])
    expect(wrapper.emitted('new')).toHaveLength(2)
    expect(wrapper.emitted('delete')).toEqual([[81], [81]])
  })

  it('AC15 좁은 화면 선택 상자는 새 대화 + 대화들이고 새 대화면 지우기 버튼이 없다', () => {
    const wrapper = mountList()

    const options = wrapper.findAll('[data-control="thread-select"] option')
    expect(options.map((o) => o.text())).toEqual([
      '새로 묻기', // UX-7 AC27
      '롤백은 언제 되나요? (3)',
      '주문 저장은 어디서? (1)',
    ])
    expect(wrapper.find('[data-control="thread-select"]').element.value).toBe('')
    expect(wrapper.find('[data-action="delete-selected"]').exists()).toBe(false)
  })

  it('AC16 대화가 길면 새 대화 버튼을 강조한다', () => {
    expect(
      mountList().find('[data-action="new-conversation"]').attributes('data-emphasis'),
    ).toBeUndefined()
    expect(
      mountList({ emphasizeNew: true })
        .find('[data-action="new-conversation"]')
        .attributes('data-emphasis'),
    ).toBe('true')
  })

  it('AC15 빈 목록·로딩·에러', async () => {
    expect(mountList({ items: [] }).find('[data-empty]').text()).toBe(
      '아직 대화가 없어요. 아래에서 첫 질문을 해 보세요',
    )
    expect(mountList({ items: [], loading: true }).text()).toContain('불러오는 중')
    const failed = mountList({ items: [], error: '서버 오류' })
    expect(failed.text()).toContain('서버 오류')
    await failed.find('[role="alert"] button').trigger('click')
    expect(failed.emitted('retry')).toHaveLength(1)
    // 좁은 화면(행 목록이 숨음)에도 다시 시도가 있다 (Codex 리뷰)
    await failed.find('[data-error="threads"] [data-action="retry-threads"]').trigger('click')
    expect(failed.emitted('retry')).toHaveLength(2)
  })

  it('AC15 다음 쪽이 있으면 "대화 더 보기", 주소의 대화가 아직 안 받은 쪽이면 선택 상자에 "고른 대화"', async () => {
    const wrapper = mountList({ selectedId: 5, hasMore: true })

    expect(wrapper.find('[data-control="thread-select"]').element.value).toBe('5')
    expect(wrapper.findAll('[data-control="thread-select"] option').at(-1).text()).toBe('고른 대화')
    await wrapper.find('[data-action="more-conversations"]').trigger('click')
    expect(wrapper.emitted('more')).toHaveLength(1)
    expect(mountList().find('[data-action="more-conversations"]').exists()).toBe(false)
  })

  it('UX-7 목록을 못 불러오면 좁은 칸용 오류·다시 시도도 담는 칸 폭(@3xl)으로 보인다 (PR #564 Codex)', async () => {
    const wrapper = mountList({ error: '대화 목록을 불러오지 못했어요.' })
    const alert = wrapper.get('[data-error="threads"]')
    expect(alert.classes()).toContain('@3xl:hidden')
    await alert.get('[data-action="retry-threads"]').trigger('click')
    expect(wrapper.emitted('retry')).toHaveLength(1)
  })

  it('UX-7 선택 상자·행 목록 전환은 화면 폭이 아니라 CodeQaPanel 2단과 같은 담는 칸 폭(@3xl)이다 (PR #564 Codex)', () => {
    const wrapper = mountList()
    const select = wrapper.get('[data-control="thread-select"]').element.parentElement
    const list = wrapper.get('[data-conversation]').element.closest('div.hidden')
    expect(select.className).toContain('@3xl:hidden')
    expect(list.className).toContain('@3xl:block')
    expect(`${select.className} ${list.className}`).not.toMatch(/\blg:/)
    // 패널의 2단 기준과 같아야 좁은 오른쪽 패널(28rem)에서 선택 상자 + 한 칸이 된다
    expect(panelSource).toContain('@3xl:grid-cols-')
    // 좁은 칸용 오류·다시 시도도 같은 기준이고, 보이기·숨기기를 화면 폭(lg:)으로 정하는 곳이 남지 않는다 (PR #564 Codex 2차)
    expect(listSource).not.toMatch(/\blg:/)
    expect(panelSource).not.toMatch(/\blg:/)
  })
})
