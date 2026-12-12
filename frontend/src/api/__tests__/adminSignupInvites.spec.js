import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import http from '@/api/http'
import {
  createSignupInvite,
  fetchSignupInvites,
  revokeSignupInvite,
} from '@/api/adminSignupInvites'

// API 계약(기존 WP-3 AC6 `/api/admin/signup-invites`, O-1a spec 3절)과 URL·메서드·본문이 같은지 확인한다.
// 화면 테스트는 이 모듈을 통째로 모킹하므로 경로가 틀려도 거기서는 잡히지 않는다 (PR 리뷰)
function capture(data = {}, status = 200) {
  const calls = []
  http.defaults.adapter = async (config) => {
    calls.push(config)
    return { data, status, statusText: 'OK', headers: {}, config }
  }
  return calls
}

describe('adminSignupInvites API (O-1a AC13~AC15)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('목록은 GET /api/admin/signup-invites이고 배열을 그대로 돌려준다', async () => {
    const list = [{ id: 1, code: null, label: '참가자', maxUses: 5, usedCount: 0 }]
    const calls = capture(list)

    await expect(fetchSignupInvites()).resolves.toEqual(list)
    expect(calls[0].method).toBe('get')
    expect(calls[0].url).toBe('/admin/signup-invites')
    expect(calls[0].baseURL).toBe('/api')
  })

  it('만들기는 POST에 이름표·최대 사용 수·유효 일수를 보내고 원문 코드가 든 응답을 돌려준다', async () => {
    const created = { id: 2, code: 'TEST-CODE-0000', label: '참가자', maxUses: 5 }
    const calls = capture(created, 201)

    await expect(
      createSignupInvite({ label: '참가자', maxUses: 5, validDays: 7 }),
    ).resolves.toEqual(created)
    expect(calls[0].method).toBe('post')
    expect(calls[0].url).toBe('/admin/signup-invites')
    expect(JSON.parse(calls[0].data)).toEqual({ label: '참가자', maxUses: 5, validDays: 7 })
  })

  it('취소는 DELETE /api/admin/signup-invites/{id}이고 204면 undefined', async () => {
    const calls = capture('', 204)

    await expect(revokeSignupInvite(7)).resolves.toBeUndefined()
    expect(calls[0].method).toBe('delete')
    expect(calls[0].url).toBe('/admin/signup-invites/7')
  })
})
