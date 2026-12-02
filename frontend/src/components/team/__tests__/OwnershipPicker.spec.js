import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import OwnershipPicker from '@/components/team/OwnershipPicker.vue'
import * as teamsApi from '@/api/teams'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/teams', async (importOriginal) => ({
  ...(await importOriginal()),
  updateMyOwnership: vi.fn(),
}))
vi.mock('@/api/analyses', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchAnalysisFiles: vi.fn(),
}))

async function mountPicker(paths = []) {
  const wrapper = mount(OwnershipPicker, {
    props: { teamId: 12, projectId: 7, analysisId: 42, paths },
  })
  await flushPromises()
  return wrapper
}

describe('OwnershipPicker (T-1a AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC14 지금 담당 폴더가 체크된 채로 열리고 폴더마다 파일 수를 보여 준다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue([
      { id: 1, path: 'be/a/A.java' },
      { id: 2, path: 'be/a/B.java' },
      { id: 3, path: 'fe/C.vue' },
    ])
    const wrapper = await mountPicker(['fe'])

    expect(wrapper.find('[data-folder="fe"] input').element.checked).toBe(true)
    expect(wrapper.find('[data-folder="be"] input').element.checked).toBe(false)
    expect(wrapper.find('[data-folder="be/a"]').text()).toContain('파일 2개')
  })

  it('AC14 10개를 넘게 고르면 저장이 비활성이고 안내가 보인다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue(
      Array.from({ length: 11 }, (_, i) => ({ id: i, path: `d${i}/F.java` })),
    )
    const wrapper = await mountPicker()

    for (let i = 0; i < 11; i++) {
      await wrapper.find(`[data-folder="d${i}"] input`).setValue(true)
    }

    expect(wrapper.find('[data-error="too-many"]').text()).toBe('최대 10개까지 고를 수 있어요.')
    expect(wrapper.find('[data-action="save-ownership"]').attributes('disabled')).toBeDefined()
  })

  it('AC14 서버 400이면 details.paths를 보여 주고 선택을 유지한다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue([{ id: 1, path: 'be/A.java' }])
    teamsApi.updateMyOwnership.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않습니다.',
        details: { paths: '폴더 경로 형식이 올바르지 않습니다.' },
      }),
    )
    const wrapper = await mountPicker()

    await wrapper.find('[data-folder="be"] input').setValue(true)
    await wrapper.find('[data-action="save-ownership"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="save-ownership"]').text()).toBe(
      '폴더 경로 형식이 올바르지 않습니다.',
    )
    expect(wrapper.find('[data-folder="be"] input').element.checked).toBe(true)
    expect(wrapper.emitted('saved')).toBeUndefined()
  })

  it('AC14 지금 담당 폴더가 이 분석의 트리에 없으면 따로 보여 체크를 풀 수 있다', async () => {
    analysesApi.fetchAnalysisFiles.mockResolvedValue([{ id: 1, path: 'be/A.java' }])
    teamsApi.updateMyOwnership.mockResolvedValue({ paths: [] })
    const wrapper = await mountPicker(['old/dir'])

    const row = wrapper.find('[data-role="missing-folders"] [data-folder="old/dir"]')
    expect(row.text()).toContain('이 분석에 없는 폴더')
    await row.find('input').setValue(false)
    await wrapper.find('[data-action="save-ownership"]').trigger('click')
    await flushPromises()

    expect(teamsApi.updateMyOwnership).toHaveBeenCalledWith(12, 7, [])
  })
})
