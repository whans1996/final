import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AdminSignupInvitesView from '@/views/admin/AdminSignupInvitesView.vue'
import * as invitesApi from '@/api/adminSignupInvites'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { mountAt } from '@/views/__tests__/viewTestUtils'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/adminSignupInvites')

const FUTURE = '2099-12-31T23:59:59+09:00'
const PAST = '2020-01-01T23:59:59+09:00'

function invite(over) {
  return {
    id: 1,
    code: null,
    label: '참가자',
    maxUses: 5,
    usedCount: 1,
    expiresAt: FUTURE,
    revoked: false,
    createdAt: '2026-12-10T10:00:00+09:00',
    ...over,
  }
}

const ROWS = [
  invite({ id: 4, label: '사용 가능', usedCount: 1 }),
  invite({ id: 3, label: '만료', expiresAt: PAST }),
  invite({ id: 2, label: '다 씀', maxUses: 1, usedCount: 1 }),
  invite({ id: 1, label: '취소함', revoked: true }),
]

function asAdmin() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 16, nickname: '운영자', level: 'SENIOR', role: 'ADMIN' },
  })
}

let mounted
async function mountView() {
  mounted = await mountAt(AdminSignupInvitesView, '/admin/signup-invites', {
    beforeNavigate: asAdmin,
    attachTo: document.body,
  })
  await flushPromises()
  return mounted
}

const dialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)
const rows = (wrapper) => wrapper.findAll('[data-invite]')
const row = (wrapper, id) => wrapper.find(`[data-invite="${id}"]`)

async function fill(wrapper, { label, maxUses, validDays }) {
  await wrapper.find('[data-field="label"]').setValue(label)
  await wrapper.find('[data-field="maxUses"]').setValue(maxUses)
  await wrapper.find('[data-field="validDays"]').setValue(validDays)
}

