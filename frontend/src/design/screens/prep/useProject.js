// 프로젝트 하나와 면접 준비에 쓸 분석 고르기 (?analysisId=, 없으면 가장 최근 완료)
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchProject } from '@/api/projects'
import { errorMessage } from '@/api/http'
import { doneAnalyses } from '@/utils/interviewFormat'

export function useProject() {
  const route = useRoute()
  const router = useRouter()
  const project = ref(null)
  const loading = ref(true)
  const error = ref('')

  const candidates = computed(() => doneAnalyses(project.value))
  const analysisId = computed(() => {
    const wanted = Number(route.query.analysisId)
    if (candidates.value.some((a) => a.id === wanted)) return wanted
    return candidates.value[0]?.id ?? null
  })
  const options = computed(() =>
    candidates.value.map((a) => ({
      id: a.id,
      label: `${project.value.name}${a.versionNumber == null ? '' : ` v${a.versionNumber}`}`,
    })),
  )

  function select(id) {
    router.replace({ query: { ...route.query, analysisId: id } })
  }

  async function load() {
    loading.value = true
    error.value = ''
    try {
      project.value = await fetchProject(route.params.id)
    } catch (e) {
      error.value = errorMessage(e)
    } finally {
      loading.value = false
    }
  }
  onMounted(load)

  return { project, loading, error, analysisId, options, select, load }
}
