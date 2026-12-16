import { readFileSync, readdirSync, statSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import TermsView from '@/views/TermsView.vue'
import * as authApi from '@/api/auth'
import { TERMS_SECTIONS, TERMS_VERSION } from '@/content/terms'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'
import { mountAt } from './viewTestUtils'

vi.mock('@/api/auth')

const HERE = dirname(fileURLToPath(import.meta.url))
const SRC = resolve(HERE, '../..')

describe('TermsView (WP-3 AC9 이용 안내·개인정보 처리 방침)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC9 한 화면에 7개 절(안내·수집·목적·외부 전송·업로드 코드·탈퇴·나이)과 서버의 고지 버전을 보인다', async () => {
    authApi.fetchSignupOptions.mockResolvedValue({
      inviteRequired: true,
      termsVersion: '2026-12-14',
    })
    const { wrapper } = await mountAt(TermsView, '/terms')

    const ids = wrapper
      .findAll('[data-terms-section]')
      .map((s) => s.attributes('data-terms-section'))
    expect(ids).toEqual(['about', 'collect', 'purpose', 'transfer', 'code', 'withdraw', 'age'])
    const text = wrapper.text()
    expect(text).toContain('학습 프로젝트')
    expect(text).toContain('법률 자문을 받지 않고')
    expect(text).toContain('12월 12일부터 12월 24일')
    expect(text).toContain('외부 AI 모델(OpenAI)')
    // O-1c AC9: OpenAI 직접이 기본이고 게이트웨이는 장애 때만 (옛 "게이트웨이를 거쳐 OpenAI로" 문구가 아니다)
    expect(text).toContain('교육용 AI 게이트웨이를 거쳐')
    expect(text).not.toContain('게이트웨이를 거쳐 외부 AI 모델(OpenAI)로')
    expect(text).toContain('GitHub 또는 GitLab')
    expect(text).toContain('분석 요약(개요)과 퀴즈 문항은 풀이 기록 통계를 위해 남습니다')
    expect(text).toContain('면접 답과 피드백')
    expect(text).toContain('바로 지웁니다')
    expect(text).toContain('탈퇴한 회원')
    expect(text).toContain('만 14세 미만은 가입할 수 없습니다')
    expect(text).not.toContain('SSAFY GMS')
    expect(wrapper.find('[data-role="terms-version"]').text()).toContain('2026-12-14')
  })

  it('AC9 버전을 못 받으면 본문 파일의 버전을 보인다', async () => {
    authApi.fetchSignupOptions.mockRejectedValue(new Error('network'))
    const { wrapper } = await mountAt(TermsView, '/terms')

    expect(wrapper.find('[data-role="terms-version"]').text()).toContain(TERMS_VERSION)
  })

  it('AC4 본문 파일의 버전은 서버 app.terms.version과 같다 (본문을 바꾸면 둘 다 올린다)', () => {
    const yml = readFileSync(
      resolve(SRC, '../../backend/src/main/resources/application.yml'),
      'utf8',
    )
    const serverVersion = yml.match(/terms:\s*\n\s*version:\s*"([^"]+)"/)[1]
    expect(TERMS_VERSION).toBe(serverVersion)
    expect(TERMS_SECTIONS.length).toBe(7)
  })
})

/** src 아래 .vue·.js 파일 (테스트 제외). */
function sourceFiles(dir) {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name)
    if (statSync(path).isDirectory()) return name === '__tests__' ? [] : sourceFiles(path)
    return /\.(vue|js)$/.test(name) ? [path] : []
  })
}

/** 주석 줄(//, *, <!--)을 뺀 줄. */
function nonCommentLines(file) {
  return readFileSync(file, 'utf8')
    .split(/\r?\n/)
    .filter((line) => !/^\s*(\/\/|\*|\/\*|<!--)/.test(line))
}

