import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import HelpView from '@/views/help/HelpView.vue'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { hotkeyHelpOpen } from '@/composables/useShellDialogs'
import { MAX_ZIP_MB, REPO_HOSTS, STRUCTURE_STACKS } from '@/utils/supportedStacks'
import { TERMS_SECTIONS } from '@/content/terms'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'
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
  // AU-1 AC62: 새 기능 5문항 + 브라우저 알림
  '모든 파일 해설은 무엇인가요?',
  '묻기 탭에는 무엇을 물을 수 있나요?',
  '자소서 확인은 어떻게 하나요?',
  '팀은 무엇을 함께 보나요?',
  '실행 흐름은 어떻게 만들어지나요?',
  '분석이 끝났을 때 알림을 받으려면?',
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

  it('AC19 제목과 FAQ 12개(AU-1 AC62)를 펼침 버튼으로 보이고, 처음에는 접혀 있다', async () => {
    const { wrapper } = await mountHelp()

    expect(wrapper.find('h1').text()).toBe('무엇이 궁금해요?')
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
    await vi.waitFor(
      () => expect(router.currentRoute.value.fullPath).toBe('/community/write?board=FREE'),
      { timeout: 10000 },
    )
  })

  it('AC20 비회원은 로그인 뒤 자유 게시판 글쓰기로 돌아오게 로그인으로 간다', async () => {
    const { wrapper, router } = await mountHelp()

    await wrapper.find('[data-action="feedback"]').trigger('click')

    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/login'))
    expect(router.currentRoute.value.query.redirect).toBe('/community/write?board=FREE')
  })
})

describe('HelpView 도움말 찾기 (UX-18)', () => {
  it('UX18 AC4 넣은 말이 질문이나 답에 든 질문만 남기고 개수를 말한다. 지우면 모두 돌아온다', async () => {
    const { wrapper } = await mountHelp()
    const keys = () => wrapper.findAll('[data-faq]').map((li) => li.attributes('data-faq'))
    const say = () => wrapper.get('[data-role="help-say"]')
    const search = wrapper.get('[data-field="help-search"]')
    expect(say().attributes('role')).toBe('status')

    await search.setValue('openai')
    expect(keys()).toEqual(['code'])
    expect(say().text()).toBe('1개를 찾았어요')
    await search.setValue('없는말없는말')
    expect(keys()).toEqual([])
    expect(say().text()).toContain('아직 없어요')
    // 못 찾아도 물어볼 곳은 그대로 있다
    expect(wrapper.find('[data-action="feedback"]').exists()).toBe(true)
    await search.setValue('')
    expect(keys()).toHaveLength(QUESTIONS.length)
  })
})

describe('HelpView 물음길 모양 (NU-1h AC-H2)', () => {
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H2 질문마다 상자 안 h3 버튼이 펼침(role=region)을 가리키고, 그대로 둔 data-faq·data-action이 있다', async () => {
    const { wrapper } = await mountHelp()

    const items = wrapper.findAll('[data-faq]')
    expect(items.map((li) => li.attributes('data-faq'))).toEqual([
      'stacks',
      'time',
      'code',
      'level',
      'review',
      'public',
      'full',
      'ask',
      'coverletter',
      'team',
      'flow',
      'notify',
    ])
    const button = wrapper.find('[data-faq="time"] h3 button')
    await button.trigger('click')
    await flushPromises()
    const region = wrapper.find('[data-faq="time"] [role="region"]')
    expect(region.attributes('aria-labelledby')).toBe(button.attributes('id'))
    expect(button.attributes('aria-controls')).toBe(region.attributes('id'))
    expect(wrapper.find('[data-action="show-hotkeys"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="feedback"]').exists()).toBe(true)
  })

  it('AU-1 AC62 진행 화면 "켜는 방법" 링크(#faq-notify-b)로 오면 알림 답이 펼쳐져 있다', async () => {
    const { wrapper } = await mountAt(HelpView, '/help#faq-notify-b')
    wrappers.push(wrapper)
    await flushPromises()
    expect(wrapper.get('#faq-notify-b').attributes('aria-expanded')).toBe('true')
    expect(wrapper.get('#faq-time-b').attributes('aria-expanded')).toBe('false')
  })

  it('NU1h AC-H2 연출: 펼칠 때 답 왼쪽 선이 한 번 그려지고(반복 없음), 접으면 선도 사라진다', async () => {
    mockMatchMedia({})
    const { wrapper } = await mountHelp()
    const line = () => wrapper.find('[data-faq="level"] [data-role="answer-line"]')

    expect(line().exists()).toBe(false)
    await wrapper.find('[data-faq="level"] button').trigger('click')
    await flushPromises()
    expect(line().attributes('aria-hidden')).toBe('true')
    const style = line().find('path').attributes('style')
    expect(style).toContain('vn-draw')
    expect(style).not.toContain('infinite')

    await wrapper.find('[data-faq="level"] button').trigger('click')
    await flushPromises()
    expect(line().exists()).toBe(false)
  })

  it('NU1h AC-H2 동작 줄이기면 펼친 답의 선이 다 그려진 채로 보인다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountHelp()

    await wrapper.find('[data-faq="review"] button').trigger('click')
    await flushPromises()
    const style = wrapper
      .find('[data-faq="review"] [data-role="answer-line"] path')
      .attributes('style')
    expect(style).toContain('stroke-dashoffset: 0')
    expect(style).not.toContain('vn-draw')
  })
})
