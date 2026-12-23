import { describe, expect, it } from 'vitest'
import { fileLinesLabel, fileLinesTarget } from '@/utils/codeLink'

describe('codeLink 내 코드 줄 주소·이름 (NU-3 AC4·AC6)', () => {
  it('AC4 파일·줄이 있으면 분석 파일 탭의 그 줄 주소다 (ConceptAppearances와 같은 규칙)', () => {
    expect(fileLinesTarget(31, { fileId: 412, startLine: 24, endLine: 40 })).toBe(
      '/analyses/31/map?tab=files&file=412&lines=24-40',
    )
    expect(fileLinesTarget(31, { fileId: 412, startLine: 31, endLine: 31 })).toBe(
      '/analyses/31/map?tab=files&file=412&lines=31',
    )
  })

  it('AC4 줄이 없으면 파일까지만, 파일이 없으면 주소가 없다', () => {
    expect(fileLinesTarget(31, { fileId: 412, startLine: null, endLine: null })).toBe(
      '/analyses/31/map?tab=files&file=412',
    )
    expect(fileLinesTarget(31, { fileId: null, startLine: 3, endLine: 4 })).toBeNull()
    expect(fileLinesTarget(null, { fileId: 412 })).toBeNull()
    expect(fileLinesTarget(31, null)).toBeNull()
  })

  it('AC4 표시 이름은 파일 이름:a–b (한 줄이면 :a, 줄이 없으면 파일 이름만)', () => {
    expect(fileLinesLabel('src/auth/JwtProvider.java', 24, 40)).toBe('JwtProvider.java:24–40')
    expect(fileLinesLabel('src/auth/JwtProvider.java', 31, 31)).toBe('JwtProvider.java:31')
    expect(fileLinesLabel('src/auth/JwtProvider.java', null, null)).toBe('JwtProvider.java')
    expect(fileLinesLabel('Main.java', 3, null)).toBe('Main.java:3')
  })
})
