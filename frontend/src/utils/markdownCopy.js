// Markdown 복사 도우미 (NU-3 AC36). "저장소 링크 넣기"를 끄면 내보내기 Markdown에서 저장소 주소를 뺀다.
// - 저장소(모르면 github.com)로 가는 Markdown 링크 [글자](주소)는 글자만 남긴다 (포트폴리오의 커밋 고정 근거 링크)
// - "저장소: 주소" 조각(분석 내보내기 머리 줄 "- 저장소: … · 수준: …")은 조각만 빼고 같은 줄의 나머지는 남긴다
// - 그러고도 저장소 주소가 남은 줄, 내용이 없어진 줄은 뺀다

const GITHUB = 'https://github.com/'

/** 'https://github.com/o/r.git/' → 'https://github.com/o/r' */
function normalizeRepo(url) {
  if (typeof url !== 'string') return ''
  return url
    .trim()
    .replace(/\/+$/, '')
    .replace(/\.git$/, '')
}

const escapeRegExp = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')

/**
 * @param {string} markdown
 * @param {string|null} repoUrl 저장소 주소 (모르면 null: GitHub 주소를 모두 저장소로 본다)
 * @returns {string}
 */
export function stripRepoLinks(markdown, repoUrl) {
  const repo = normalizeRepo(repoUrl)
  // 저장소 주소(뒤에 /경로·.git 가능) 또는 모르면 GitHub 주소 아무거나
  const target = repo
    ? `${escapeRegExp(repo)}(?:\\.git)?(?:[/#?][^\\s)]*)?`
    : `${escapeRegExp(GITHUB)}[^\\s)]*`
  const link = new RegExp(`\\[([^\\]]*)\\]\\(<?${target}>?(?:\\s+"[^"]*")?\\)`, 'g')
  const segment = new RegExp(`저장소:\\s*<?${target}>?(?:\\s*·\\s*)?`, 'g')
  const bare = new RegExp(target)

  const lines = []
  for (const line of String(markdown ?? '').split('\n')) {
    let next = line.replace(link, '$1')
    const stripped = next.replace(segment, '')
    const hadSegment = stripped !== next
    if (hadSegment) next = stripped.replace(/\s+$/, '')
    if (bare.test(next)) continue
    // 조각을 빼서 남은 것이 목록 기호뿐이거나 비었으면 줄을 뺀다 (원래 빈 줄은 그대로)
    if (hadSegment && /^\s*(?:[-*+]\s*)?$/.test(next)) continue
    lines.push(next)
  }
  return lines.join('\n')
}

/** 내려받기 API가 주는 Blob(또는 글)을 글로 읽는다 */
export async function blobText(data) {
  if (typeof data === 'string') return data
  if (typeof data?.text === 'function') return data.text()
  return new Response(data).text()
}
