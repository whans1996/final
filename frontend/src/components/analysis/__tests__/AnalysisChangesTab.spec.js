import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import AnalysisChangesTab from '@/components/analysis/AnalysisChangesTab.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')

function changes(partial) {
  return {
    base: {
      analysisId: 120,
      versionId: 30,
      versionNumber: 1,
      commitSha: '9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182',
      commitMessage: 'feat: 할 일 목록',
      committedAt: '2026-11-27T09:40:00+09:00',
    },
    summary: {
      added: 2,
      modified: 1,
      removed: 1,
      unchanged: 40,
      reusedExplanations: 25,
      newExplanations: 3,
    },
    files: [
      {
        fileId: 9007,
        path: 'src/config/SecurityConfig.java',
        change: 'MODIFIED',
        selected: true,
        explanationReused: false,
        role: '보안 필터 체인 설정',
      },
      {
        fileId: 9012,
        path: 'src/auth/JwtProvider.java',
        change: 'ADDED',
        selected: true,
        explanationReused: false,
        role: 'JWT 발급·검증',
      },
      {
        fileId: 9040,
        path: 'src/test/JwtProviderTest.java',
        change: 'ADDED',
        selected: false,
        explanationReused: false,
        role: null,
      },
    ],
    removedPaths: ['src/auth/SessionLoginFilter.java'],
    removedPathsTruncated: false,
    newConcepts: [
      {
        conceptId: 41,
        name: 'JWT',
        category: 'security',
        fileId: 9012,
        lineHint: 'L12-L40',
        contextNote: '로그인 성공 시 토큰을 발급한다',
      },
    ],
    ...partial,
  }
}

