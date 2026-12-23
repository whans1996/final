import { describe, expect, it } from 'vitest'
import { codeNames } from '@/utils/codeNames'

describe('codeNames (UX-17 AC31)', () => {
  it('UX-17 AC31 파일 이름과 질문 속 영문 이름만 한 번씩 준다', () => {
    expect(
      codeNames(
        ['src/main/java/a/AuthService.java', 'src/api/auth.js', null],
        'AuthService에서 `passwordEncoder.matches`를 쓰는 이유는 무엇인가요?',
      ),
    ).toEqual(['AuthService', 'auth', 'passwordEncoder', 'matches'])
  })
})
