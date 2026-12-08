<script setup>
// SC-07 파일 탭 "분석에서 고르지 않은 파일" (F-28b AC11). 접힌 채로 두고 처음 펼칠 때 한 번 선별 밖 목록을 불러온다.
// 경로로 찾기(대소문자 무시 부분 일치), 레이어별 묶음, 설명이 있는 파일엔 "설명 있음" 배지. 누르면 부모에 select를 알린다.
// 요청 설명이 끝나면 부모가 updateItem(file)으로 항목의 역할·설명 여부를 고친다.
// WP-5 AC30: 주인(mine)에게 항목마다 "분석에 넣기"를 보인다. 넣으면 목록에서 빼고 included(바뀐 파일)를 알린다.
// 거절(30개 409 ANALYSIS_025·하루 한도 429 ANALYSIS_011·비상 스위치 503 LLM_001)은 서버 문구를 보인다.
import { computed, ref, useId, watch } from 'vue'
import { fetchAnalysisFiles, updateFileSelected } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { groupByLayer } from '@/utils/layers'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 선별 밖 파일 수 (상세의 indexedFileCount - fileCount) */
  count: { type: Number, required: true },
  selectedFileId: { type: Number, default: null },
  /** 내 분석 (분석에 넣기, WP-5 AC30) */
  mine: { type: Boolean, default: false },
})

const emit = defineEmits(['select', 'included'])

const includingId = ref(null)
const includeError = ref('')

async function include(item) {
  if (includingId.value != null) return
  includingId.value = item.id
  includeError.value = ''
  try {
    const updated = await updateFileSelected(props.analysisId, item.id, true)
    files.value = (files.value ?? []).filter((f) => f.id !== item.id)
    emit('included', updated)
  } catch (e) {
    includeError.value = errorMessage(e)
  } finally {
    includingId.value = null
  }
}

const open = ref(false)
const files = ref(null)
const loading = ref(false)
const error = ref('')
const query = ref('')
const panelId = useId()
const latest = useLatestRequest()

const filtered = computed(() => {
  const q = query.value.trim().toLowerCase()
  const list = files.value ?? []
  return q ? list.filter((f) => f.path.toLowerCase().includes(q)) : list
})
const groups = computed(() => groupByLayer(filtered.value))

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchAnalysisFiles(props.analysisId, { selected: false })
    if (request.isCurrent()) files.value = result
  } catch (e) {
    if (request.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function toggle() {
  open.value = !open.value
  if (open.value && files.value === null && !loading.value) load()
}

/** 요청 설명이 끝난 파일을 목록에 반영한다 (AC13). 목록에 없으면 아무것도 하지 않는다. */
function updateItem(file) {
  const index = files.value?.findIndex((f) => f.id === file.id) ?? -1
  if (index === -1) return
  files.value[index] = {
    ...files.value[index],
    role: file.role,
    summary: file.summary,
    explainStatus: file.explainStatus,
  }
}

watch(
  () => props.analysisId,
  () => {
    latest.invalidate()
    open.value = false
    files.value = null
    loading.value = false
    error.value = ''
    query.value = ''
    includeError.value = ''
  },
)

defineExpose({ updateItem })
</script>

<template>
  <section class="flex flex-col gap-2 border-t border-border pt-3" data-section="unselected-files">
    <button
      type="button"
      class="flex cursor-pointer items-center justify-between gap-2 rounded-sm border-0 bg-transparent px-0 py-1 text-left text-sm font-semibold text-text-muted hover:text-text"
      :aria-expanded="open ? 'true' : 'false'"
      :aria-controls="panelId"
      data-action="toggle-unselected"
      @click="toggle"
    >
      <span>분석에서 고르지 않은 파일 {{ count }}개</span>
      <span aria-hidden="true">{{ open ? '접기' : '펼치기' }}</span>
    </button>
    <div v-show="open" :id="panelId" class="flex flex-col gap-3">
      <p class="m-0 text-xs text-text-muted">
        중요도가 낮아 분석 때 설명하지 않은 파일이에요. 코드를 보고, 내 분석이면 AI 설명을 따로 받을
        수 있어요.
      </p>
      <p v-if="loading" class="text-text-muted">목록을 불러오는 중…</p>
      <div v-else-if="error" class="flex flex-col items-start gap-2">
        <p class="text-danger" role="alert">{{ error }}</p>
        <BaseButton variant="secondary" size="sm" data-action="retry-unselected" @click="load">
          다시 시도
        </BaseButton>
      </div>
      <template v-else-if="files">
        <p v-if="!files.length" class="text-text-muted">고르지 않은 파일이 없습니다.</p>
        <template v-else>
          <input
            v-model="query"
            type="search"
            class="w-full min-w-0 rounded-sm border border-border bg-surface px-3 py-1.5 text-sm text-text"
            placeholder="경로로 찾기"
            aria-label="고르지 않은 파일 경로로 찾기"
            data-input="unselected-query"
          />
          <p v-if="!filtered.length" class="text-sm text-text-muted">맞는 파일이 없습니다.</p>
          <p v-if="includeError" class="m-0 text-sm text-danger" role="alert" data-error="include">
            {{ includeError }}
          </p>
          <section v-for="group in groups" :key="group.layer" :data-unselected-layer="group.layer">
            <h4 class="mb-1 text-sm text-text-muted">{{ group.label }}</h4>
            <ul class="flex list-none flex-col gap-1 ps-0">
              <li v-for="item in group.items" :key="item.id" class="flex items-start gap-2">
                <button
                  type="button"
                  class="flex min-w-0 flex-1 cursor-pointer flex-col rounded-sm border px-3 py-2 text-left hover:border-border hover:bg-bg"
                  :class="
                    item.id === selectedFileId
                      ? 'border-primary bg-primary-soft'
                      : 'border-transparent bg-transparent'
                  "
                  :data-file-id="item.id"
                  :aria-current="item.id === selectedFileId ? 'true' : undefined"
                  @click="emit('select', item.id)"
                >
                  <FilePath class="text-sm wrap-anywhere" :path="item.path" />
                  <span class="flex flex-wrap items-center gap-2">
                    <span v-if="item.role" class="text-sm text-text-muted">{{ item.role }}</span>
                    <span
                      v-if="item.summary"
                      class="rounded-full bg-success-soft px-2 text-xs font-semibold text-success"
                      data-badge="explained"
                    >
                      설명 있음
                    </span>
                  </span>
                </button>
                <BaseButton
                  v-if="mine"
                  variant="secondary"
                  size="sm"
                  class="mt-1 flex-none"
                  :loading="includingId === item.id"
                  loading-label="넣는 중…"
                  :disabled="includingId != null && includingId !== item.id"
                  :data-include-file="item.id"
                  :aria-label="`${item.path} 분석에 넣기`"
                  @click="include(item)"
                >
                  분석에 넣기
                </BaseButton>
              </li>
            </ul>
          </section>
        </template>
      </template>
    </div>
  </section>
</template>
