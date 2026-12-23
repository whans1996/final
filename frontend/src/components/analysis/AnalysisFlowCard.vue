<script setup>
// 실행 흐름 하나 (F-07 AC15·AC16). PENDING은 안내, DONE은 요약과 단계 목록, FAILED는 사유와 "다시 만들기".
// DONE이고 단계가 있으면 "흐름 재생"으로 단계 목록 자리에 재생 패널을 연다 (U-1a AC7, 패널은 B의 components/replay).
// levelState(WP-6 AC13·AC14): pending이면 원래 글을 흐리게, missing이면 "이 수준 설명이 없어요"를 보인다.
// 흐름 요약·단계 설명은 문단 컴포넌트로 그려 고치기·틀렸어요를 붙인다 (WP-6 AC20·AC24, 단계 field는 steps.{i}).
// paused(WP-2b #383)면 AI를 잠시 멈춘 것이라 FAILED의 "다시 만들기"를 끄고 안내를 보인다 (서버도 503 LLM_001로 거절).
// webLayer(W-1 AC11·AC12)가 있으면 내 코드 단계 앞뒤에 웹 바깥 층 단계를 끼우고 "웹 흐름 접기"로 숨길 수 있다 (기본 펼침).
// 흐름 재생·고치기·틀렸어요는 내 코드 단계만 다룬다 (결정 2).
// WP-5 AC8·AC10: 단계 제목 옆에 근거 등급(■ 코드로 확인 / □ AI 해석, 이유는 마우스·포커스)을 붙이고, 줄 범위가 있으면
// "파일:L40-52"를 누르면 파일 탭의 그 줄로 간다 (select-file에 lines 값을 함께 보낸다).
import { computed, nextTick, ref, watch } from 'vue'
import { Play } from 'lucide-vue-next'
import { layerLabel } from '@/utils/layers'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import FlowReplay from '@/components/replay/FlowReplay.vue'
import FlowWebStep from '@/components/analysis/FlowWebStep.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import MethodBadge from '@/components/analysis/MethodBadge.vue'
import LevelMissingNote from '@/components/analysis/LevelMissingNote.vue'
import ExplanationParagraph from '@/components/analysis/ExplanationParagraph.vue'
import GradeMark from '@/components/analysis/GradeMark.vue'
import { linesQuery, shortLines, stepGradeReason } from '@/utils/flowEvidence'
import { stepField } from '@/utils/explanationParagraphs'
import { PAUSED_NOTE } from '@/utils/aiUsageText'
import { scenarioLabel, scenarioOf } from '@/utils/flowScenario'
import { flowMarkdown } from '@/utils/flowMarkdown'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'

const props = defineProps({
  flow: { type: Object, required: true },
  // 흐름 재생이 파일을 부를 때 쓴다 (U-1a). 없으면 재생 버튼을 숨긴다
  analysisId: { type: Number, default: null },
  busy: { type: Boolean, default: false },
  // 비상 스위치·서비스 전체 하루 상한 (WP-2b): 다시 만들기를 끈다
  paused: { type: Boolean, default: false },
  // 남의 공개 분석 (F-19 AC14): "다시 만들기"를 숨긴다
  readonly: { type: Boolean, default: false },
  /** 지금 수준으로 이 흐름 글의 상태: original·level·pending·missing (WP-6) */
  levelState: { type: String, default: 'original' },
  /** 웹 바깥 층 고정 글의 수준 (W-1 AC11). 지금 보이는 수준 */
  level: { type: String, default: 'JUNIOR' },
  /** WP-5 AC26 주소의 재생 단계(?step=, 1부터). 있으면 재생을 그 단계로 열고, null이 되면 닫는다 */
  replayStep: { type: Number, default: null },
})

// delete: WP-5 AC27 "삭제"를 누름 (탭이 확인 창을 띄우고 지운다)
// replay: WP-5 AC26 재생을 열거나(1) 단계를 옮기거나(n) 닫음(null). 탭이 주소(?flow=&step=)에 남긴다
const emit = defineEmits(['retry', 'select-file', 'delete', 'replay'])

const STATUS_LABELS = { PENDING: '생성 중', DONE: '완료', FAILED: '실패' }
const STATUS_TONES = { PENDING: 'neutral', DONE: 'success', FAILED: 'danger' }

const replaying = ref(props.replayStep != null)
watch(
  () => props.replayStep,
  (step) => {
    replaying.value = step != null
  },
)

function openReplay() {
  replaying.value = true
  emit('replay', 1)
}
// 웹 바깥 층 펼침 (W-1 AC12, 카드마다 화면 상태)
const webOpen = ref(true)
const webBefore = computed(() => props.flow.webLayer?.before ?? [])
const webAfter = computed(() => props.flow.webLayer?.after ?? [])
const hasWeb = computed(() => webBefore.value.length + webAfter.value.length > 0)
// 접기 버튼이 가리키는 단계 목록 (aria-controls). 한 화면에 카드가 여럿이라 흐름 id로 가른다
const stepsId = computed(() => `flow-steps-${props.flow.id}`)
const openButton = ref(null)

