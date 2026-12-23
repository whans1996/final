import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import PitchTab from '@/components/interview/PitchTab.vue'
import * as pitchesApi from '@/api/pitches'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { donePitch, pitch } from './pitchFixtures'
import { createPinia, setActivePinia } from 'pinia'
import * as aiUsageApi from '@/api/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'

vi.mock('@/api/pitches')
// WP-2b: 탭이 AI 사용량(잠시 멈춤)을 불러온다. resetAllMocks 뒤에도 기본값을 주게 구현을 vi.fn에 둔다
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

beforeEach(() => {
  setActivePinia(createPinia())
})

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
    expect(wrapper.find('[data-state="pending"]').text()).toContain('소개 자료를 만드는 중이에요…')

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

    expect(wrapper.find('[data-message="timeout"]').text()).toBe('예상보다 오래 걸리고 있어요.')
    const calls = pitchesApi.fetchPitch.mock.calls.length
    await advance(9000)
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(calls)
    await wrapper.find('[data-action="recheck"]').trigger('click')
    await flushPromises()
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(calls + 1)
  })

  it('AC14 FAILED면 서버 문구와 다시 만들기를, 409·429면 서버 문구와 다시 시도를 보인다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(
      pitch({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: 'AI 응답을 받지 못했어요.' }),
    )
    pitchesApi.requestPitch.mockRejectedValue(
      apiError(409, { code: 'PITCH_409', message: '지금은 소개 자료를 만들 수 없어요.' }),
    )
    const wrapper = await mountTab()

    expect(wrapper.find('[data-state="failed"]').text()).toContain('AI 응답을 받지 못했어요.')
    await wrapper.find('[data-action="retry-failed"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="request"]').text()).toContain(
      '지금은 소개 자료를 만들 수 없어요.',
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

  it('리뷰14 만드는 중 조회가 한 번 실패해도 이어서 조회하고, 5번 이어서 실패하면 다시 시도를 보인다', async () => {
    pitchesApi.fetchPitch
      .mockResolvedValueOnce(pitch({ status: 'PENDING' }))
      .mockRejectedValueOnce(apiError(500, { message: '서버 오류' }))
      .mockResolvedValueOnce(pitch({ status: 'PENDING' }))
      .mockRejectedValue(apiError(500, { message: '서버 오류' }))
    const wrapper = await mountTab()
    await advance(6000)
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(3)
    expect(wrapper.find('[data-error="load"]').exists()).toBe(false)

    await advance(30_000)
    expect(pitchesApi.fetchPitch).toHaveBeenCalledTimes(8)
    expect(wrapper.get('[data-error="load"]').text()).toContain('서버 오류')
    pitchesApi.fetchPitch.mockResolvedValue(donePitch())
    await wrapper.get('[data-action="retry-poll"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
  })

  it('리뷰14 처음 조회가 실패하면 에러를 보인 채 뒤에서 다시 조회해 스스로 회복한다', async () => {
    pitchesApi.fetchPitch
      .mockRejectedValueOnce(apiError(500, { message: '서버 오류' }))
      .mockResolvedValueOnce(donePitch())
    const wrapper = await mountTab()
    expect(wrapper.text()).toContain('서버 오류')
    await advance(3000)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    expect(wrapper.text()).not.toContain('서버 오류')
  })

  it('리뷰2 다시 만들기가 실패해 DONE으로 돌아오면 이전 소개 자료와 함께 실패를 알리고, 다시 연 화면에서는 알리지 않는다', async () => {
    const reverted = donePitch({ errorCode: 'LLM_503', errorMessage: 'AI가 답하지 못했어요.' })
    pitchesApi.fetchPitch.mockResolvedValueOnce(donePitch()).mockResolvedValue(reverted)
    pitchesApi.requestPitch.mockResolvedValue(donePitch({ status: 'PENDING' }))
    const wrapper = await mountTab()
    await wrapper.get('[data-action="regenerate"]').trigger('click')
    await advance(3000)

    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    expect(wrapper.get('[data-script-card="short"] [data-script]').text()).toBe(
      '할 일 앱의 백엔드를 만들었습니다.',
    )
    expect(wrapper.get('[data-message="regenerate-failed"]').text()).toBe(
      'AI가 답하지 못했어요. 이전 소개 자료를 그대로 두었어요.',
    )
    wrapper.unmount()

    const reopened = await mountTab()
    expect(reopened.find('[data-state="done"]').exists()).toBe(true)
    expect(reopened.find('[data-message="regenerate-failed"]').exists()).toBe(false)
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
      '다시 만들기 횟수를 모두 썼어요.',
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

describe('PitchTab AI 잠시 멈춤 (WP-2b #383)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('WP-2b aiAvailable=false면 FAILED의 다시 만들기를 끄고 안내를 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    pitchesApi.fetchPitch.mockResolvedValue(
      pitch({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: '실패' }),
    )

    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="retry-failed"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="paused"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
  })

  it('WP-2b 다시 만들기가 503 LLM_001이면 사용량을 다시 불러온다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(
      pitch({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: '실패' }),
    )
    pitchesApi.requestPitch.mockRejectedValueOnce(
      apiError(503, {
        code: 'LLM_001',
        message: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
      }),
    )
    const wrapper = await mountTab()
    const before = aiUsageApi.fetchAiUsage.mock.calls.length

    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    await wrapper.find('[data-action="retry-failed"]').trigger('click')
    await flushPromises()

    expect(aiUsageApi.fetchAiUsage.mock.calls.length).toBe(before + 1)
    expect(wrapper.find('[data-action="retry-failed"]').attributes('disabled')).toBeDefined()
    // 같은 안내를 두 번 보이지 않는다 (리뷰 권장 1)
    expect(wrapper.find('[data-error="request"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-message="paused"]')).toHaveLength(1)
  })
})

