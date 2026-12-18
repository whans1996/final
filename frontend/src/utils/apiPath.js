// AU-1 AC27: API 경로 표시. Spring 경로 변수의 정규식(`{id:\d+}`)은 이름만 남긴다 (`{id}`). 저장·요청 값은 그대로 둔다.

/** 정규식 경로 변수를 이름만 남긴 표시용 경로. 중괄호가 중첩된 정규식(`{x:[a-z]{2}}`)도 지운다 */
export function prettyApiPath(path) {
  const value = String(path ?? '')
  let out = ''
  let i = 0
  while (i < value.length) {
    if (value[i] !== '{') {
      out += value[i++]
      continue
    }
    // 짝이 맞는 닫는 중괄호까지 하나의 변수
    let depth = 0
    let j = i
    for (; j < value.length; j++) {
      if (value[j] === '{') depth++
      else if (value[j] === '}' && --depth === 0) break
    }
    const inner = value.slice(i + 1, j)
    const colon = inner.indexOf(':')
    out += `{${colon === -1 ? inner : inner.slice(0, colon)}}`
    i = j + 1
  }
  return out
}

/** 긴 목록을 처음에 보일 개수 (AU-1 AC27 "더 보기") */
export const API_PAGE = 50
