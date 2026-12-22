<script setup>
// UX-8 AC29 흐름 읽기 단계: 단계를 하나씩 보인다. 왼쪽 순서도(UX-7b FlowSequence, 지금 단계 밝힘),
// 오른쪽 `파일:줄` 코드(근거 줄 강조) + 한 줄 문장 + "왜?" 한 줄. 이전·다음, 마지막 단계에서 "다 읽었어요"(done)를 부모가 PUT …/read로 남긴다.
// AC34: 근거가 약한 단계(grounded=false)는 "추정" 배지. AC39: 1024 미만(lg 전)에서는 순서도가 위, 코드가 아래로 쌓인다 (640~1024는 두 칸이 좁아 코드가 잘린다).
// 지금 단계는 부모가 주소(?step=, 1부터)에 둔다 (index, v-model).
import { computed, nextTick, ref, watch } from 'vue'
import { fetchAnalysisFile } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeViewer from '@/components/analysis/CodeViewer.vue'
import FlowSequence from '@/components/replay/FlowSequence.vue'
import TableNote from '@/components/analysis/TableNote.vue'
import FlowMiniMap from './FlowMiniMap.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import { useHotkeys } from '@/composables/useHotkeys'
import { fileLinesLabel } from '@/utils/codeLink'

const props = defineProps({
  analysisId: { type: Number, required: true },
  steps: { type: Array, required: true },
  /** 로그인한 회원이면 마지막 단계에 "다 읽었어요" */
  canMarkRead: { type: Boolean, default: true },
  marking: { type: Boolean, default: false },
})
const index = defineModel('index', { type: Number, default: 0 })
const emit = defineEmits(['done', 'select-file'])

const step = computed(() => props.steps[index.value] ?? null)
const isLast = computed(() => index.value >= props.steps.length - 1)
// AS-1 AC4: 엔티티 단계(table)는 순서도와 작은 지도에서 데이터 줄에 둔다
const sequenceSteps = computed(() =>
  props.steps.map((s) => ({
    layer: s.table ? 'mapper' : s.layer,
    no: s.order,
    title: s.symbol ?? baseName(s.path),
  })),
)

function baseName(path) {
  const parts = String(path ?? '').split(/[\\/]/)
  return parts[parts.length - 1] || String(path ?? '')
}

// 파일 내용은 단계가 바뀔 때 부른다. 같은 파일이면 다시 부르지 않는다
const files = ref({})
const fileError = ref('')
const latest = useLatestRequest()
async function loadFile(fileId) {
  // 앞 단계 파일의 오류 문구가 이미 받은 다른 파일 코드를 가리지 않게 먼저 지운다 (진행 중인 앞 요청도 무효)
  fileError.value = ''
  if (fileId == null || files.value[fileId]) {
    latest.invalidate()
    return
  }
  const req = latest.begin()
  try {
    const file = await fetchAnalysisFile(props.analysisId, fileId)
    if (!req.isCurrent()) return
    files.value = { ...files.value, [fileId]: file }
  } catch (error) {
    if (req.isCurrent()) fileError.value = errorMessage(error)
  }
}
watch(() => step.value?.fileId, loadFile, { immediate: true })

const content = computed(() => files.value[step.value?.fileId]?.content ?? null)
const highlight = computed(() => {
  const s = step.value
  if (!s || s.startLine == null) return null
  return { start: s.startLine, end: s.endLine ?? s.startLine }
})
// AC39: 근거 줄로 페이지를 끌어내리지 않는다 (흐름을 열면 제목·단계 버튼이 화면 밖으로 밀렸다).
// CodeViewer의 scrollIntoView는 끄고(scroll-ready=false), 큰 화면 상자(boxed) 안만 근거 줄로 옮긴다
const viewer = ref(null)
watch(
  [content, highlight],
  async ([text, range]) => {
    if (text == null || !range) return
    await nextTick()
    viewer.value?.reveal(range.start, range.end)
  },
  { flush: 'post' },
)

const where = computed(() => {
  const s = step.value
  if (!s) return ''
  return s.startLine != null
    ? fileLinesLabel(s.path, s.startLine, s.endLine ?? s.startLine)
    : s.path
})

