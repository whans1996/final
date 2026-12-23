import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ExcludedFilesNote from '@/components/analysis/ExcludedFilesNote.vue'
import { fetchExcludedFiles } from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses', () => ({ fetchExcludedFiles: vi.fn() }))

const DATA = {
  total: 487,
  shown: 3,
  groups: [
    {
      folder: 'backend/src/test',
      count: 2,
      paths: ['backend/src/test/java/A.java', 'backend/src/test/java/B.java'],
    },
    { folder: '', count: 1, paths: ['README.md'] },
  ],
}

function mountNote(props = {}) {
  return mount(ExcludedFilesNote, {
    props: { analysisId: 7, dropped: 487, mine: true, ...props },
    attachTo: document.body,
  })
}

describe('ExcludedFilesNote (AU-1 AC16)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('AC16 "목록 보기"를 펼치면 한 번만 불러 폴더별 경로를 보인다', async () => {
    fetchExcludedFiles.mockResolvedValue(DATA)
    const wrapper = mountNote()
    expect(wrapper.find('[data-message="dropped"]').text()).toBe(
      '상한을 넘거나 예제·시연 폴더라서 487개 파일은 제외했어요',
    )
    expect(fetchExcludedFiles).not.toHaveBeenCalled()

    await wrapper.find('button').trigger('click')
    await flushPromises()

    expect(fetchExcludedFiles).toHaveBeenCalledWith(7)
    expect(wrapper.text()).toContain('487개 중 앞 3개만 보여요')
    const groups = wrapper.findAll('[data-group]')
    expect(groups).toHaveLength(2)
    expect(groups[0].text()).toContain('backend/src/test')
    expect(groups[0].text()).toContain('backend/src/test/java/B.java')
    expect(groups[1].text()).toContain('(최상위)')

    await wrapper.find('button').trigger('click')
    await wrapper.find('button').trigger('click')
    await flushPromises()
    expect(fetchExcludedFiles).toHaveBeenCalledTimes(1)
    wrapper.unmount()
  })

  it('AC16 남의 분석은 목록 보기가 없고, 경로를 저장하지 않은 옛 분석은 안내를 보인다', async () => {
    const other = mountNote({ mine: false })
    expect(other.find('button').exists()).toBe(false)
    other.unmount()

    fetchExcludedFiles.mockResolvedValue({ total: 5, shown: 0, groups: [] })
    const wrapper = mountNote({ dropped: 5 })
    await wrapper.find('button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-message="no-paths"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC16 불러오기에 실패하면 서버 메시지를 알린다', async () => {
    fetchExcludedFiles.mockRejectedValue(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없습니다.' }),
    )
    const wrapper = mountNote()
    await wrapper.find('button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toBe('분석을 찾을 수 없습니다.')
    wrapper.unmount()
  })
})
