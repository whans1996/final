import { readFileSync, readdirSync, statSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import TermsView from '@/views/TermsView.vue'
import * as authApi from '@/api/auth'
import { TERMS_SECTIONS, TERMS_VERSION } from '@/content/terms'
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
