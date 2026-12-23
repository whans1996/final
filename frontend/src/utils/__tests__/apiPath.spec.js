import { describe, expect, it } from 'vitest'
import { prettyApiPath } from '@/utils/apiPath'

describe('prettyApiPath (AU-1 AC27)', () => {
  it('AC27 경로 변수의 정규식을 지우고 이름만 남긴다', () => {
    expect(prettyApiPath('/api/analyses/{id:\\d+}/files/{fileId:\\d+}')).toBe(
      '/api/analyses/{id}/files/{fileId}',
    )
    expect(prettyApiPath('/api/codes/{code:[A-Z]{2}}')).toBe('/api/codes/{code}')
    expect(prettyApiPath('/api/posts/{id}')).toBe('/api/posts/{id}')
    expect(prettyApiPath('/api/plain')).toBe('/api/plain')
    expect(prettyApiPath(null)).toBe('')
  })
})
