<script setup>
// UX-7 AC89 "실무 수준으로 고쳐 보기": 선정 파일에서 규칙으로 찾은 고쳐 볼 곳 2~3개 (AI 없음).
// "근거 보기"는 select-file(fileId, '시작-끝')을 올려 부모가 파일 탭의 그 줄을 열게 한다 (AnalysisDetailView selectFile).
import { onMounted, ref, watch } from 'vue'
import { fetchPracticeTasks } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
})

const emit = defineEmits(['select-file'])

const tasks = ref([])
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const data = await fetchPracticeTasks(props.analysisId, { signal: req.signal })
    if (!req.isCurrent()) return
    tasks.value = data?.tasks ?? []
  } catch (e) {
    if (!req.isCurrent()) return
    tasks.value = []
    error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

/** 파일 탭이 받는 줄 범위 글 (`12-14`, 한 줄이면 `12`) */
function lineRange(task) {
  return task.startLine === task.endLine
    ? String(task.startLine)
    : `${task.startLine}-${task.endLine}`
}

function showEvidence(task) {
  emit('select-file', task.fileId, lineRange(task))
}

onMounted(load)
watch(() => props.analysisId, load)
</script>

<template>
  <section
    class="flex flex-col gap-3"
    data-section="practice-tasks"
    aria-labelledby="practice-tasks-title"
  >
    <div class="flex flex-col gap-1">
      <h2 id="practice-tasks-title" class="text-lg font-bold text-text">실무 수준으로 고쳐 보기</h2>
      <p class="text-sm text-text-muted">
        현업 코드 리뷰에서 자주 지적받는 곳을 규칙으로 찾았어요. 직접 고쳐 보면서 이유를 말해
        보세요.
      </p>
    </div>
    <AsyncState
      :loading="loading"
      :error="error"
      :empty="tasks.length === 0"
      empty-message="고칠 만한 곳을 찾지 못했어요."
      @retry="load"
    >
      <ol class="flex flex-col divide-y divide-border rounded-md border border-border bg-surface">
        <li
          v-for="(task, i) in tasks"
          :key="`${task.rule}-${task.fileId}-${task.startLine}`"
          class="flex flex-col gap-2 px-4 py-3"
          data-practice-task
          :data-rule="task.rule"
        >
          <h3 class="font-semibold text-text">
            <span class="mr-1 text-text-muted">{{ i + 1 }}.</span>{{ task.title }}
          </h3>
          <p class="text-sm text-text" data-field="why">{{ task.why }}</p>
          <p class="text-sm text-text-muted" data-field="fix-hint">
            <span class="font-semibold text-text">이렇게 고쳐 보세요:</span> {{ task.fixHint }}
          </p>
          <div class="flex flex-wrap items-center gap-2">
            <code class="break-all text-xs text-text-muted" data-field="location">
              {{ task.path }}:{{ lineRange(task) }}
            </code>
            <BaseButton
              variant="ghost"
              size="sm"
              data-action="show-evidence"
              @click="showEvidence(task)"
            >
              근거 보기
            </BaseButton>
          </div>
        </li>
      </ol>
    </AsyncState>
  </section>
</template>
