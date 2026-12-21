// UX-8 AC46 서비스 한 줄 문구. 랜딩 제목·탭 제목·도움말 첫 문장이 여기서 읽고,
// JS가 읽을 수 없는 곳(index.html title·description·OG, README 첫 줄)은 utils/__tests__/tagline.spec.js가 같은지 확인한다.

/** 제목 앞부분 (랜딩 h1 첫 줄) */
export const TAGLINE_LEAD = 'AI가 만든 내 프로젝트,'
/** 형광펜을 칠하는 핵심 구절. 랜딩 h1은 1024 이상에서 이 두 조각을 두 줄로 나눈다 */
export const TAGLINE_MARK_LINES = ['면접에서 설명할', '수 있게']
export const TAGLINE_MARK = TAGLINE_MARK_LINES.join(' ')

/** 한 줄 문구 전체 */
export const TAGLINE = `${TAGLINE_LEAD} ${TAGLINE_MARK}`
