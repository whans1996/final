<script setup>
// FR-1d AC46·AC47 지도 방 "이 코드로 단원 만들기". 파일 보기에서 지금 고른 파일을 "단원에 담기"로 1~5개 모아
// POST /api/analyses/{id}/flow-units/custom { fileIds }로 선택 단원(출처 CUSTOM)을 만든다 → created({ unitId, status }).
// 담은 파일은 분석별 sessionStorage에 두어 방을 옮겨 다녀와도 남는다. 하루 3개를 넘기면(429 ANALYSIS_038) 서버 문구를 보인다.
import { computed, onMounted, ref, watch } from 'vue'
import { createCustomFlowUnit, fetchAnalysisFiles } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'

const MAX = 5

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 지금 파일 보기에서 고른 파일 (없으면 null) */
  fileId: { type: Number, default: null },
})
const emit = defineEmits(['created'])

const storageKey = computed(() => `vn.customUnit.${props.analysisId}`)

function readPicks() {
  try {
    const raw = JSON.parse(sessionStorage.getItem(storageKey.value) ?? '[]')
    return Array.isArray(raw) ? raw.filter((id) => Number.isInteger(id)).slice(0, MAX) : []
  } catch {
    return []
  }
}

const picks = ref(readPicks())
watch(
  picks,
  (ids) => {
    try {
      if (ids.length) sessionStorage.setItem(storageKey.value, JSON.stringify(ids))
      else sessionStorage.removeItem(storageKey.value)
    } catch {
      // 저장소를 못 쓰면 이 화면에서만
    }
  },
  { deep: true },
)

// 담은 파일 이름 (파일 목록을 한 번 받아 id → 경로)
const paths = ref({})
onMounted(async () => {
  try {
    // 선별 밖 파일(F-28b)도 파일 보기에서 열 수 있어 함께 받는다
    const [picked, others] = await Promise.all([
      fetchAnalysisFiles(props.analysisId),
      fetchAnalysisFiles(props.analysisId, { selected: false }).catch(() => []),
    ])
    paths.value = Object.fromEntries(
      [...(others ?? []), ...(picked ?? [])].map((f) => [f.id, f.path]),
    )
  } catch {
    // 이름을 못 받아도 담기·만들기는 된다
  }
})
function nameOf(id) {
  const path = paths.value[id]
  if (!path) return `파일 #${id}`
  return path.split('/').at(-1)
}

const full = computed(() => picks.value.length >= MAX)
const canAdd = computed(
  () => props.fileId != null && !picks.value.includes(props.fileId) && !full.value,
)

function add() {
  if (canAdd.value) picks.value = [...picks.value, props.fileId]
  error.value = ''
}
function remove(id) {
  picks.value = picks.value.filter((p) => p !== id)
}

const creating = ref(false)
const error = ref('')
async function create() {
  if (creating.value || picks.value.length === 0) return
  creating.value = true
  error.value = ''
  try {
    const result = await createCustomFlowUnit(props.analysisId, { fileIds: [...picks.value] })
    picks.value = []
    emit('created', result)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    creating.value = false
  }
}
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-2 rounded-md border border-border bg-surface px-4 py-3"
    data-section="custom-unit"
    aria-labelledby="custom-unit-title"
  >
    <div class="flex flex-wrap items-center gap-2">
      <h3 id="custom-unit-title" class="m-0 text-base">이 코드로 단원 만들기</h3>
      <span class="text-sm text-text-muted">파일을 1~5개 담으면 배우기 방에 내 단원이 생겨요</span>
    </div>
    <ul class="m-0 flex list-none flex-wrap gap-2 p-0" data-role="custom-picks">
      <li
        v-for="id in picks"
        :key="id"
        class="inline-flex items-center gap-1 rounded-full border border-border bg-surface-2 py-0.5 ps-3 pe-1 font-mono text-xs"
        :title="paths[id]"
      >
        {{ nameOf(id) }}
        <button
          type="button"
          class="grid size-6 place-items-center rounded-full text-text-muted hover:bg-border"
          :aria-label="`${nameOf(id)} 빼기`"
          data-action="custom-remove"
          :data-file="id"
          @click="remove(id)"
        >
          ×
        </button>
      </li>
    </ul>
    <div class="flex flex-wrap items-center gap-3">
      <BaseButton v-if="canAdd" variant="secondary" size="sm" data-action="custom-add" @click="add">
        지금 파일 담기
      </BaseButton>
      <p v-else-if="full" class="m-0 text-sm text-text-muted" data-message="custom-full">
        한 단원에 파일은 {{ MAX }}개까지 담을 수 있어요.
      </p>
      <BaseButton
        size="sm"
        :disabled="picks.length === 0"
        :loading="creating"
        loading-label="만드는 중…"
        data-action="custom-create"
        @click="create"
      >
        이 코드로 단원 만들기 ({{ picks.length }}/{{ MAX }})
      </BaseButton>
    </div>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
  </section>
</template>
