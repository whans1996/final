<script setup>
// SC-29 담당 폴더 고르기 (T-1a AC14). 내 기준 분석의 파일 경로에서 뽑은 폴더 트리를 체크 목록으로 보여 준다.
// 상위 폴더를 고르면 그 아래 폴더는 "상위 폴더에 포함"으로 비활성이고, 저장할 때도 보내지 않는다.
import { computed, ref, watch } from 'vue'
import { fetchAnalysisFiles } from '@/api/analyses'
import { MAX_OWNED_PATHS, updateMyOwnership } from '@/api/teams'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { buildFolderTree, isCovered } from '@/utils/folderTree'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  teamId: { type: Number, required: true },
  projectId: { type: Number, required: true },
  analysisId: { type: Number, required: true },
  paths: { type: Array, default: () => [] },
})

const emit = defineEmits(['saved', 'cancel'])

const folders = ref([])
const loading = ref(true)
const loadError = ref('')
const selected = ref([...props.paths])
const saving = ref(false)
const saveError = ref('')

// 겹친 선택(상위 폴더가 이미 골라진 하위 폴더)은 보내지 않는다
// 지금 담당 폴더 중 이 분석의 폴더 트리에 없는 것 (기준 분석이 바뀐 경우). 따로 보여 풀 수 있게 한다
const missing = computed(() =>
  loading.value ? [] : props.paths.filter((p) => !folders.value.some((f) => f.path === p)),
)
const effective = computed(() => selected.value.filter((p) => !isCovered(p, selected.value)))
const tooMany = computed(() => effective.value.length > MAX_OWNED_PATHS)

const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const files = await fetchAnalysisFiles(props.analysisId)
    if (!request.isCurrent()) return
    folders.value = buildFolderTree(files.map((f) => f.path))
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(() => props.analysisId, load, { immediate: true })

async function save() {
  if (tooMany.value || saving.value) return
  saving.value = true
  saveError.value = ''
  try {
    const result = await updateMyOwnership(props.teamId, props.projectId, effective.value)
    emit('saved', result.paths)
  } catch (error) {
    const details = errorCode(error) === 'COMMON_400' ? errorDetails(error) : {}
    saveError.value = details.paths || errorMessage(error)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div
    class="flex flex-col gap-3 motion-drop rounded-md bg-surface-2 p-5"
    data-role="ownership-picker"
  >
    <AsyncState
      :loading="loading"
      :error="loadError"
      :empty="folders.length === 0"
      empty-message="고를 수 있는 폴더가 없어요. 저장소 바로 아래 파일만 분석했어요."
      @retry="load"
    >
      <ul class="m-0 flex max-h-80 list-none flex-col gap-1 overflow-y-auto ps-0">
        <li
          v-for="folder in folders"
          :key="folder.path"
          :style="{ paddingInlineStart: `${folder.depth * 1.25}rem` }"
          :data-folder="folder.path"
        >
          <label class="flex min-h-11 cursor-pointer items-center gap-2 text-sm">
            <input
              v-model="selected"
              type="checkbox"
              class="size-5 accent-primary"
              :value="folder.path"
              :disabled="isCovered(folder.path, selected)"
            />
            <span class="font-semibold wrap-anywhere">{{ folder.name }}/</span>
            <span class="text-text-muted">파일 {{ folder.fileCount }}개</span>
            <span
              v-if="isCovered(folder.path, selected)"
              class="text-xs text-text-muted"
              data-role="covered"
              >상위 폴더에 포함</span
            >
          </label>
        </li>
      </ul>
    </AsyncState>

    <ul
      v-if="missing.length > 0"
      class="m-0 flex list-none flex-col gap-1 ps-0"
      data-role="missing-folders"
    >
      <li v-for="path in missing" :key="path" :data-folder="path">
        <label class="flex min-h-11 cursor-pointer items-center gap-2 text-sm">
          <input v-model="selected" type="checkbox" :value="path" />
          <span class="font-semibold wrap-anywhere">{{ path }}/</span>
          <span class="text-xs text-text-muted">이 분석에 없는 폴더</span>
        </label>
      </li>
    </ul>

    <p v-if="tooMany" class="text-sm text-danger" data-error="too-many">
      최대 {{ MAX_OWNED_PATHS }}개까지 고를 수 있어요.
    </p>
    <p v-if="saveError" class="text-sm text-danger" role="alert" data-error="save-ownership">
      {{ saveError }}
    </p>
    <div class="flex flex-wrap justify-end gap-2">
      <BaseButton variant="secondary" data-action="cancel-ownership" @click="emit('cancel')">
        취소
      </BaseButton>
      <BaseButton
        data-action="save-ownership"
        :disabled="tooMany || loading"
        :loading="saving"
        @click="save"
      >
        저장
      </BaseButton>
    </div>
  </div>
</template>
