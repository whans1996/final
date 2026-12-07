import { describe, expect, it } from 'vitest'
import { branchError, normalizeSubdir, subdirError } from '@/utils/sourceScope'

// WP-4 AC22·AC24: 서버(SourceScope)와 같은 형식을 화면에서 먼저 검사한다
describe('sourceScope', () => {
  it('AC24 브랜치: 빈 값과 흔한 이름은 통과한다', () => {
    for (const ok of ['', 'dev', 'feature/login', 'release-1.2', 'v2_x']) {
      expect(branchError(ok)).toBe('')
    }
  })

  it('AC24 브랜치: 허용 밖 문자·..·앞 /·앞 -·끝 .lock·// ·끝 /·. 으로 시작·끝나는 조각·100자 초과는 오류다', () => {
    for (const bad of [
      'dev branch',
      '한글',
      'a..b',
      '/dev',
      '-dev',
      'dev.lock',
      'a//b',
      'dev/',
      '.',
      './x',
      'a/./b',
      'a/.',
      '.hidden',
      'dev.',
      'a'.repeat(101),
    ]) {
      expect(branchError(bad)).not.toBe('')
    }
  })

  it('AC24 폴더: 앞뒤 /를 떼고 조각 문자·..·200자를 본다', () => {
    expect(normalizeSubdir(' /apps/api/ ')).toBe('apps/api')
    for (const ok of ['', 'backend', 'apps/api', '/backend/', 'web.v2/src_x']) {
      expect(subdirError(ok)).toBe('')
    }
    for (const bad of ['../etc', 'a/../b', 'a//b', 'my app', '폴더', 'a'.repeat(201)]) {
      expect(subdirError(bad)).not.toBe('')
    }
  })
})