async function mountTab() {
  const wrapper = mount(AnalysisChangesTab, {
    props: { analysisId: 42 },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return wrapper
}

describe('AnalysisChangesTab (P-1b)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC12 기준 버전과 개수 요약을 보이고 새·바뀐 파일을 배지와 역할로 보인다', async () => {
    analysesApi.fetchAnalysisChanges.mockResolvedValue(changes())

    const wrapper = await mountTab()

    expect(analysesApi.fetchAnalysisChanges).toHaveBeenCalledWith(42, expect.any(Object))
    const summary = wrapper.find('[data-summary]').text()
    expect(summary).toContain('v1과 비교')
    expect(summary).toContain('새 파일 2')
    expect(summary).toContain('바뀐 파일 1')
    expect(summary).toContain('지워진 파일 1')
    expect(summary).toContain('설명 25개 이어받음')
    const base = wrapper
      .findAllComponents(RouterLinkStub)
      .find((l) => l.props('to') === '/analyses/120')
    expect(base).toBeTruthy()
    const items = wrapper.findAll('[data-changed-file]')
    expect(items).toHaveLength(3)
    expect(items[0].text()).toContain('바뀜')
    expect(items[0].text()).toContain('보안 필터 체인 설정')
    expect(items[1].text()).toContain('새 파일')
    expect(items[2].find('[data-badge="unselected"]').text()).toBe('설명 대상 아님')
    expect(items[2].find('[data-action="open-file"]').exists()).toBe(false)
  })

  it.each([
    [2, 'v2와'],
    [5, 'v5와'],
    [9, 'v9와'],
    [3, 'v3과'],
    [10, 'v10과'],
  ])('AC12 기준 버전 %i 뒤 조사를 받침에 맞춘다 (%s)', async (versionNumber, expected) => {
    const result = changes({ files: [], summary: { ...changes().summary, removed: 0 } })
    result.base = { ...result.base, versionNumber }
    analysesApi.fetchAnalysisChanges.mockResolvedValue(result)

    const wrapper = await mountTab()

    expect(wrapper.find('[data-summary]').text()).toContain(`${expected} 비교`)
    expect(wrapper.find('[data-message="unchanged"]').text()).toContain(`${expected} 내용이 같아요`)
  })

  it('AC12 선별 파일을 누르면 파일 탭으로 가도록 그 파일 id를 알린다', async () => {
    analysesApi.fetchAnalysisChanges.mockResolvedValue(changes())

    const wrapper = await mountTab()
    await wrapper.findAll('[data-action="open-file"]')[1].trigger('click')
    await wrapper.find('[data-action="open-concept-file"]').trigger('click')

    expect(wrapper.emitted('select-file')).toEqual([[9012], [9012]])
  })

  it('AC12 새 개념 카드는 카드 상세로 링크하고 맥락과 줄 범위를 보인다', async () => {
    analysesApi.fetchAnalysisChanges.mockResolvedValue(changes())

    const wrapper = await mountTab()

    const concept = wrapper.find('[data-new-concept]')
    expect(concept.text()).toContain('JWT')
    expect(concept.text()).toContain('security')
    expect(concept.text()).toContain('로그인 성공 시 토큰을 발급한다')
    expect(concept.text()).toContain('L12-L40')
    expect(concept.findComponent(RouterLinkStub).props('to')).toBe('/concepts/41')
  })

  it('AC12 지워진 파일은 접힌 목록이고 200개를 넘어 잘렸으면 나머지 수를 보인다', async () => {
    analysesApi.fetchAnalysisChanges.mockResolvedValue(
      changes({
        summary: { ...changes().summary, removed: 205 },
        removedPaths: Array.from({ length: 200 }, (_, i) => `gone/F${i}.java`),
        removedPathsTruncated: true,
      }),
    )

    const wrapper = await mountTab()

    const removed = wrapper.find('details[data-removed]')
    expect(removed.attributes('open')).toBeUndefined()
    expect(removed.find('summary').text()).toBe('지워진 파일 205개')
    expect(removed.find('[data-removed-more]').text()).toBe('외 5개')
  })

  it('AC12 바뀐 파일이 없으면 내용이 같다고 안내하고 새 개념이 없으면 그렇게 알린다', async () => {
    analysesApi.fetchAnalysisChanges.mockResolvedValue(
      changes({
        summary: { ...changes().summary, added: 0, modified: 0, removed: 0 },
        files: [],
        removedPaths: [],
        newConcepts: [],
      }),
    )

    const wrapper = await mountTab()

    expect(wrapper.find('[data-message="unchanged"]').text()).toContain(
      'v1과 내용이 같아요. 설명 25개를 모두 이어받았어요.',
    )
    expect(wrapper.find('[data-message="no-new-concepts"]').exists()).toBe(true)
    expect(wrapper.find('[data-removed]').exists()).toBe(false)
  })

  it('AC12 기준 분석을 지웠으면 기준 분석 링크를 보이지 않는다', async () => {
    analysesApi.fetchAnalysisChanges.mockResolvedValue(
      changes({ base: { ...changes().base, analysisId: null } }),
    )

    const wrapper = await mountTab()

    expect(wrapper.find('[data-link="base"]').exists()).toBe(false)
    expect(wrapper.find('[data-summary]').text()).toContain('v1과 비교')
  })

  it('AC12 조회에 실패하면 서버 메시지와 다시 시도를 보이고 누르면 다시 부른다', async () => {
    analysesApi.fetchAnalysisChanges
      .mockRejectedValueOnce(
        apiError(409, {
          code: 'CHANGES_409',
          message: '분석이 끝난 뒤에 바뀐 부분을 볼 수 있습니다.',
        }),
      )
      .mockResolvedValueOnce(changes())

    const wrapper = await mountTab()
    expect(wrapper.find('[role="alert"]').text()).toContain(
      '분석이 끝난 뒤에 바뀐 부분을 볼 수 있습니다.',
    )

    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisChanges).toHaveBeenCalledTimes(2)
    expect(wrapper.findAll('[data-changed-file]')).toHaveLength(3)
  })
})
