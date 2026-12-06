import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import HelpView from '@/views/help/HelpView.vue'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { hotkeyHelpOpen } from '@/composables/useShellDialogs'
import { MAX_ZIP_MB, REPO_HOSTS, STRUCTURE_STACKS } from '@/utils/supportedStacks'
import { TERMS_SECTIONS } from '@/content/terms'
import { mountAt } from '@/views/__tests__/viewTestUtils'

const login = () =>
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 7, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })

const QUESTIONS = [
  '어떤 코드를 분석하나요?',
  '분석은 얼마나 걸리나요?',
  '내 코드는 어디로 가나요?',
  '수준은 무엇이 다른가요?',
  '복습 날짜는 어떻게 정해지나요?',
  '공개 분석은 누가 보나요?',
]

const wrappers = []
afterEach(() => {
  wrappers.splice(0).forEach((w) => w.unmount())
  hotkeyHelpOpen.value = false
})

async function mountHelp(options) {
  const mounted = await mountAt(HelpView, '/help', options)
  wrappers.push(mounted.wrapper)
  await flushPromises()
  return mounted
}

describe('HelpView (WP-12b AC19~AC21)', () => {
  it('AC19 /help는 공개 route이고 탭 제목은 "도움말"이다', () => {
    const help = routes.find((r) => r.path === '/help')
    expect(help).toBeTruthy()
    expect(help.meta.title).toBe('도움말')
    expect(help.meta.requiresAuth).toBeFalsy()
    expect(help.meta.guestOnly).toBeFalsy()
  })

  it('AC19 제목과 FAQ 6개를 펼침 버튼으로 보이고, 처음에는 접혀 있다', async () => {
    const { wrapper } = await mountHelp()

    expect(wrapper.find('h1').text()).toBe('도움말')
    const triggers = wrapper.findAll('[data-faq] button[aria-expanded]')
    expect(triggers.map((t) => t.text().replace(/^[▸▾]\s*/, ''))).toEqual(QUESTIONS)
    expect(triggers.every((t) => t.attributes('aria-expanded') === 'false')).toBe(true)
  })

  it('AC19 "어떤 코드를 분석하나요?"는 지원 스택 상수와 같은 말을 쓴다', async () => {
    const { wrapper } = await mountHelp()
    await wrapper.find('[data-faq="stacks"] button').trigger('click')

    const text = wrapper.find('[data-faq="stacks"]').text()
    STRUCTURE_STACKS.forEach((s) => expect(text).toContain(s.name))
    REPO_HOSTS.forEach((h) => expect(text).toContain(h))
    expect(text).toContain(`${MAX_ZIP_MB}MB`)
  })

  it('AC19 "내 코드는 어디로 가나요?"는 이용 안내(WP-3 고지)의 외부 전송 문장을 그대로 쓰고 /terms로 잇는다', async () => {
    const { wrapper } = await mountHelp()
    await wrapper.find('[data-faq="code"] button').trigger('click')

    const text = wrapper.find('[data-faq="code"]').text()
    TERMS_SECTIONS.find((sec) => sec.id === 'transfer').items.forEach((item) =>
      expect(text).toContain(item),
    )
    expect(wrapper.find('[data-faq="code"] a[href="/terms"]').exists()).toBe(true)
  })

  it('AC19 "공개 분석은 누가 보나요?"는 비공개로 바꿔도 팀 공유·비밀 링크는 따로 풀어야 한다고 알린다 (PR 리뷰)', async () => {
    const { wrapper } = await mountHelp()
    await wrapper.find('[data-faq="public"] button').trigger('click')

    const text = wrapper.find('[data-faq="public"]').text()
    expect(text).not.toContain('남에게서 사라져요')
    expect(text).toContain('팀 공유와 비밀 링크는 각각 해제해야')
  })

  it('AC19 "단축키 보기"를 누르면 단축키 도움말이 열린다', async () => {
    const { wrapper } = await mountHelp()

    await wrapper.find('[data-action="show-hotkeys"]').trigger('click')

    expect(hotkeyHelpOpen.value).toBe(true)
  })

  it('AC20 회원이 "문의·피드백 남기기"를 누르면 자유 게시판 글쓰기로 간다', async () => {
    const { wrapper, router } = await mountHelp({ beforeNavigate: login })

    await wrapper.find('[data-action="feedback"]').trigger('click')

    // 이동할 화면이 지연 로드라 이동이 끝날 때까지 기다린다
    await vi.waitFor(() =>
      expect(router.currentRoute.value.fullPath).toBe('/community/write?board=FREE'),
    )
  })

  it('AC20 비회원은 로그인 뒤 자유 게시판 글쓰기로 돌아오게 로그인으로 간다', async () => {
    const { wrapper, router } = await mountHelp()

    await wrapper.find('[data-action="feedback"]').trigger('click')

    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/login'))
    expect(router.currentRoute.value.query.redirect).toBe('/community/write?board=FREE')
  })
})
