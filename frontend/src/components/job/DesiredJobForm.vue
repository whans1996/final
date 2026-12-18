<script setup>
// SC-19 내 정보 "희망 직무" (WP-8 AC21). 6개 직무 + "정하지 않음"을 라디오 행(JobPicker)으로 고르고 저장하면
// PATCH /api/users/me에 desiredJob만 보낸다 (정하지 않음은 ""로 지운다). 정보 수정 폼과 따로 저장하므로 다른 필드 저장 동작은 그대로다.
// 직무 목록(GET /api/jobs)은 이 절에서 따로 불러오고, 실패하면 이 절에만 에러와 다시 시도를 보인다
import { computed, ref, watch } from 'vue'
import { fetchJobs } from '@/api/jobs'
import { updateMe } from '@/api/users'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'
import RowList from '@/components/common/RowList.vue'
import JobPicker from '@/components/job/JobPicker.vue'

const props = defineProps({
  /** 지금 저장된 희망 직무 코드 (없으면 null) */
  desiredJob: { type: String, default: null },
  /** AU-1 AC62: 설정 화면의 저장 버튼 하나로 저장하면 이 절의 버튼은 숨긴다 */
  embedded: { type: Boolean, default: false },
})

const emit = defineEmits(['saved'])

const jobs = ref([])
const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchJobs()
    if (!request.isCurrent()) return
    jobs.value = result ?? []
  } catch (e) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}
load()

const selected = ref(props.desiredJob)
watch(
  () => props.desiredJob,
  (value) => (selected.value = value),
)

const saving = ref(false)
const saved = ref(false)
const saveError = ref('')

/** 저장한다. 성공하면 true (AU-1 AC62: 설정 화면의 저장 버튼 하나가 성공 여부를 본다) */
async function onSave() {
  if (saving.value) return false
  saving.value = true
  saved.value = false
  saveError.value = ''
  try {
    const me = await updateMe({ desiredJob: selected.value ?? '' })
    saved.value = true
    emit('saved', me)
    return true
  } catch (e) {
    saveError.value = errorMessage(e)
    return false
  } finally {
    saving.value = false
  }
}

// AU-1 AC62: 설정 화면이 바뀐 절만 저장하도록 바뀜 여부와 저장 함수를 내보낸다
const dirty = computed(() => (selected.value ?? null) !== (props.desiredJob ?? null))
defineExpose({ dirty, save: onSave })
</script>

<template>
  <form
    class="flex scroll-mt-20 flex-col gap-[18px] rounded-md border border-border bg-surface px-5 py-6 shadow-1 sm:px-8 sm:py-7"
    data-form="desired-job"
    novalidate
    @submit.prevent="onSave"
  >
    <h2 class="m-0 text-lg">희망 직무</h2>
    <p class="m-0 text-sm text-text-muted">
      고른 직무의 능력단위 지도가 대시보드에 보이고, 분석에서 그 직무와 이어지는 곳을 표시해요.
    </p>
    <p v-if="saveError" class="m-0 text-danger" role="alert" data-error="desired-job">
      {{ saveError }}
    </p>
    <RowList v-if="loading || loadError" :loading="loading" :error="loadError" @retry="load" />
    <fieldset v-else class="m-0 border-0 p-0">
      <legend class="sr-only">희망 직무</legend>
      <JobPicker v-model="selected" :jobs="jobs" :disabled="saving" />
    </fieldset>
    <p v-if="saved" class="m-0 text-success" role="status" data-message="desired-job-saved">
      저장했어요.
    </p>
    <BaseButton
      v-if="!embedded"
      type="submit"
      variant="secondary"
      class="self-start"
      :disabled="loading || !!loadError"
      :loading="saving"
      loading-label="저장 중…"
      data-action="save-desired-job"
    >
      희망 직무 저장
    </BaseButton>
  </form>
</template>
