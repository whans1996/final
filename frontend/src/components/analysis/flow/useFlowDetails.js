// 흐름 목록에는 지나는 파일이 없어, 지도에 그릴 흐름(limit개)만 상세를 함께 받는다 (UX-17 노선도).
// 하나를 못 받으면 그 흐름만 빠지고, "왜?"를 아직 안 연 단계 수(unknown)는 이 브라우저 기록으로 센다.
import { ref, watch } from 'vue'
import { fetchFlowUnit } from '@/api/analyses'
import { useAuthStore } from '@/stores/auth'
import { readWhyOpened } from '@/utils/whyOpened'

export function useFlowDetails(analysisId, units, limit = 6) {
  const auth = useAuthStore()
  const flows = ref([])
  const loading = ref(false)
  let run = 0
  watch(
    () => [
      analysisId(),
      units()
        .slice(0, limit)
        .map((u) => `${u.id}:${u.nextStage}:${u.status ?? ''}`)
        .join(),
    ],
    async ([id]) => {
      const mine = ++run
      const list = units()
        .slice(0, limit)
        .filter((u) => u.status !== 'PENDING' && u.status !== 'FAILED')
      loading.value = true
      const details = await Promise.all(list.map((u) => fetchFlowUnit(id, u.id).catch(() => null)))
      if (mine !== run) return
      loading.value = false
      flows.value = list.flatMap((unit, i) => {
        const steps = details[i]?.steps ?? []
        if (!steps.length) return []
        const opened = readWhyOpened(auth.user?.id, id, unit.id)
        const known = unit.progress?.checked === true
        return [
          {
            unit,
            steps: steps.map((s) => ({
              ...s,
              puzzled: !known && Boolean(s.why) && !opened.has(s.order),
            })),
          },
        ]
      })
    },
    { immediate: true },
  )
  return { flows, loading }
}
