// 단어 단위 비교 (NU-3 AC34 "설명 기록 비교"). 새 의존성 없이 가장 긴 공통 부분열(LCS)로 직접 구한다.
// 단어 = 공백(줄바꿈 포함)으로 나눈 말. 설명은 1000자 이하라 단어 수백 개의 표(n×m)로 충분하다.

/** 글을 단어 배열로 나눈다. 빈 값이면 [] */
export function splitWords(text) {
  return typeof text === 'string' ? text.split(/\s+/).filter(Boolean) : []
}

/**
 * 옛 글 → 새 글의 단어 차이. 이어진 같은 종류의 말은 한 묶음으로 모은다.
 * 바뀐 자리는 지움(delete) 다음 더함(insert) 순서다.
 * @param {string} before
 * @param {string} after
 * @returns {{ type: 'equal'|'insert'|'delete', words: string[] }[]}
 */
export function wordDiff(before, after) {
  const a = splitWords(before)
  const b = splitWords(after)
  const n = a.length
  const m = b.length
  const width = m + 1
  // lcs[i*width + j] = a[i..]와 b[j..]의 LCS 길이 (뒤에서부터 채운다)
  const lcs = new Uint32Array((n + 1) * width)
  for (let i = n - 1; i >= 0; i--) {
    for (let j = m - 1; j >= 0; j--) {
      lcs[i * width + j] =
        a[i] === b[j]
          ? lcs[(i + 1) * width + j + 1] + 1
          : Math.max(lcs[(i + 1) * width + j], lcs[i * width + j + 1])
    }
  }

  const ops = []
  const push = (type, word) => {
    const last = ops.at(-1)
    if (last?.type === type) last.words.push(word)
    else ops.push({ type, words: [word] })
  }
  let i = 0
  let j = 0
  while (i < n && j < m) {
    if (a[i] === b[j]) {
      push('equal', a[i])
      i += 1
      j += 1
    } else if (lcs[(i + 1) * width + j] >= lcs[i * width + j + 1]) {
      push('delete', a[i])
      i += 1
    } else {
      push('insert', b[j])
      j += 1
    }
  }
  while (i < n) push('delete', a[i++])
  while (j < m) push('insert', b[j++])
  return ops
}
