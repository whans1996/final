// 소개 자료 표시 (I-2 AC15). 한국어 말하기는 약 초당 5자로 본다 (공백 포함).
const CHARS_PER_SECOND = 5

/** 읽는 시간(초). 빈 글이면 0. */
export function readingSeconds(text) {
  const length = text?.length ?? 0
  return Math.ceil(length / CHARS_PER_SECOND)
}

/** 브라우저에서 blob을 파일로 저장한다 (I-2 AC16). */
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  // 클릭 직후 바로 풀면 일부 브라우저(구버전 Safari)에서 다운로드가 끊긴다
  setTimeout(() => URL.revokeObjectURL(url), 0)
}
