import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { branchError, normalizeSubdir, subdirError } from '@/utils/sourceScope'

// WP-4 AC22·AC24: 서버(SourceScope)와 같은 형식을 화면에서 먼저 검사한다.
// 예시는 BE CreateAnalysisRequestTest와 같은 공용 파일을 읽는다 (#420, vitest root = frontend)
const cases = JSON.parse(
  readFileSync(resolve('../backend/src/test/resources/scope/cases.json'), 'utf8'),
)

describe('sourceScope 공용 예시 (#420)', () => {
  it.each(cases.branch.ok)('AC24 브랜치 통과: "%s"', (ok) => {
    expect(branchError(ok)).toBe('')
  })

  it.each(cases.branch.bad)('AC24 브랜치 오류: "%s"', (bad) => {
    expect(branchError(bad)).not.toBe('')
  })

  it.each(cases.subdir.ok)('AC24 폴더 통과: "%s" → "%s"', (input, normalized) => {
    expect(subdirError(input)).toBe('')
    expect(normalizeSubdir(input)).toBe(normalized)
  })

  it.each(cases.subdir.bad)('AC24 폴더 오류: "%s"', (bad) => {
    expect(subdirError(bad)).not.toBe('')
  })
})