describe('WP-3 AC10 사용자에게 보이는 문자열', () => {
  it('AC10 FE 화면 문자열에 내부 이름 "SSAFY GMS"가 없다 (코드 주석은 제외)', () => {
    const offenders = sourceFiles(SRC).filter((file) =>
      nonCommentLines(file).some((line) => line.includes('SSAFY GMS')),
    )
    expect(offenders).toEqual([])
  })
})

describe('TermsView 물음길 모양 (NU-1h AC-H2)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    authApi.fetchSignupOptions.mockResolvedValue({ termsVersion: TERMS_VERSION })
  })
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H2 목차 7개가 절로 이어지고, 4절 그림이 보내는 것 → 받는 곳 4줄(마지막은 보내지 않음)이다', async () => {
    const { wrapper } = await mountAt(TermsView, '/terms#terms-transfer')

    const toc = wrapper.findAll('[data-role="terms-toc"] a')
    expect(toc.map((a) => a.attributes('href'))).toEqual(
      TERMS_SECTIONS.map((s) => `/terms#terms-${s.id}`),
    )
    expect(toc.map((a) => a.text())).toEqual(TERMS_SECTIONS.map((s) => s.title))
    // 지금 위치는 주소의 #절
    expect(toc[3].attributes('aria-current')).toBe('location')
    expect(toc.filter((a) => a.attributes('aria-current'))).toHaveLength(1)
    TERMS_SECTIONS.forEach((s) =>
      expect(wrapper.find(`[data-terms-section="${s.id}"]`).attributes('id')).toBe(`terms-${s.id}`),
    )

    const figure = wrapper.find('[data-terms-section="transfer"] [data-role="transfer-flow"]')
    expect(figure.find('figcaption').text()).toBe('한눈에 보기: 무엇이 어디로 가나요')
    const rows = figure.findAll('[data-role="flow-row"]')
    expect(rows).toHaveLength(4)
    expect(rows[0].text()).toContain('OpenAI')
    expect(rows[1].text()).toContain('Google Gemini 임베딩')
    expect(rows[2].text()).toContain('GitHub · GitLab')
    expect(rows[3].attributes('data-blocked')).toBe('true')
    expect(rows[3].text()).toContain('보내지 않아요')
    // 받는 곳 이름은 본문(terms.js transfer)에 있는 말이다
    const transfer = TERMS_SECTIONS.find((s) => s.id === 'transfer').items.join(' ')
    ;['OpenAI', 'Google Gemini 임베딩', 'GitHub', 'GitLab'].forEach((name) =>
      expect(transfer).toContain(name),
    )
  })

  it('NU1h AC-H2 연출: 그림이 들어오면 선이 차례로(0.25초 간격) 한 번 채워지고 빛 점이 한 번 지나간다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const { wrapper } = await mountAt(TermsView, '/terms')
    await nextTick()

    const lines = () => wrapper.findAll('[data-role="flow-line"]')
    expect(lines()).toHaveLength(3)
    lines().forEach((l) => expect(l.attributes('style')).toContain('scaleX(0)'))

    observers.forEach((o) => o.emit(true))
    await nextTick()
    const styles = lines().map((l) => l.attributes('style'))
    styles.forEach((style) => {
      expect(style).toContain('vn-rail-fill')
      expect(style).not.toContain('infinite')
    })
    expect(styles[0]).toContain('300ms')
    expect(styles[1]).toContain('550ms')
    expect(wrapper.findAll('[data-role="flow-dot"]')).toHaveLength(3)
  })

  it('NU1h AC-H2 동작 줄이기면 선이 다 채워진 채로 보이고 빛 점이 없다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountAt(TermsView, '/terms')
    await nextTick()

    wrapper.findAll('[data-role="flow-line"]').forEach((l) => {
      expect(l.attributes('style') ?? '').not.toContain('vn-rail-fill')
      expect(l.attributes('style') ?? '').not.toContain('scaleX(0)')
    })
    expect(wrapper.find('[data-role="flow-dot"]').exists()).toBe(false)
  })
})
