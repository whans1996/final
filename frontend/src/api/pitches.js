import http from './http'

// 프로젝트 소개 자료 (I-2, docs/specs/I-2-project-pitch.md 3절). 생성은 비동기라 PENDING이면 다시 불러 확인한다.
// 모두 내 분석만: 없거나 남의·삭제된 분석이면 404 ANALYSIS_404.

/**
 * @typedef {{ fileId: number, path: string, startLine: number, endLine: number }} Evidence
 * @typedef {{ name: string, role: string, alternatives: string[], tradeoff: string, evidence: Evidence[], concepts: { id: number, name: string }[] }} TechChoice
 * @typedef {{ shortScript: string, longScript: string, techChoices: TechChoice[] }} PitchContent
 * @typedef {{ analysisId: number, status: 'NONE'|'PENDING'|'DONE'|'FAILED', errorCode: string|null, errorMessage: string|null, regenerationsLeft: number, generatedAt: string|null, content: PitchContent|null }} Pitch
 */

/**
 * 분석 하나의 소개 자료. 요청한 적이 없으면 status NONE, DONE이 아니면 content가 null.
 * @param {number} analysisId
 * @param {{ signal?: AbortSignal }} [options]
 * @returns {Promise<Pitch>}
 */
export function fetchPitch(analysisId, { signal } = {}) {
  return http.get(`/analyses/${analysisId}/pitch`, { signal }).then((res) => res.data)
}

/**
 * 처음 만들기·FAILED 다시 시도·DONE 다시 만들기를 요청한다. 202로 PENDING 응답을 준다.
 * 409 PITCH_409(분석 미완료·이미 만드는 중), 429 PITCH_429(다시 만들기 횟수 소진).
 * @param {number} analysisId
 * @returns {Promise<Pitch>}
 */
export function requestPitch(analysisId) {
  return http.post(`/analyses/${analysisId}/pitch`).then((res) => res.data)
}

const DEFAULT_FILENAME = 'portfolio.md'

/**
 * `Content-Disposition`의 파일 이름. `filename*=UTF-8''…`를 먼저, 없으면 `filename="…"`. 둘 다 없으면 null.
 * @param {string|undefined|null} header
 */
export function filenameFromDisposition(header) {
  if (!header) return null
  const encoded = /filename\*\s*=\s*UTF-8''([^;]+)/i.exec(header)
  if (encoded) {
    try {
      return decodeURIComponent(encoded[1].trim())
    } catch {
      // 잘못된 인코딩이면 아래 filename을 본다
    }
  }
  const plain = /filename\s*=\s*"([^"]+)"/i.exec(header) ?? /filename\s*=\s*([^;]+)/i.exec(header)
  return plain ? plain[1].trim() : null
}

/**
 * 포트폴리오 Markdown을 받는다. 409 PITCH_001(소개 자료가 DONE이 아님), 404 ANALYSIS_404.
 * blob으로 받으므로 에러 응답 본문(JSON)을 읽어 `errorMessage`가 서버 문구를 꺼낼 수 있게 바꿔 다시 던진다.
 * @param {number} analysisId
 * @returns {Promise<{ blob: Blob, filename: string }>}
 */
export async function downloadPortfolio(analysisId) {
  try {
    const res = await http.get(`/analyses/${analysisId}/portfolio`, { responseType: 'blob' })
    return {
      blob: res.data,
      filename: filenameFromDisposition(res.headers?.['content-disposition']) ?? DEFAULT_FILENAME,
    }
  } catch (error) {
    const data = error?.response?.data
    if (data instanceof Blob) {
      try {
        error.response.data = JSON.parse(await data.text())
      } catch {
        // JSON이 아니면 그대로 둔다 (errorMessage가 기본 문구를 쓴다)
      }
    }
    throw error
  }
}
