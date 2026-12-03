import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import PitchTab from '@/components/interview/PitchTab.vue'
import * as pitchesApi from '@/api/pitches'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { donePitch, pitch } from './pitchFixtures'

vi.mock('@/api/pitches')

async function mountTab() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
    ],
  })
  await router.push('/')
  await router.isReady()
  const wrapper = mount(PitchTab, { props: { analysisId: 42 }, global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

describe('PitchTab (I-2 AC14·AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC14 NONE이면 안내와 만들기 버튼을 보이고, 누르면 PENDING을 보이며 3초마다 조회해 DONE이면 멈춘다', async () => {
    pitchesApi.fetchPitch
      .mockResolvedValueOnce(pitch())
      .mockResolvedValueOnce(pitch({ status: 'PENDING' }))
      .mockResolvedValueOnce(donePitch())
    pitchesApi.requestPitch.mockResolvedValue(pitch({ status: 'PENDING' }))
    const wrapper = await mountTab()

    expect(pitchesApi.fetchPitch).toHaveBeenCalledWith(42, { signal: expect.any(AbortSignal) })
    expect(wrapper.find('[data-state="none"]').text()).toContain(
      '이 프로젝트 코드로 30초·2분 소개와 기술 선택 이유를 만들어요.',
    )
    await wrapper.find('[data-action="create"]').trigger('click')
    await flushPromises()
    expect(pitchesApi.requestPitch).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-state="pending"]').text()).toContain('소개 자료를 만드는 중입니다…')

    await advance(3000)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    await advance(3000)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    await advance(9000)
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(3)
    expect(wrapper.emitted('status').map((e) => e[0])).toEqual([
      'NONE',
      'PENDING',
      'PENDING',
      'DONE',
    ])
  })

  it('AC14 탭을 떠나면(unmount) 조회를 멈춘다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(pitch({ status: 'PENDING' }))

    const wrapper = await mountTab()
    wrapper.unmount()
    await advance(9000)

    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(1)
  })

  it('AC14 PENDING이 120회를 넘으면 멈추고 상태 다시 확인을 보인다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(pitch({ status: 'PENDING' }))
    const wrapper = await mountTab()

    for (let i = 0; i < 120; i++) await advance(3000)

    expect(wrapper.find('[data-message="timeout"]').text()).toBe('예상보다 오래 걸리고 있습니다.')
    const calls = pitchesApi.fetchPitch.mock.calls.length
    await advance(9000)
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(calls)
    await wrapper.find('[data-action="recheck"]').trigger('click')
    await flushPromises()
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(calls + 1)
  })

  it('AC14 FAILED면 서버 문구와 다시 만들기를, 409·429면 서버 문구와 다시 시도를 보인다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(
      pitch({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: 'AI 응답을 받지 못했습니다.' }),
    )
    pitchesApi.requestPitch.mockRejectedValue(
      apiError(409, { code: 'PITCH_409', message: '지금은 소개 자료를 만들 수 없습니다.' }),
    )
    const wrapper = await mountTab()

    expect(wrapper.find('[data-state="failed"]').text()).toContain('AI 응답을 받지 못했습니다.')
    await wrapper.find('[data-action="retry-failed"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="request"]').text()).toContain(
      '지금은 소개 자료를 만들 수 없습니다.',
    )
    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(2)
  })

  it('AC14 처음 조회가 실패하면 에러와 다시 시도를 보인다', async () => {
    pitchesApi.fetchPitch
      .mockRejectedValueOnce(apiError(500, { message: '서버 오류' }))
      .mockResolvedValueOnce(pitch())
    const wrapper = await mountTab()

    expect(wrapper.text()).toContain('서버 오류')
    await wrapper.find('button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-state="none"]').exists()).toBe(true)
  })

  it('AC15 DONE이면 두 스크립트·기술 선택을 보이고 다시 만들기 횟수가 0이면 비활성이다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(donePitch({ regenerationsLeft: 0 }))
    const wrapper = await mountTab()

    expect(wrapper.find('[data-script-card="short"] [data-script]').text()).toBe(
      '할 일 앱의 백엔드를 만들었습니다.',
    )
    expect(wrapper.find('[data-script-card="long"] h3').text()).toBe('2분 소개')
    expect(wrapper.findAll('[data-choice]')).toHaveLength(2)
    const regenerate = wrapper.find('[data-action="regenerate"]')
    expect(regenerate.text()).toContain('다시 만들기 (남은 0회)')
    expect(regenerate.attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="no-regenerations"]').text()).toBe(
      '다시 만들기 횟수를 모두 썼습니다.',
    )
  })

  it('AC15 본문은 텍스트로만 넣는다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(
      donePitch({
        content: { shortScript: '<b>굵게</b>', longScript: '긴 소개', techChoices: [] },
      }),
    )
    const wrapper = await mountTab()

    expect(wrapper.find('[data-script-card="short"] b').exists()).toBe(false)
    expect(wrapper.find('[data-script-card="short"] [data-script]').text()).toBe('<b>굵게</b>')
  })
})
