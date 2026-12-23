import { describe, expect, it } from 'vitest'
import { buildFolderTree, isCovered, isOwnedFile } from '@/utils/folderTree'

describe('folderTree (T-1a AC14)', () => {
  it('AC14 파일 경로의 모든 상위 폴더를 부모 바로 뒤에 자식 순서로 세어 준다', () => {
    const tree = buildFolderTree([
      'backend/src/AuthController.java',
      'backend/src/auth/JwtProvider.java',
      'backend-old/X.java',
      'frontend/src/views/Login.vue',
      'README.md',
    ])
    expect(tree.map((d) => d.path)).toEqual([
      'backend',
      'backend/src',
      'backend/src/auth',
      'backend-old',
      'frontend',
      'frontend/src',
      'frontend/src/views',
    ])
    expect(tree[0]).toEqual({ path: 'backend', name: 'backend', depth: 0, fileCount: 2 })
    expect(tree[2]).toEqual({ path: 'backend/src/auth', name: 'auth', depth: 2, fileCount: 1 })
  })

  it('AC14 상위 폴더를 고르면 그 아래 폴더는 포함으로 본다 (이름만 겹치면 아니다)', () => {
    expect(isCovered('backend/src', ['backend'])).toBe(true)
    expect(isCovered('backend', ['backend'])).toBe(false)
    expect(isCovered('backend-old', ['backend'])).toBe(false)
    expect(isOwnedFile('frontend/src/views/Login.vue', ['frontend/src/views'])).toBe(true)
    expect(isOwnedFile('frontend/src/viewsOld/A.vue', ['frontend/src/views'])).toBe(false)
  })
})