describe('PitchTab 소개 글 고치기 (WP-9 AC40)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear() // 고치던 글 초안이 다음 테스트로 넘어가지 않게 (화면 점검 7)
  })

  const card = (wrapper, kind) => wrapper.find(`[data-script-card="${kind}"]`)

  it('AC40 고치기 → 글자 수·읽는 시간을 보이고, 저장하면 30초·2분 소개를 함께 보낸 뒤 "내가 고친 글"을 보인다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(donePitch())
    const edited = {
      shortScript: '내가 고친 30초',
      longScript: donePitch().content.longScript,
      editedAt: '2026-12-08T10:00:00+09:00',
    }
    pitchesApi.saveScript.mockResolvedValue(donePitch({ editedScript: edited }))
    const wrapper = await mountTab()

    await card(wrapper, 'short').find('[data-action="edit"]').trigger('click')
    const input = card(wrapper, 'short').find('textarea[data-input="script"]')
    await input.setValue('내가 고친 30초')
    expect(card(wrapper, 'short').find('[data-meta="draft"]').text()).toBe('9 / 600자 · 약 2초')
    await card(wrapper, 'short').find('[data-action="save"]').trigger('click')
    await flushPromises()

    expect(pitchesApi.saveScript).toHaveBeenCalledWith(42, {
      shortScript: '내가 고친 30초',
      longScript: donePitch().content.longScript,
    })
    expect(card(wrapper, 'short').find('[data-script]').text()).toBe('내가 고친 30초')
    expect(card(wrapper, 'short').find('[data-badge="edited"]').text()).toBe('내가 고친 글')
    expect(card(wrapper, 'short').find('textarea').exists()).toBe(false)
    // 2분 소개는 AI 원본 그대로라 배지가 없다
    expect(card(wrapper, 'long').find('[data-badge="edited"]').exists()).toBe(false)
  })

  it('AC40 한 카드를 저장하는 동안 다른 카드 저장을 막고, 다음 저장은 앞 저장 결과를 함께 보낸다 (Codex 리뷰)', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(donePitch())
    let resolveFirst
    const shortSaved = donePitch({
      editedScript: {
        shortScript: '고친 30초',
        longScript: donePitch().content.longScript,
        editedAt: '2026-12-08T10:00:00+09:00',
      },
    })
    pitchesApi.saveScript
      .mockImplementationOnce(() => new Promise((resolve) => (resolveFirst = resolve)))
      .mockResolvedValueOnce(
        donePitch({
          editedScript: {
            shortScript: '고친 30초',
            longScript: '고친 2분',
            editedAt: '2026-12-08T10:01:00+09:00',
          },
        }),
      )
    const wrapper = await mountTab()

    await card(wrapper, 'short').find('[data-action="edit"]').trigger('click')
    await card(wrapper, 'long').find('[data-action="edit"]').trigger('click')
    await card(wrapper, 'short').find('textarea').setValue('고친 30초')
    await card(wrapper, 'long').find('textarea').setValue('고친 2분')
    await card(wrapper, 'short').find('[data-action="save"]').trigger('click')

    expect(card(wrapper, 'long').find('[data-action="save"]').attributes('disabled')).toBeDefined()
    await card(wrapper, 'long').find('[data-action="save"]').trigger('click')
    expect(pitchesApi.saveScript).toHaveBeenCalledTimes(1)

    resolveFirst(shortSaved)
    await flushPromises()
    expect(card(wrapper, 'long').find('textarea').element.value).toBe('고친 2분')
    await card(wrapper, 'long').find('[data-action="save"]').trigger('click')
    await flushPromises()

    expect(pitchesApi.saveScript).toHaveBeenLastCalledWith(42, {
      shortScript: '고친 30초',
      longScript: '고친 2분',
    })
  })

  it('AC40 저장을 기다리는 동안 더 고친 초안은 저장 뒤에도 편집 칸에 남긴다 (Codex 리뷰)', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(donePitch())
    let resolveSave
    pitchesApi.saveScript.mockImplementation(
      () => new Promise((resolve) => (resolveSave = resolve)),
    )
    const wrapper = await mountTab()

    await card(wrapper, 'short').find('[data-action="edit"]').trigger('click')
    await card(wrapper, 'short').find('textarea').setValue('고친 30초')
    await card(wrapper, 'short').find('[data-action="save"]').trigger('click')
    await card(wrapper, 'short').find('textarea').setValue('고친 30초에 더 덧붙임')
    resolveSave(
      donePitch({
        editedScript: {
          shortScript: '고친 30초',
          longScript: donePitch().content.longScript,
          editedAt: '2026-12-08T10:00:00+09:00',
        },
      }),
    )
    await flushPromises()

    expect(card(wrapper, 'short').find('textarea').element.value).toBe('고친 30초에 더 덧붙임')
  })

  it('AC40 이미 고친 글을 그대로 다시 저장해도 성공하면 편집을 닫는다', async () => {
    const edited = {
      shortScript: '내가 고친 30초',
      longScript: '내가 고친 2분',
      editedAt: '2026-12-08T10:00:00+09:00',
    }
    pitchesApi.fetchPitch.mockResolvedValue(donePitch({ editedScript: edited }))
    pitchesApi.saveScript.mockResolvedValue(donePitch({ editedScript: edited }))
    const wrapper = await mountTab()

    await card(wrapper, 'short').find('[data-action="edit"]').trigger('click')
    await card(wrapper, 'short').find('[data-action="save"]').trigger('click')
    await flushPromises()

    expect(pitchesApi.saveScript).toHaveBeenCalledTimes(1)
    expect(card(wrapper, 'short').find('textarea').exists()).toBe(false)
    expect(card(wrapper, 'short').find('[data-script]').text()).toBe('내가 고친 30초')
  })

  it('AC40 빈 글이면 저장을 끄고, 서버가 거절하면 그 문구를 보인다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(donePitch())
    pitchesApi.saveScript.mockRejectedValue(
      apiError(409, { code: 'PITCH_001', message: '소개 자료를 다시 만드는 중이에요.' }),
    )
    const wrapper = await mountTab()

    await card(wrapper, 'long').find('[data-action="edit"]').trigger('click')
    await card(wrapper, 'long').find('textarea').setValue('   ')
    expect(card(wrapper, 'long').find('[data-action="save"]').attributes('disabled')).toBeDefined()
    await card(wrapper, 'long').find('textarea').setValue('고친 2분 소개')
    await card(wrapper, 'long').find('[data-action="save"]').trigger('click')
    await flushPromises()
    expect(card(wrapper, 'long').find('[data-error="save"]').text()).toBe(
      '소개 자료를 다시 만드는 중이에요.',
    )
  })

  it('AC40 저장 중에는 다른 카드의 되돌리기를, 되돌리기 중에는 저장을 막는다 (Codex 리뷰)', async () => {
    const edited = {
      shortScript: '내가 고친 30초',
      longScript: '내가 고친 2분',
      editedAt: '2026-12-08T10:00:00+09:00',
    }
    pitchesApi.fetchPitch.mockResolvedValue(donePitch({ editedScript: edited }))
    let resolveSave
    pitchesApi.saveScript.mockImplementation(
      () => new Promise((resolve) => (resolveSave = resolve)),
    )
    let resolveReset
    pitchesApi.resetScript.mockImplementation(
      () => new Promise((resolve) => (resolveReset = resolve)),
    )
    const wrapper = await mountTab()

    await card(wrapper, 'short').find('[data-action="edit"]').trigger('click')
    await card(wrapper, 'short').find('textarea').setValue('또 고친 30초')
    await card(wrapper, 'short').find('[data-action="save"]').trigger('click')
    expect(card(wrapper, 'long').find('[data-action="reset"]').attributes('disabled')).toBeDefined()
    resolveSave(donePitch({ editedScript: { ...edited, shortScript: '또 고친 30초' } }))
    await flushPromises()

    await card(wrapper, 'long').find('[data-action="reset"]').trigger('click')
    await flushPromises()
    const confirm = [...document.querySelectorAll('[role="dialog"] button')].find(
      (b) => b.textContent.trim() === '되돌리기',
    )
    confirm.click()
    await flushPromises()
    await card(wrapper, 'short').find('[data-action="edit"]').trigger('click')
    expect(card(wrapper, 'short').find('[data-action="save"]').attributes('disabled')).toBeDefined()
    resolveReset(undefined)
    await flushPromises()
    expect(pitchesApi.saveScript).toHaveBeenCalledTimes(1)
  })

  it('AC40 고친 글이 있으면 AI 원본 보기와 되돌리기(확인창)가 있고, 확인하면 원본으로 돌아간다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(
      donePitch({
        editedScript: {
          shortScript: '내가 고친 30초',
          longScript: '내가 고친 2분',
          editedAt: '2026-12-08T10:00:00+09:00',
        },
      }),
    )
    pitchesApi.resetScript.mockResolvedValue(undefined)
    const wrapper = await mountTab()

    const short = card(wrapper, 'short')
    expect(short.find('[data-script]').text()).toBe('내가 고친 30초')
    await short.find('[data-disclosure="original"] button').trigger('click')
    expect(short.find('[data-original]').text()).toBe(donePitch().content.shortScript)

    await short.find('[data-action="reset"]').trigger('click')
    await flushPromises()
    const confirm = [...document.querySelectorAll('[role="dialog"] button')].find(
      (b) => b.textContent.trim() === '되돌리기',
    )
    confirm.click()
    await flushPromises()

    expect(pitchesApi.resetScript).toHaveBeenCalledWith(42)
    expect(card(wrapper, 'short').find('[data-script]').text()).toBe(
      donePitch().content.shortScript,
    )
    expect(card(wrapper, 'short').find('[data-badge="edited"]').exists()).toBe(false)
  })

  it('AC40 고친 뒤 다시 만들었으면 "고친 글은 그대로" 안내를 보인다', async () => {
    pitchesApi.fetchPitch.mockResolvedValue(
      donePitch({
        editedScript: { shortScript: 'a', longScript: 'b', editedAt: '2026-12-04T10:00:00+09:00' },
        editedBeforeRegeneration: true,
      }),
    )
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="regenerated-after-edit"]').text()).toBe(
      'AI 원본이 새로 만들어졌어요. 고친 글은 그대로예요.',
    )
  })
})
