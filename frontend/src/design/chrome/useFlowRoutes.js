// 분석의 학습 흐름과 각 흐름이 지나는 파일. 대시보드·프로젝트·분석 목록이 같이 쓴다.
import { ref, watch } from 'vue'
import { fetchFlowUnit, fetchFlowUnits } from '@/api/analyses'

const LIMIT = 6
export const LAYER_HEADS = ['API 입구', '업무 처리', '데이터 접근']
const LAYER_GROUPS = [
  ['controller', 'vue', 'server'],
  ['service', 'js'],
  ['mapper', 'domain', 'config', 'other'],
]

const fileName = (path) =>
  String(path ?? '')
    .split('/')
    .pop()
    .replace(/\.[^.]+$/, '')

// 세 칸에 계층별 첫 파일을 놓는다. 계층이 맞는 것이 없으면 지나는 순서대로 채운다.
function columns(steps) {
  const picked = LAYER_GROUPS.map((layers) => steps.find((s) => layers.includes(s.layer)))
  const rest = steps.filter((s) => !picked.includes(s))
  return picked.map((step) => fileName((step ?? rest.shift())?.path))
}

export async function fetchRoutes(id) {
  const list = await fetchFlowUnits(id)
  const units = (list.units ?? []).slice(0, LIMIT)
  const details = await Promise.all(units.map((u) => fetchFlowUnit(id, u.id).catch(() => null)))
  return units.map((unit, i) => {
    const detail = details[i]
    const steps = detail?.steps ?? []
    const explained = !!unit.progress?.explained
    const checks = detail?.checks?.questions ?? []
    return {
      ...unit,
      steps,
      explained,
      files: columns(steps),
      // 물음표: 아직 맞히지 못한 확인 문제
      unknown:
        explained || unit.progress?.checked
          ? 0
          : checks.filter((q) => q.lastResult !== 'CORRECT').length,
      to: `/analyses/${id}/learn/${unit.id}`,
    }
  })
}

const STAGE_NAMES = { READ: '읽기', CHECK: '확인', EXPLAIN: '직접 설명', INTERVIEW: '면접' }

// 흐름 표의 줄. 설명한 흐름은 먹, 지금 배울 흐름은 주황, 나머지는 회색
export function routeRows(flows, nowId) {
  const now = nowId ?? flows.find((f) => !f.explained)?.id
  return flows.map((f) => ({
    id: f.id,
    title: f.title,
    sub: f.oneLine || `${f.method} ${f.path}`,
    files: f.files,
    color: f.explained ? '#10262E' : f.id === now ? '#FF5C1A' : '#A9BBBE',
    state: f.explained
      ? '설명할 수 있어요'
      : `${f.progress?.read ? '이어서 ' : ''}${STAGE_NAMES[f.nextStage] ?? '읽기'}`,
    to: f.to,
  }))
}

export function useFlowRoutes(analysisId) {
  const flows = ref([])
  let turn = 0
  watch(
    analysisId,
    async (id) => {
      const mine = ++turn
      flows.value = []
      if (id == null) return
      try {
        const routes = await fetchRoutes(id)
        if (mine === turn) flows.value = routes
      } catch {
        // 흐름을 만들지 못한 분석은 표를 두지 않는다
      }
    },
    { immediate: true },
  )
  return flows
}
