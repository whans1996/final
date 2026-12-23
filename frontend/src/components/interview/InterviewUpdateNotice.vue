<script setup>
// 새 버전 분석의 면접 질문 갱신 안내 (I-2 AC17, I-1b가 미룬 것). 선택한 분석의 면접 질문이 NONE이고, 같은 수준의
// DONE 분석 중 선택한 버전보다 번호가 작은 가장 최근 버전(같은 버전이면 가장 나중에 요청한 것)의 질문이 DONE이면 보인다
// (P-1b 기준 분석 규칙과 같다). 비교 대상 하나만 GET /interview로 다시 확인한다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchInterview } from '@/api/interviews'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { doneAnalyses } from '@/utils/interviewFormat'

const props = defineProps({
  project: { type: Object, required: true },
  selectedId: { type: Number, required: true },
  // 선택한 분석의 면접 질문 상태 (InterviewTab이 알려 준다). 모르면 null
  selectedStatus: { type: String, default: null },
})

const route = useRoute()
const previousDone = ref(false)

const selected = computed(() => doneAnalyses(props.project).find((a) => a.id === props.selectedId))

/** 같은 수준, 더 작은 버전 번호 중 가장 큰 것 (doneAnalyses가 버전 내림차순·최근 요청 순으로 정렬해 둔다). */
const previous = computed(() => {
  const current = selected.value
  if (current?.versionNumber == null) return null
  return (
    doneAnalyses(props.project).find(
      (a) =>
        a.level === current.level &&
        a.versionNumber != null &&
        a.versionNumber < current.versionNumber,
    ) ?? null
  )
})

const latest = useLatestRequest()

async function check(target) {
  const request = latest.begin()
  previousDone.value = false
  if (!target) return
  try {
    const result = await fetchInterview(target.id, { signal: request.signal })
    if (request.isCurrent()) previousDone.value = result.status === 'DONE'
  } catch {
    // 안내를 보이지 않을 뿐이다
  }
}

watch(
  () => (props.selectedStatus === 'NONE' ? previous.value : null),
  (target) => check(target),
  { immediate: true },
)

const visible = computed(
  () => props.selectedStatus === 'NONE' && previous.value != null && previousDone.value,
)
</script>

<template>
  <div
    v-if="visible"
    class="flex flex-col items-start gap-2 rounded-sm bg-info-soft px-5 py-4 sm:flex-row sm:items-center sm:justify-between"
    role="status"
    data-notice="interview-update"
  >
    <p class="m-0 text-[15px]">
      v{{ selected.versionNumber }} 분석에는 아직 면접 질문이 없어요. 만들면 이번 버전에서 바뀐
      파일을 묻는 질문이 함께 들어가요.
    </p>
    <RouterLink
      :to="{ query: { ...route.query, analysisId: String(previous.id) } }"
      class="inline-flex min-h-11 shrink-0 items-center font-semibold"
      data-action="previous-questions"
      >v{{ previous.versionNumber }} 질문 보기</RouterLink
    >
  </div>
</template>
