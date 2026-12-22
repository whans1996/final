// UC-9 U5: 화면 문구는 해요체로 맞춘다. 소스에 합쇼체("~습니다/~입니다") 문구가 다시 들어오지 않게 막는다.
// 범위 밖: 약관(content/terms.js)·라이선스 화면(LicensesView)은 문서라 합쇼체, 개발용 /dev/components, 테스트, 주석.
// BE 에러 메시지는 서버가 보내므로 이 검사와 관계없다. 동의 문구("…동의합니다")는 사용자가 하는 말이라 둔다.
import { describe, expect, it } from 'vitest'

const sources = import.meta.glob(['/src/**/*.vue', '/src/**/*.js'], {
  query: '?raw',
  import: 'default',
  eager: true,
})

const EXCLUDE = [
  /\/__tests__\//,
  /\/content\/terms\.js$/,
  /\/LicensesView\.vue$/,
  /\/ComponentGalleryView\.vue$/,
  /\/dev\//,
  // 자소서 예시 문장은 사용자가 쓰는 글이라 합쇼체가 맞다
  /\/design\/screens\/prep\/CoverScreen\.vue$/,
]
// 문장 끝 "…니다" (습니다·입니다·줍니다·봅니다 등). "아니다"(OX 보기)는 평서형이라 둔다
const ALLOW = ['동의합니다', '아니다']
// 문구 판별용 정규식(useConfirmDialog: 예전 합쇼체 확인 문구도 "삭제" 버튼으로)은 화면 문구가 아니다
const SKIP_LINE = /\/[^/]*니다[^/]*\/\.test\(/
const FORMAL = /[가-힣]+니다(?![가-힣])/g

function offenders() {
  const found = []
  for (const [path, src] of Object.entries(sources)) {
    if (EXCLUDE.some((r) => r.test(path))) continue
    src.split('\n').forEach((line, i) => {
      const t = line.trim()
      if (/^(\/\/|\*|\/\*|<!--)/.test(t) || SKIP_LINE.test(line)) return
      for (const m of line.matchAll(FORMAL)) {
        if (ALLOW.some((a) => m[0].endsWith(a))) continue
        found.push(`${path}:${i + 1} ${m[0]}`)
      }
    })
  }
  return found
}

describe('화면 문구 말투 (UC-9 U5)', () => {
  it('UC-9 AC5 범위 안 소스에 합쇼체 문구가 없다', () => {
    expect(offenders()).toEqual([])
  })
})
