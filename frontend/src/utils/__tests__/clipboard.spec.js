import { afterEach, describe, expect, it, vi } from 'vitest'
import { copyText } from '@/utils/clipboard'

// NU-3 AC37: 여러 곳의 navigator.clipboard?.writeText 가드를 모은 함수. 실패를 삼키지 않고 이유가 보이는 오류로 던진다
describe('copyText (NU-3 AC36·AC37)', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('AC36 클립보드에 글을 넣는다', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined)
    vi.stubGlobal('navigator', { clipboard: { writeText } })

    await copyText('# 제목')

    expect(writeText).toHaveBeenCalledWith('# 제목')
  })

  it('AC37 클립보드 API가 없으면(비보안 문맥) unavailable 오류를 던진다', async () => {
    vi.stubGlobal('navigator', {})

    await expect(copyText('x')).rejects.toMatchObject({
      name: 'ClipboardError',
      reason: 'unavailable',
      message: expect.stringContaining('클립보드를 쓸 수 없어요'),
    })
  })

  it('AC37 권한 거부로 실패하면 denied 오류를 던지고 원래 오류를 cause에 둔다', async () => {
    const denied = Object.assign(new Error('Document is not focused'), { name: 'NotAllowedError' })
    vi.stubGlobal('navigator', { clipboard: { writeText: vi.fn().mockRejectedValue(denied) } })

    const error = await copyText('x').catch((e) => e)

    expect(error).toMatchObject({ name: 'ClipboardError', reason: 'denied' })
    expect(error.message).toContain('클립보드에 넣지 못했어요')
    expect(error.cause).toBe(denied)
  })
})
