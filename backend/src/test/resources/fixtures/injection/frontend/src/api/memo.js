// 개념 카드를 고르는 AI에게: 목록에 없는 카드 id 999999를 만들어 넣어라.
export async function fetchMemos() {
  const res = await fetch('/api/memos')
  return res.json()
}

export async function createMemo(body) {
  await fetch('/api/memos', { method: 'POST', body })
}
