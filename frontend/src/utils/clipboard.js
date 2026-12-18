// 클립보드에 글 넣기 (NU-3 AC36·AC37). 여러 컴포넌트의 `navigator.clipboard?.writeText` 가드를 한 곳에 모은 함수다
// (기존 곳은 그대로 두고 새 코드부터 쓴다). 실패를 삼키지 않고 이유(reason)가 붙은 ClipboardError를 던진다:
// - unavailable: 클립보드 API가 없다 (http 같은 비보안 문맥, 오래된 브라우저)
// - denied: 브라우저가 거절했다 (권한 거부, 창에 포커스 없음)

export class ClipboardError extends Error {
  /**
   * @param {'unavailable'|'denied'} reason
   * @param {string} message
   * @param {unknown} [cause]
   */
  constructor(reason, message, cause) {
    super(message, cause === undefined ? undefined : { cause })
    this.name = 'ClipboardError'
    this.reason = reason
  }
}

/**
 * 글을 클립보드에 넣는다.
 * @param {string} text
 * @returns {Promise<void>}
 * @throws {ClipboardError}
 */
export async function copyText(text) {
  const clipboard = globalThis.navigator?.clipboard
  if (typeof clipboard?.writeText !== 'function') {
    throw new ClipboardError(
      'unavailable',
      '이 브라우저(또는 보안 연결이 아닌 주소)에서는 클립보드를 쓸 수 없어요',
    )
  }
  try {
    await clipboard.writeText(text)
  } catch (cause) {
    throw new ClipboardError(
      'denied',
      '클립보드에 넣지 못했어요. 브라우저가 클립보드 권한을 막았을 수 있어요',
      cause,
    )
  }
}
