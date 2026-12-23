<script setup>
// 프로젝트 합치기 확인창 (WP-11 U16 AC11). 내 다른 프로젝트를 고르고, 저장소 주소가 다르면 경고를 함께 보인다.
// 합치면 이 프로젝트의 분석·버전이 고른 프로젝트로 옮겨지고 이 프로젝트는 없어진다. 성공하면 대상 상세를 merged로 넘긴다.
import { computed, ref, watch } from 'vue'
import { fetchProjects, mergeProject } from '@/api/projects'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'

const props = defineProps({
  /** 지금 프로젝트 상세 ({ id, name, sourceUrl }) */
  project: { type: Object, required: true },
})
const open = defineModel('open', { type: Boolean, default: false })
const emit = defineEmits(['merged'])

/** 한 번에 불러오는 수 (내 프로젝트 목록 API 최대 쪽 크기). 더 있으면 다음 쪽을 이어 불러 모두 고를 수 있게 한다 */
const PAGE_SIZE = 100

const choices = ref([])
const loading = ref(false)
const targetId = ref('')
const merging = ref(false)
const error = ref('')
// 확인창을 닫거나 화면을 떠나면 늦게 온 목록은 버린다 (V-4)
const latest = useLatestRequest()

const target = computed(() => choices.value.find((p) => String(p.id) === targetId.value) ?? null)
const differentSource = computed(
  () =>
    target.value != null && (target.value.sourceUrl ?? null) !== (props.project.sourceUrl ?? null),
)

watch(open, async (isOpen) => {
  if (!isOpen) {
    latest.invalidate()
    return
  }
  const request = latest.begin()
  targetId.value = ''
  error.value = ''
  loading.value = true
  try {
    const all = []
    for (let page = 1; ; page++) {
      const res = await fetchProjects({ page, size: PAGE_SIZE }, { signal: request.signal })
      if (!request.isCurrent()) return
      all.push(...res.items)
      if (res.items.length < PAGE_SIZE || all.length >= res.total) break
    }
    choices.value = all.filter((p) => p.id !== props.project.id)
  } catch (e) {
    if (!request.isCurrent()) return
    choices.value = []
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
})

async function onConfirm() {
  if (merging.value) return
  if (!target.value) {
    // ConfirmDialog 확인 버튼은 비활성 prop이 없어, 고르지 않고 누르면 안내한다 (리뷰)
    if (!loading.value && choices.value.length > 0) error.value = '합칠 프로젝트를 고르세요.'
    return
  }
  merging.value = true
  error.value = ''
  try {
    const detail = await mergeProject(props.project.id, { targetProjectId: target.value.id })
    open.value = false
    emit('merged', detail)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    merging.value = false
  }
}
</script>

<template>
  <ConfirmDialog
    v-model:open="open"
    title="다른 프로젝트와 합치기"
    :message="`'${project.name}'의 분석과 버전을 고른 프로젝트로 옮기고 이 프로젝트는 없애요.`"
    confirm-label="합치기"
    :loading="merging"
    data-dialog="merge-project"
    @confirm="onConfirm"
  >
    <div class="flex flex-col gap-2">
      <label
        :for="choices.length > 0 && !loading ? 'merge-target' : undefined"
        class="text-sm font-semibold"
        >합칠 프로젝트</label
      >
      <p v-if="loading" class="text-sm text-text-muted">불러오는 중…</p>
      <p
        v-else-if="choices.length === 0 && !error"
        class="text-sm text-text-muted"
        data-message="no-choice"
      >
        합칠 수 있는 다른 프로젝트가 없어요.
      </p>
      <select
        v-else-if="choices.length > 0"
        id="merge-target"
        v-model="targetId"
        name="targetProjectId"
        class="rounded-sm border-2 border-border-input bg-bg px-4.5 py-2 min-h-13 text-text"
      >
        <option value="" disabled>프로젝트를 고르세요</option>
        <option v-for="choice in choices" :key="choice.id" :value="String(choice.id)">
          {{ choice.name }}
        </option>
      </select>
      <p v-if="differentSource" class="text-sm text-text" data-message="different-source">
        주소가 다른 프로젝트예요. 바뀐 부분 비교가 맞지 않을 수 있어요.
      </p>
      <p v-if="error" class="text-sm text-danger" role="alert">{{ error }}</p>
    </div>
  </ConfirmDialog>
</template>
