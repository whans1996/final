// UX-17 AC31 받아쓴 글에서 잘못 적힌 코드 이름을 눌러서 고칠 때 보일 이름들.
// 서버가 받아쓰기에 알려 주는 이름(TranscriptionHint)과 같은 규칙이다: 화면에 이미 보이는 파일 이름과 질문 속 영문 이름만.
const NAME = /[A-Za-z][A-Za-z0-9_]{2,59}/g
const MAX_NAMES = 12

/**
 * @param {string[]} paths 화면에 보이는 파일 경로 (파일 이름만 쓴다)
 * @param {string} [shown] 화면에 보이는 글 (그 안의 영문 이름만 쓴다)
 */
export function codeNames(paths, shown = '') {
  const files = paths.filter(Boolean).map((path) =>
    path
      .split('/')
      .at(-1)
      .replace(/\.[^.]+$/, ''),
  )
  const found = [...files, shown ?? ''].flatMap((text) => text.match(NAME) ?? [])
  return [...new Set(found)].slice(0, MAX_NAMES)
}
