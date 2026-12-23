// UX-17 AC34 따라가는 도움말의 상태. 헤더의 도움말 단추·내 메뉴·첫 방문(CoachHost)이 start()를 부르고 GuideTour가 그린다.
// 새로고침해도 이어지게 이 탭(sessionStorage)에 지금 단계와 보여 주던 분석을 둔다.
import { computed, ref } from 'vue'
import { fetchFlowUnits } from '@/api/analyses'
import { fetchSamples } from '@/api/samples'
import { fetchInterviewReadiness } from '@/api/users'
import { readChosenProject } from '@/utils/chosenProject'
import { useAuthStore } from '@/stores/auth'
import { CORE_KEYS, GUIDED_KEYS } from './coachMarks'
import { guideSteps } from './guideSteps'
import { useCoachMarks } from './useCoachMarks'

const KEY = 'vibenote.guide'
const tour = ref(null) // { owner, index, ctx } | null
const preparing = ref(false)
let attempt = 0

function persist() {
  try {
    if (tour.value) sessionStorage.setItem(KEY, JSON.stringify(tour.value))
    else sessionStorage.removeItem(KEY)
  } catch {
    // 저장소를 못 쓰면 새로고침 때 이어지지 않을 뿐이다
  }
}

const firstUnit = async (analysisId) =>
  (await fetchFlowUnits(analysisId))?.units?.find((u) => u.stepCount > 0)?.id ?? null

/** 보여 줄 분석: 고른(없으면 가장 최근) 내 분석, 없으면 공개 샘플. 하나도 없거나 못 부르면 분석 없는 단계만 보인다 */
async function findExample(auth) {
  if (auth.isLoggedIn) {
    try {
      const rows = (await fetchInterviewReadiness({ limit: 10 })).projects.filter(
        (p) => p.analysisStatus === 'DONE' && p.analysisId != null,
      )
      const chosen = readChosenProject(auth.user?.id)?.projectId
      const row = rows.find((p) => p.projectId === chosen) ?? rows[0]
      if (row) {
        const unitId = await firstUnit(row.analysisId)
        if (unitId != null) return { own: true, analysisId: row.analysisId, unitId }
      }
    } catch {
      // 샘플로 보여 준다
    }
  }
  try {
    const analysisId = (await fetchSamples())[0]?.analysisId ?? null
    if (analysisId != null)
      return { own: false, analysisId, unitId: await firstUnit(analysisId).catch(() => null) }
  } catch {
    // 분석 없이 보여 준다
  }
  return { own: false, analysisId: null, unitId: null }
}

/** 테스트용 */
export function resetGuideTour() {
  tour.value = null
  preparing.value = false
  attempt += 1
}

export function useGuideTour() {
  const auth = useAuthStore()
  const coach = useCoachMarks()
  const owner = () => auth.user?.id ?? 0
  const steps = computed(() => (tour.value ? guideSteps(tour.value.ctx) : []))
  const index = computed(() =>
    Math.min(tour.value?.index ?? 0, Math.max(0, steps.value.length - 1)),
  )
  const step = computed(() => steps.value[index.value] ?? null)

  async function start() {
    const id = ++attempt
    preparing.value = true
    const who = owner()
    // 처음 한 번만 저절로 뜨게 시작할 때 남긴다. 저장을 기다리지 않는다
    if (auth.isLoggedIn) coach.markSeen([...CORE_KEYS, ...GUIDED_KEYS])
    const example = await findExample(auth)
    if (id !== attempt) return
    preparing.value = false
    // 준비하는 사이 로그인·로그아웃으로 사람이 바뀌었다
    if (who !== owner()) return
    tour.value = { owner: who, index: 0, ctx: { member: auth.isLoggedIn, ...example } }
    if (!steps.value.length) tour.value = null
    persist()
  }

  /** 새로고침 뒤 이어 가기. 다른 회원이 남긴 것이면 버린다. 이어 갈 것이 있었으면 true */
  function restore() {
    if (tour.value) return false
    try {
      const saved = JSON.parse(sessionStorage.getItem(KEY))
      if (saved?.owner === owner() && saved.ctx && Number.isInteger(saved.index)) {
        tour.value = saved
        return true
      }
      sessionStorage.removeItem(KEY)
    } catch {
      // 없는 것으로 본다
    }
    return false
  }

  function go(to) {
    if (!tour.value) return
    if (to >= steps.value.length) return finish()
    tour.value = { ...tour.value, index: Math.max(0, to) }
    persist()
  }

  function finish() {
    attempt += 1
    preparing.value = false
    tour.value = null
    persist()
  }

  return {
    tour,
    preparing,
    steps,
    index,
    step,
    owner,
    start,
    restore,
    next: () => go(index.value + 1),
    prev: () => go(index.value - 1),
    finish,
  }
}