describe('AdminSignupInvitesView (O-1a AC13~AC15, #448)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    invitesApi.fetchSignupInvites.mockResolvedValue(ROWS)
  })

  afterEach(() => {
    mounted?.wrapper.unmount()
    document.body.innerHTML = ''
  })

  it('AC13 관리자 메뉴 "가입 초대"(order 50)이고 관리자만 들어온다', () => {
    const admin = routes.find((r) => r.path === '/admin')
    expect(admin.meta.requiresAdmin).toBe(true)
    const child = admin.children.find((c) => c.path === 'signup-invites')
    expect(child.meta.adminNav).toEqual({ label: '가입 초대', order: 50 })
  })

  it('AC13 목록은 이름표·사용 수/최대·만료 시각·상태 4종을 서버 순서(최근 만든 순)로 보인다', async () => {
    const { wrapper } = await mountView()

    expect(invitesApi.fetchSignupInvites).toHaveBeenCalledTimes(1)
    expect(rows(wrapper).map((r) => r.attributes('data-invite'))).toEqual(['4', '3', '2', '1'])
    const first = row(wrapper, 4)
    expect(first.text()).toContain('사용 가능')
    expect(first.find('[data-cell="uses"]').text()).toBe('1 / 5')
    expect(first.find('[data-cell="expires"]').text()).toBe('2099.12.31 23:59')
    expect(rows(wrapper).map((r) => r.find('[data-status]').attributes('data-status'))).toEqual([
      'ACTIVE',
      'EXPIRED',
      'USED_UP',
      'REVOKED',
    ])
    expect(rows(wrapper).map((r) => r.find('[data-status]').text())).toEqual([
      '사용 가능',
      '만료',
      '다 씀',
      '취소',
    ])
    // 취소 버튼은 사용 가능한 코드에만
    expect(row(wrapper, 4).find('[data-action="revoke-invite"]').exists()).toBe(true)
    for (const id of [3, 2, 1]) {
      expect(row(wrapper, id).find('[data-action="revoke-invite"]').exists()).toBe(false)
    }
  })

  it('AC13 빈 목록이면 안내와 만들기 폼을 보인다', async () => {
    invitesApi.fetchSignupInvites.mockResolvedValue([])
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-empty]').text()).toBe('아직 만든 초대 코드가 없어요')
    expect(wrapper.find('form[data-form="create-invite"]').exists()).toBe(true)
  })

  it('AC13 목록을 못 받으면 에러와 다시 시도', async () => {
    invitesApi.fetchSignupInvites
      .mockRejectedValueOnce({ response: { data: { message: '서버 오류' } } })
      .mockResolvedValueOnce(ROWS)
    const { wrapper } = await mountView()

    expect(wrapper.text()).toContain('서버 오류')
    const retry = wrapper.findAll('button').find((b) => b.text().includes('다시 시도'))
    await retry.trigger('click')
    await flushPromises()
    expect(rows(wrapper)).toHaveLength(4)
  })

  it('AC14 범위 밖 값이면 요청하지 않고 칸 아래에 안내한다', async () => {
    const { wrapper } = await mountView()

    await fill(wrapper, { label: '  ', maxUses: 501, validDays: 0 })
    await wrapper.find('form[data-form="create-invite"]').trigger('submit')
    await flushPromises()

    expect(invitesApi.createSignupInvite).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('이름표는 1~50자로 입력하세요.')
    expect(wrapper.text()).toContain('최대 사용 수는 1~500이에요.')
    expect(wrapper.text()).toContain('유효 일수는 1~30일이에요.')
  })

  it('AC14 서버 400 COMMON_400의 칸별 사유도 같은 자리에 보인다', async () => {
    invitesApi.createSignupInvite.mockRejectedValue({
      response: {
        status: 400,
        data: { code: 'COMMON_400', message: '입력값 오류', details: { label: '이름표 오류' } },
      },
    })
    const { wrapper } = await mountView()

    await fill(wrapper, { label: '청중', maxUses: 50, validDays: 14 })
    await wrapper.find('form[data-form="create-invite"]').trigger('submit')
    await flushPromises()

    expect(wrapper.text()).toContain('이름표 오류')
  })

  it('AC14 만들면 원문 코드를 한 번만 보이는 패널·복사 버튼을 띄우고 목록 맨 위에 더한다. 닫으면 원문이 사라진다', async () => {
    let resolve
    invitesApi.createSignupInvite.mockReturnValue(new Promise((r) => (resolve = r)))
    const writeText = vi.fn().mockResolvedValue()
    vi.stubGlobal('navigator', { ...navigator, clipboard: { writeText } })
    const { wrapper } = await mountView()

    await fill(wrapper, { label: ' 청중 ', maxUses: '50', validDays: '14' })
    await wrapper.find('form[data-form="create-invite"]').trigger('submit')
    await flushPromises()
    // 만드는 동안 버튼 잠금
    expect(
      wrapper.find('[data-action="create-invite"]').attributes('aria-busy') ??
        wrapper.find('[data-action="create-invite"]').attributes('disabled'),
    ).toBeDefined()

    resolve(invite({ id: 9, code: 'K7QM-X4RT-9PWA', label: '청중', maxUses: 50, usedCount: 0 }))
    await flushPromises()

    expect(invitesApi.createSignupInvite).toHaveBeenCalledWith({
      label: '청중',
      maxUses: 50,
      validDays: 14,
    })
    const panel = wrapper.find('[data-role="new-invite-code"]')
    expect(panel.text()).toContain('K7QM-X4RT-9PWA')
    expect(panel.text()).toContain('이 화면을 벗어나면 다시 볼 수 없어요')
    expect(panel.text()).toContain('2099.12.31 23:59')
    expect(rows(wrapper)[0].attributes('data-invite')).toBe('9')
    // 목록 행에는 원문이 없다
    expect(rows(wrapper)[0].text()).not.toContain('K7QM-X4RT-9PWA')

    await panel.find('[data-action="copy-invite-code"]').trigger('click')
    await flushPromises()
    expect(writeText).toHaveBeenCalledWith('K7QM-X4RT-9PWA')
    expect(wrapper.find('[data-role="copy-result"]').text()).toBe('복사했어요')

    await panel.find('[data-action="close-invite-code"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-role="new-invite-code"]').exists()).toBe(false)
    expect(wrapper.html()).not.toContain('K7QM-X4RT-9PWA')
    vi.unstubAllGlobals()
  })

  it('AC14 복사에 실패하면 직접 복사하라고 안내한다', async () => {
    invitesApi.createSignupInvite.mockResolvedValue(invite({ id: 9, code: 'AAAA-BBBB-CCCC' }))
    vi.stubGlobal('navigator', {
      ...navigator,
      clipboard: { writeText: vi.fn().mockRejectedValue(new Error('denied')) },
    })
    const { wrapper } = await mountView()

    await fill(wrapper, { label: '청중', maxUses: 5, validDays: 7 })
    await wrapper.find('form[data-form="create-invite"]').trigger('submit')
    await flushPromises()
    await wrapper.find('[data-action="copy-invite-code"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-role="copy-result"]').text()).toBe(
      '복사하지 못했어요. 코드를 직접 복사해 주세요.',
    )
    vi.unstubAllGlobals()
  })

  it('AC15 취소는 화면 안 확인 뒤 DELETE하고 행 상태를 "취소"로 바꾸며 버튼을 없앤다', async () => {
    invitesApi.revokeSignupInvite.mockResolvedValue()
    const { wrapper } = await mountView()

    await row(wrapper, 4).find('[data-action="revoke-invite"]').trigger('click')
    await flushPromises()
    expect(dialog()).not.toBeNull()
    dialogButton('취소하기').click()
    await flushPromises()

    expect(invitesApi.revokeSignupInvite).toHaveBeenCalledWith(4)
    expect(row(wrapper, 4).find('[data-status]').attributes('data-status')).toBe('REVOKED')
    expect(row(wrapper, 4).find('[data-action="revoke-invite"]').exists()).toBe(false)
    expect(invitesApi.fetchSignupInvites).toHaveBeenCalledTimes(1)
  })

  it('AC15 404면 "이미 없는 코드예요" 뒤 목록을 다시 불러온다', async () => {
    invitesApi.revokeSignupInvite.mockRejectedValue({
      response: { status: 404, data: { code: 'INVITE_404', message: '없음' } },
    })
    const { wrapper } = await mountView()

    await row(wrapper, 4).find('[data-action="revoke-invite"]').trigger('click')
    await flushPromises()
    dialogButton('취소하기').click()
    await flushPromises()

    expect(wrapper.text()).toContain('이미 없는 코드예요')
    expect(invitesApi.fetchSignupInvites).toHaveBeenCalledTimes(2)
  })
})