// 닫으면 "흐름 재생" 버튼으로 포커스를 돌려준다 (U-1a AC13)
async function closeReplay() {
  replaying.value = false
  emit('replay', null)
  await nextTick()
  openButton.value?.$el?.focus?.()
}
const paragraphActive = computed(
  () => props.flow.status === 'DONE' && ['original', 'level'].includes(props.levelState),
)
const canReplay = computed(
  () => props.analysisId != null && props.flow.status === 'DONE' && props.flow.steps?.length > 0,
)
// WP-5 AC23·AC25: 시나리오 표시, 실패 경로를 코드에서 못 찾은 흐름(DONE·단계 없음)은 안내 + 요약만
const scenarioText = computed(() => scenarioLabel(scenarioOf(props.flow)))
const canDelete = computed(() => !props.readonly && props.flow.status !== 'PENDING')

// WP-5 AC28 글로 복사: 지금 보이는 수준의 글을 Markdown으로 클립보드에 넣는다 (서버를 부르지 않는다).
// 요약·단계 설명은 문단 컴포넌트처럼 store의 문단 글(주인이 고친 글 포함)을 쓴다 (PR③ Codex)
const explanations = useAnalysisExplanationsStore()
function shownText(field, fallback) {
  if (!paragraphActive.value) return fallback
  const target = { targetType: 'FLOW', targetId: props.flow.id, field }
  return explanations.paragraph(props.analysisId, target)?.text ?? fallback
}
// 재생 패널(B 파일 FlowReplay)도 목록처럼 고친 단계 글·수준 단계 글을 보이게, 보이는 글로 바꾼 사본을 넘긴다 (이슈 380)
const replayFlow = computed(() => shownFlow())
function shownFlow() {
  const flow = props.flow
  return {
    ...flow,
    summary: shownText('summary', flow.summary),
    steps: (flow.steps ?? []).map((step, i) => ({
      ...step,
      description: shownText(stepField(i), step.description),
    })),
  }
}
const copyResult = ref('')
async function copyMarkdown() {
  try {
    if (!navigator.clipboard?.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(flowMarkdown(shownFlow(), props.level))
    copyResult.value = '복사했어요'
  } catch {
    copyResult.value = '복사하지 못했어요'
  }
}
const noFailurePath = computed(
  () =>
    scenarioOf(props.flow) === 'FAILURE' &&
    props.flow.status === 'DONE' &&
    (props.flow.steps ?? []).length === 0,
)
</script>

<template>
  <BaseCard as="article" class="min-w-0" :data-flow="flow.id">
    <header class="flex flex-wrap items-center gap-2">
      <MethodBadge :method="flow.method" />
      <span class="min-w-0 font-semibold"><FilePath :path="flow.path" /></span>
      <span class="text-sm text-text-muted" data-scenario>({{ scenarioText }})</span>
      <BaseBadge
        :tone="STATUS_TONES[flow.status] ?? 'neutral'"
        class="ms-auto"
        :data-status="flow.status"
      >
        {{ STATUS_LABELS[flow.status] }}
      </BaseBadge>
      <BaseButton
        v-if="canReplay && !replaying"
        ref="openButton"
        variant="secondary"
        size="sm"
        data-action="open-replay"
        aria-label="흐름 재생 열기"
        @click="openReplay"
      >
        <Play class="size-4" aria-hidden="true" />흐름 재생
      </BaseButton>
    </header>

    <p v-if="flow.status === 'PENDING'" class="text-text-muted" role="status">
      실행 흐름을 만드는 중이에요…
    </p>

    <div v-else-if="flow.status === 'FAILED'" class="flex flex-wrap items-center gap-3">
      <p class="text-danger">{{ flow.errorMessage }}</p>
      <BaseButton
        v-if="!readonly"
        variant="secondary"
        size="sm"
        data-action="retry-flow"
        :disabled="busy || paused"
        @click="$emit('retry', flow)"
      >
        다시 만들기
      </BaseButton>
      <p v-if="paused && !readonly" class="text-text-muted" data-message="paused">
        {{ PAUSED_NOTE }}
      </p>
    </div>

    <template v-else>
      <LevelMissingNote v-if="levelState === 'missing'" />
      <p v-if="noFailurePath" class="m-0 font-semibold" data-message="no-failure-path">
        코드에서 실패 경로를 찾지 못했어요
      </p>
      <p v-if="levelState === 'pending'" class="sr-only" data-state="level-pending">
        이 수준 설명을 만드는 중이라 원래 수준 글을 흐리게 보여요
      </p>
      <ExplanationParagraph
        :analysis-id="analysisId"
        target-type="FLOW"
        :target-id="flow.id"
        field="summary"
        :fallback="flow.summary ?? ''"
        :active="paragraphActive"
        :text-class="{ 'opacity-60': levelState === 'pending' }"
      />
      <FlowReplay
        v-if="canReplay && replaying"
        :analysis-id="analysisId"
        :flow="replayFlow"
        :step-no="replayStep ?? 1"
        @update:step-no="(step) => emit('replay', step)"
        @close="closeReplay"
      />
      <div v-if="!replaying && hasWeb" class="flex">
        <BaseButton
          variant="ghost"
          size="sm"
          data-action="toggle-web"
          :aria-expanded="webOpen ? 'true' : 'false'"
          :aria-controls="stepsId"
          @click="webOpen = !webOpen"
        >
          {{ webOpen ? '웹 흐름 접기' : '웹 흐름 펼치기' }}
        </BaseButton>
      </div>
      <ol
        v-if="!(canReplay && replaying)"
        :id="stepsId"
        class="flex list-none flex-col gap-3 ps-0"
        :class="{ 'opacity-60': levelState === 'pending' }"
      >
        <template v-if="webOpen">
          <FlowWebStep
            v-for="web in webBefore"
            :key="`before-${web.key}`"
            :step="web"
            :level="level"
            @select-file="(fileId, lines) => $emit('select-file', fileId, lines)"
          />
        </template>
        <li v-for="(step, i) in flow.steps ?? []" :key="step.no" class="flex gap-3" data-step>
          <span
            class="size-[1.8em] flex-none rounded-[8px] bg-primary text-center text-sm leading-[1.8em] font-bold text-on-solid"
          >
            {{ step.no }}
          </span>
          <div class="flex min-w-0 flex-col gap-1">
            <p class="flex flex-wrap items-baseline gap-2">
              <span v-if="step.layer" class="text-sm text-text-muted">{{
                layerLabel(step.layer)
              }}</span>
              <strong>{{ step.title }}</strong>
              <code v-if="step.symbol" class="text-sm wrap-anywhere">{{ step.symbol }}</code>
              <GradeMark
                v-if="step.grade"
                :grade="step.grade"
                :reason="stepGradeReason(step, i > 0 ? flow.steps[i - 1] : null)"
              />
            </p>
            <p class="text-sm text-text-muted">
              <!-- 단계 안의 파일 경로 링크라 BaseButton(버튼 모양) 대신 링크 모양 버튼으로 둔다 -->
              <button
                v-if="step.fileId"
                type="button"
                class="cursor-pointer text-left text-primary underline"
                data-action="open-file"
                @click="$emit('select-file', step.fileId, linesQuery(step.startLine, step.endLine))"
              >
                <FilePath :path="step.path" /><span
                  v-if="step.startLine != null"
                  class="font-mono"
                  data-step-lines
                  >:{{ shortLines(step.startLine, step.endLine) }}</span
                >
              </button>
              <FilePath v-else-if="step.path" :path="step.path" />
              <!-- 이슈 468: 남에게는 선별 밖 파일 단계의 경로를 가린다 (단계 글은 그대로) -->
              <span v-else data-step-hidden>공개하지 않는 파일</span>
            </p>
            <ExplanationParagraph
              :analysis-id="analysisId"
              target-type="FLOW"
              :target-id="flow.id"
              :field="stepField(i)"
              :fallback="step.description ?? ''"
              :active="paragraphActive"
              text-class="wrap-anywhere"
            />
          </div>
        </li>
        <template v-if="webOpen">
          <FlowWebStep
            v-for="web in webAfter"
            :key="`after-${web.key}`"
            :step="web"
            :level="level"
            @select-file="(fileId, lines) => $emit('select-file', fileId, lines)"
          />
        </template>
      </ol>
    </template>

    <!-- WP-5 AC28: DONE 흐름은 누구나 글로 복사한다. AC27: 끝난 흐름(DONE·FAILED)은 주인이 지운다(확인 창은 탭이 띄운다) -->
    <div
      v-if="flow.status === 'DONE' || canDelete"
      class="flex flex-wrap items-center gap-2 border-t border-border pt-3"
      data-section="flow-actions"
    >
      <BaseButton
        v-if="flow.status === 'DONE'"
        variant="secondary"
        size="sm"
        data-action="copy-flow"
        @click="copyMarkdown"
      >
        글로 복사
      </BaseButton>
      <BaseButton
        v-if="canDelete"
        variant="ghost"
        size="sm"
        data-action="delete-flow"
        @click="$emit('delete', flow)"
      >
        삭제
      </BaseButton>
      <p class="m-0 text-sm text-text-muted" role="status" data-message="copy">{{ copyResult }}</p>
    </div>
  </BaseCard>
</template>
