// WP-6 수준 전환 테스트용 응답 (GET /levels·/explanations 모양, docs/specs/WP-6-level-explain.md 3절)

const LEVEL_ORDER = ['BEGINNER', 'JUNIOR', 'SENIOR']

export function levelEntry(level, status = 'NONE', extra = {}) {
  return {
    level,
    status,
    doneUnits: 0,
    failedUnits: 0,
    totalUnits: 0,
    errorCode: null,
    requestedAt: null,
    finishedAt: null,
    ...extra,
  }
}

/** statuses: { SENIOR: ['RUNNING', { doneUnits: 3, totalUnits: 12 }] } 처럼 수준별 상태를 덮어쓴다. */
export function levelsResponse({ original = 'JUNIOR', canRequest = true, statuses = {} } = {}) {
  return {
    originalLevel: original,
    canRequest,
    levels: LEVEL_ORDER.map((level) => {
      if (level === original) return levelEntry(level, 'ORIGINAL')
      const [status, extra] = statuses[level] ?? ['NONE', {}]
      return levelEntry(level, status, extra)
    }),
  }
}

export function explanationsResponse(
  level,
  { status = 'DONE', files = [], flows = [], overview } = {},
) {
  return {
    level,
    status,
    overview:
      overview === undefined
        ? {
            summary: { text: `${level} 개요 요약` },
            layers: [{ layer: 'service', role: `${level} 서비스 역할` }],
            readingOrder: [],
          }
        : overview,
    files,
    flows,
  }
}

export function fileExplanation(fileId, level, extra = {}) {
  return {
    fileId,
    path: `src/File${fileId}.java`,
    layer: 'service',
    role: `${level} 역할`,
    summary: { text: `${level} 파일 ${fileId} 요약` },
    whyThisWay: null,
    commonMisconception: null,
    ...extra,
  }
}

/** 탭 테스트용: store에 수준 목록·설명을 넣고 그 수준을 보게 한다 (api는 vi.mock한 '@/api/analysisExplanations'). */
export async function showLevel(api, store, { id = 42, level = 'SENIOR', levels, explanations }) {
  api.fetchLevels.mockResolvedValue(levels)
  api.fetchExplanations.mockResolvedValue(explanations)
  await store.open(id)
  store.setCurrent(level)
}
