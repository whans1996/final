import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import PracticeTasks from '@/components/analysis/PracticeTasks.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

const TASKS = [
  {
    rule: 'HARDCODED_SECRET',
    title: '비밀값을 코드에 적음: 환경 변수로 옮겨 보기',
    why: '비밀번호나 키를 코드에 적어 두면 저장소를 본 누구나 그 값을 쓸 수 있어요.',
    fixHint: '값을 환경 변수로 옮기세요.',
    fileId: 7,
    path: 'src/main/java/Keys.java',
    startLine: 2,
    endLine: 2,
  },
  {
    rule: 'FIELD_INJECTION',
    title: '필드 주입을 생성자 주입으로 바꿔 보기',
    why: '필드에 @Autowired를 붙이면 테스트가 어려워요.',
    fixHint: '생성자로 받아 보세요.',
    fileId: 8,
    path: 'src/main/java/TodoService.java',
    startLine: 3,
    endLine: 4,
  },
]

describe('PracticeTasks (UX-7 AC89)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC89 규칙으로 찾은 과제의 제목·이유·고치는 법·근거 위치를 순서대로 보인다', async () => {
    analysesApi.fetchPracticeTasks.mockResolvedValue({ tasks: TASKS })
    const wrapper = mount(PracticeTasks, { props: { analysisId: 42 } })
    await flushPromises()

    expect(analysesApi.fetchPracticeTasks).toHaveBeenCalledWith(42, expect.any(Object))
    const items = wrapper.findAll('[data-practice-task]')
    expect(items).toHaveLength(2)
    expect(items[0].attributes('data-rule')).toBe('HARDCODED_SECRET')
    expect(items[0].text()).toContain('비밀값을 코드에 적음')
    expect(items[0].find('[data-field="location"]').text()).toBe('src/main/java/Keys.java:2')
    expect(items[1].find('[data-field="why"]').text()).toBe(TASKS[1].why)
    expect(items[1].find('[data-field="fix-hint"]').text()).toContain('생성자로 받아 보세요.')
    expect(items[1].find('[data-field="location"]').text()).toBe(
      'src/main/java/TodoService.java:3-4',
    )
  })

  it('AC89 "근거 보기"를 누르면 select-file(fileId, 줄 범위)을 올린다', async () => {
    analysesApi.fetchPracticeTasks.mockResolvedValue({ tasks: TASKS })
    const wrapper = mount(PracticeTasks, { props: { analysisId: 42 } })
    await flushPromises()

    const buttons = wrapper.findAll('[data-action="show-evidence"]')
    await buttons[1].trigger('click')
    await buttons[0].trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([
      [8, '3-4'],
      [7, '2'],
    ])
  })

  it('AC89 찾은 곳이 없으면 빈 안내를 보인다', async () => {
    analysesApi.fetchPracticeTasks.mockResolvedValue({ tasks: [] })
    const wrapper = mount(PracticeTasks, { props: { analysisId: 42 } })
    await flushPromises()

    expect(wrapper.findAll('[data-practice-task]')).toHaveLength(0)
    expect(wrapper.text()).toContain('고칠 만한 곳을 찾지 못했어요.')
  })

  it('AC89 불러오는 중에는 한 줄 안내를, 실패하면 문구와 다시 시도를 보인다', async () => {
    let resolve
    analysesApi.fetchPracticeTasks.mockReturnValueOnce(new Promise((r) => (resolve = r)))
    const wrapper = mount(PracticeTasks, { props: { analysisId: 42 } })
    expect(wrapper.text()).toContain('불러오는 중')
    resolve({ tasks: [] })
    await flushPromises()

    analysesApi.fetchPracticeTasks.mockRejectedValueOnce(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없습니다.' }),
    )
    await wrapper.setProps({ analysisId: 43 })
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('분석을 찾을 수 없습니다.')

    analysesApi.fetchPracticeTasks.mockResolvedValueOnce({ tasks: TASKS })
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(analysesApi.fetchPracticeTasks).toHaveBeenLastCalledWith(43, expect.any(Object))
    expect(wrapper.findAll('[data-practice-task]')).toHaveLength(2)
  })
})
