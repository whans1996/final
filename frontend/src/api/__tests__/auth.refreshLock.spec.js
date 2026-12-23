import { afterEach, describe, expect, it, vi } from 'vitest'
import http from '@/api/http'
import { refresh } from '@/api/auth'

describe('재발급은 탭끼리 한 번에 하나씩 (UX-17)', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('앞 탭의 재발급이 끝난 뒤에 다음 탭이 요청을 보낸다', async () => {
    let tail = Promise.resolve()
    const locks = {
      request: vi.fn((_name, run) => {
        const next = tail.then(run)
        tail = next.catch(() => {})
        return next
      }),
    }
    vi.stubGlobal('navigator', { locks })
    let active = 0
    let most = 0
    const post = vi.spyOn(http, 'post').mockImplementation(async () => {
      most = Math.max(most, ++active)
      await new Promise((r) => setTimeout(r, 5))
      active -= 1
      return { data: { accessToken: 'a' } }
    })
    await Promise.all([refresh(), refresh(), refresh()])
    expect(post).toHaveBeenCalledTimes(3)
    expect(most).toBe(1)
    post.mockRestore()
  })

  it('잠금이 없는 브라우저에서도 그대로 부른다', async () => {
    vi.stubGlobal('navigator', {})
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: { accessToken: 'b' } })
    await expect(refresh()).resolves.toEqual({ accessToken: 'b' })
    post.mockRestore()
  })
})
