// WP-6 설명 문단 키 (docs/specs/WP-6-level-explain.md 1.3절): (targetType, targetId, field).
// FLOW 단계 설명은 field `steps.{i}`(0부터). explanations 응답 하나에서 문단을 찾고 바꾼다.

/** "틀렸어요" 이유 (C5 AC20) */
export const REPORT_REASONS = [
  { value: 'CODE_MISMATCH', label: '코드와 달라요' },
  { value: 'HARD_TO_UNDERSTAND', label: '이해가 안 돼요' },
  { value: 'LEVEL_MISMATCH', label: '수준이 안 맞아요' },
]

export function stepField(index) {
  return `steps.${index}`
}

function stepIndex(field) {
  const match = /^steps\.(\d+)$/.exec(field)
  return match ? Number(match[1]) : null
}

/** 응답(data)에서 문단 객체를 찾는다. 없으면 null. */
export function findParagraph(data, { targetType, targetId, field }) {
  if (!data) return null
  if (targetType === 'OVERVIEW')
    return field === 'summary' ? (data.overview?.summary ?? null) : null
  if (targetType === 'FILE') {
    return data.files?.find((f) => f.fileId === targetId)?.[field] ?? null
  }
  if (targetType === 'FLOW') {
    const flow = data.flows?.find((f) => f.flowId === targetId)
    if (!flow) return null
    if (field === 'summary') return flow.summary ?? null
    const i = stepIndex(field)
    return i == null ? null : (flow.steps?.[i]?.description ?? null)
  }
  return null
}

/** 문단 하나를 바꾼 새 응답. 그 문단이 없으면 그대로 돌려준다. */
export function replaceParagraph(data, { targetType, targetId, field }, paragraph) {
  if (!data) return data
  if (targetType === 'OVERVIEW' && data.overview && field === 'summary') {
    return { ...data, overview: { ...data.overview, summary: paragraph } }
  }
  if (targetType === 'FILE') {
    return {
      ...data,
      files: data.files.map((f) => (f.fileId === targetId ? { ...f, [field]: paragraph } : f)),
    }
  }
  if (targetType === 'FLOW') {
    const i = stepIndex(field)
    return {
      ...data,
      flows: data.flows.map((flow) => {
        if (flow.flowId !== targetId) return flow
        if (field === 'summary') return { ...flow, summary: paragraph }
        return {
          ...flow,
          steps: flow.steps.map((s, n) => (n === i ? { ...s, description: paragraph } : s)),
        }
      }),
    }
  }
  return data
}