function go(i) {
  if (i >= 0 && i < props.steps.length) index.value = i
}

// FR-1d AC42: ←/→ 키로 단계를 넘긴다 (입력창·대화상자 안의 키는 useHotkeys가 거른다)
useHotkeys(
  { ArrowLeft: () => go(index.value - 1), ArrowRight: () => go(index.value + 1) },
  { label: '이전·다음 단계' },
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4" data-section="flow-read">
    <p v-if="steps.length === 0" class="m-0 text-text-muted" data-message="no-steps">
      이 흐름의 단계를 아직 만들지 못했어요.
    </p>
    <template v-else>
      <div class="grid min-w-0 gap-4 lg:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]">
        <!-- FR-1d AC52: 순서도 위에 작은 지도를 겹쳐 지금 단계의 층을 짚는다 (1024 미만은 코드 위 가로 네 칸) -->
        <div class="flex min-w-0 flex-col gap-3">
          <FlowMiniMap :steps="sequenceSteps" :index="index" />
          <FlowSequence :steps="sequenceSteps" :index="index" trace class="min-w-0" @go="go" />
        </div>
        <article v-if="step" class="flex min-w-0 flex-col gap-3" :data-read-step="step.order">
          <p class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted">
            <span class="font-num font-bold text-text">{{ step.order }} / {{ steps.length }}</span>
            단계
            <BaseBadge v-if="step.grounded === false" tone="neutral" data-badge="guess"
              >추정</BaseBadge
            >
          </p>
          <p
            v-if="step.sentence"
            class="m-0 text-lg font-semibold wrap-anywhere"
            data-field="sentence"
          >
            {{ step.sentence }}
            <!-- 단계 문장은 AI가 쓴 설명이다 (grounded는 문장 속 이름이 코드에 있는지만 본다, PR #592 Codex) -->
            <FactBadge kind="ai" class="ms-2 align-middle font-normal" />
          </p>
          <p v-if="step.why" class="m-0 text-sm wrap-anywhere" data-field="why">
            <span class="font-semibold">왜?</span> {{ step.why }}
            <FactBadge kind="ai" class="ms-2 align-middle" />
          </p>
          <p class="m-0 flex flex-wrap items-center gap-2" data-field="step-where">
            <button
              type="button"
              class="font-mono text-xs wrap-anywhere text-primary underline-offset-4 hover:underline"
              :title="step.path"
              data-action="step-file"
              @click="
                emit(
                  'select-file',
                  step.fileId,
                  highlight ? `${highlight.start}-${highlight.end}` : null,
                )
              "
            >
              {{ where }}
            </button>
            <!-- 파일·줄 위치와 아래 코드는 내 코드 그대로다 -->
            <FactBadge kind="code" class="align-middle" />
          </p>
          <TableNote v-if="step.table" :table="step.table" />
          <p v-if="fileError" class="m-0 text-sm text-danger" role="alert">{{ fileError }}</p>
          <p v-else-if="content == null" class="m-0 text-sm text-text-muted">코드를 불러오는 중…</p>
          <CodeViewer
            v-else
            ref="viewer"
            :key="step.fileId"
            :content="content"
            :label="`${baseName(step.path)} 코드`"
            :highlight="highlight"
            :focus-on-highlight="false"
            :scroll-ready="false"
            boxed
            trace
            data-role="step-code"
          />
        </article>
      </div>
      <div class="flex flex-wrap items-center gap-4">
        <BaseButton v-if="!isLast" data-action="read-next" @click="go(index + 1)">
          다음 단계
        </BaseButton>
        <BaseButton
          v-else-if="canMarkRead"
          data-action="read-done"
          :loading="marking"
          loading-label="남기는 중…"
          @click="emit('done')"
        >
          다 읽었어요
        </BaseButton>
        <button
          v-if="index > 0"
          type="button"
          class="text-sm text-text-muted underline"
          data-action="read-prev"
          @click="go(index - 1)"
        >
          이전
        </button>
      </div>
    </template>
  </div>
</template>
