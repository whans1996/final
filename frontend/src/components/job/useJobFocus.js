// SC-07 분석 워크스페이스의 직무 강조 (WP-8 AC24). 완료된 분석 id가 생기면 GET /api/analyses/{id}/job-focus를 한 번 부르고,
// "직무로 보기"로 고르면 ?job=으로 다시 부른다. 개요 한 줄(JobFocusNote)과 개념·파일 탭의 "내 직무" 배지가 같은 응답을 쓴다.
// 실패해도 다른 탭은 그대로다 (에러는 이 상태에만 둔다). 6개 직무 목록은 job이 null일 때(선택이 필요할 때)만 불러온다.
import { computed, ref, watch } from 'vue'
import { fetchJobFocus, fetchJobs } from '@/api/jobs'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'

/**
 * @param {() => number|null} analysisId 완료된 분석 id (아직 아니면 null)
 */
export function useJobFocus(analysisId) {
  const focus = ref(null)
  const error = ref('')
  const selectedJob = ref(null)
  const jobs = ref([])
  const latest = useLatestRequest()

  async function loadJobs() {
    if (jobs.value.length > 0) return
    try {
      jobs.value = (await fetchJobs()) ?? []
    } catch {
      jobs.value = [] // 선택만 숨긴다
    }
  }

  async function load() {
    const id = analysisId()
    if (id == null) return
    const request = latest.begin()
    error.value = ''
    try {
      const result = await fetchJobFocus(id, selectedJob.value ?? undefined, {
        signal: request.signal,
      })
      if (!request.isCurrent()) return
      focus.value = result ?? null
      if (!focus.value?.job || selectedJob.value) loadJobs()
    } catch (e) {
      if (!request.isCurrent()) return
      focus.value = null
      error.value = errorMessage(e)
    }
  }

  function selectJob(code) {
    if (!code) return
    selectedJob.value = code
    load()
  }

  watch(
    analysisId,
    (id, previous) => {
      if (id === previous) return
      latest.invalidate()
      focus.value = null
      error.value = ''
      selectedJob.value = null
      if (id != null) load()
    },
    { immediate: true },
  )

  const conceptIds = computed(() =>
    focus.value?.job ? (focus.value.concepts ?? []).map((c) => c.conceptId) : [],
  )
  const fileIds = computed(() =>
    focus.value?.job ? (focus.value.files ?? []).map((f) => f.fileId) : [],
  )

  return { focus, error, selectedJob, jobs, load, selectJob, conceptIds, fileIds }
}