// NU-1h 시안 Q-Settings-Admin "가입 초대": 연출은 하나 — 새 코드에 형광펜(TextHighlighter)을 한 번 칠한다
describe('AdminSignupInvitesView (NU-1h AC-H3)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    invitesApi.fetchSignupInvites.mockResolvedValue(ROWS)
    invitesApi.createSignupInvite.mockResolvedValue(
      invite({ id: 9, code: 'K7QM-X4RT-9PWA', label: '청중', maxUses: 50, usedCount: 0 }),
    )
  })

  afterEach(() => {
    mounted?.wrapper.unmount()
    document.body.innerHTML = ''
    restoreBrowserMocks()
  })

  async function createCode(wrapper) {
    await fill(wrapper, { label: '청중', maxUses: '50', validDays: '14' })
    await wrapper.find('form[data-form="create-invite"]').trigger('submit')
    await flushPromises()
    return wrapper.find('[data-role="new-invite-code-text"]')
  }

  it('NU1h AC-H3 만들기는 카드 폼이고 목록은 1px 선 표다 (data-form·data-field·data-action 그대로)', async () => {
    const { wrapper } = await mountView()

    const card = wrapper.find('section[aria-labelledby="create-invite-title"]')
    expect(card.classes()).toEqual(expect.arrayContaining(['rounded-md', 'border', 'bg-surface']))
    expect(card.find('form[data-form="create-invite"]').exists()).toBe(true)
    for (const field of ['label', 'maxUses', 'validDays']) {
      expect(card.find(`[data-field="${field}"]`).exists()).toBe(true)
    }
    expect(card.find('[data-action="create-invite"]').exists()).toBe(true)
    expect(wrapper.find('table').element.parentElement.className).toContain('rounded-md')
  })

  it('NU1h AC-H3 새 코드는 화면에 들어올 때 형광펜을 한 번 칠한다 (들어오기 전에는 칠하지 않는다)', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const { wrapper } = await mountView()

    const code = await createCode(wrapper)
    expect(code.text()).toBe('K7QM-X4RT-9PWA')
    expect(code.classes()).not.toContain('hl-sweep')

    observers.at(-1).emit(true)
    await flushPromises()
    expect(code.classes()).toEqual(expect.arrayContaining(['hl-sweep', 'text-on-highlight']))
    expect(code.attributes('style')).toContain('--hl-delay: 0.25s')
  })

  it('NU1h AC-H3 동작 줄이기면 새 코드가 칠해진 끝 상태로 바로 보인다', async () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const { wrapper } = await mountView()

    const code = await createCode(wrapper)
    expect(code.classes()).toContain('hl-sweep')
    expect(code.attributes('style')).toContain('animation: none')
    expect(code.attributes('style')).toContain('background-size: 100% 100%')
  })
})
