<script setup>
// 분석 상세의 설명 수준 전환 (WP-6 F3 AC13·AC14). 수준 3개 버튼(원래 수준에 "원래"), 만든 수준은 바로 바꾸고
// 없는 수준은 주인이 누르면 지금 보는 파일을 먼저 만들도록 요청한다. 진행 줄(만든 수·남은 횟수·실패 시 차감 없음·취소),
// 실패 줄과 "다시 시도"(주인만), 비활성 이유 한 줄. `[`·`]` 키는 만든 수준 사이에서만 옮긴다 (입력창에 포커스가 있으면 무시).
// 지금 수준은 부모가 주소(?level=)로 관리하고, 여기서는 update:modelValue로 알리기만 한다.
// #379: 일부 만들고 취소한 수준은 주인에게 "이어서 만들기"(AC9), 보는 수준 설명을 불러오지 못하면 "다시 시도",
// 남은 횟수·초기화 시각이 바뀌면(자정 지남 등) 수준 목록을 다시 읽어 canRequest를 맞춘다.
import { computed, onBeforeUnmount, onMounted, watch } from 'vue'
import { LEVELS } from '@/utils/authValidation'
import { useAiUsageStore } from '@/stores/aiUsage'
import { NO_CHARGE_NOTE, PAUSED_NOTE } from '@/utils/aiUsageText'
import {
  isInProgressLevel,
  isViewableLevel,
  useAnalysisExplanationsStore,
} from '@/stores/analysisExplanations'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseKbd from '@/components/common/BaseKbd.vue'

const props = defineProps({
  /** 지금 보이는 수준 */
  modelValue: { type: String, default: null },
  /** 내 분석인지 (요청·취소·다시 시도는 주인만) */
  mine: { type: Boolean, default: false },
  /** 지금 보는 파일 (요청할 때 그 파일을 먼저 만든다) */
  focusFileId: { type: Number, default: null },
})

const emit = defineEmits(['update:modelValue'])

const store = useAnalysisExplanationsStore()
const aiUsage = useAiUsageStore()

const labelOf = (level) => LEVELS.find((l) => l.value === level)?.label ?? level
const remaining = computed(() =>
  props.mine ? (aiUsage.item('ANALYSIS')?.remaining ?? null) : null,
)
const exhausted = computed(() => props.mine && aiUsage.isBlocked('ANALYSIS'))
// 새 요청을 받을 수 있는가: 주인이고 서버가 허락했고(DONE·한도) 다른 수준을 만드는 중이 아니다
const requestable = computed(
  () =>
    props.mine &&
    store.levels?.canRequest === true &&
    !exhausted.value &&
    !store.running &&
    !store.busy,
)

// 만든 수준: 원래 수준, 끝난 수준, 만든 단위가 있는 수준 (`[`·`]` 대상)
function isMade(entry) {
  return entry?.status === 'ORIGINAL' || entry?.status === 'DONE' || entry?.doneUnits > 0
}

const tabs = computed(() =>
  LEVELS.map(({ value, label, description }) => {
    const entry = store.entry(value)
    const viewable = isViewableLevel(entry)
    return {
      level: value,
      label,
      description,
      original: entry?.status === 'ORIGINAL',
      justMade: store.justMade === value,
      inProgress: isInProgressLevel(entry),
      disabled: !viewable && !requestable.value,
    }
  }),
)

// NU-1e AC-E1: 지금 수준 칸 번호와 표시 막대 위치 (칸 폭 = (상자 안쪽 폭) / 3)
const pressedIndex = computed(() => tabs.value.findIndex((t) => t.level === props.modelValue))
const indicatorStyle = computed(() => ({
  width: 'calc((100% - 0.75rem) / 3)',
  transform: `translateX(${pressedIndex.value * 100}%)`,
}))
const pressedDescription = computed(() => tabs.value[pressedIndex.value]?.description ?? '')

const disabledReason = computed(() => {
  if (!tabs.value.some((t) => t.disabled)) return ''
  if (!props.mine) return '분석 주인만 다른 수준을 만들 수 있어요'
  if (store.running) return '지금 만드는 수준이 끝나면 다른 수준을 요청할 수 있어요'
  if (store.busy) return ''
  // 비상 스위치·서비스 전체 하루 상한 (WP-2 AC24)
  if (aiUsage.isPaused()) return PAUSED_NOTE
  return '오늘 분석 횟수를 모두 썼어요'
})

// UC-5 N3: 만들 수 있는 수준이 남아 있으면 분석 횟수를 쓴다는 것을 버튼 아래에 늘 알린다
const chargeNote = computed(() => {
  if (!requestable.value) return ''
  if (!tabs.value.some((t) => !isViewableLevel(store.entry(t.level)))) return ''
  return remaining.value == null
    ? '새 수준을 만들면 오늘 분석 횟수 1회를 써요'
    : `새 수준을 만들면 오늘 분석 횟수 1회를 써요 (남은 ${remaining.value}회)`
})

const failed = computed(() => (store.levels?.levels ?? []).filter((l) => l.status === 'FAILED'))
// 일부 만들고 멈춘 수준 (#379): 빠진 단위만 이어서 만들 수 있다 (AC9)
const stopped = computed(() =>
  props.mine
    ? (store.levels?.levels ?? []).filter(
        (l) => l.status === 'CANCELED' && l.doneUnits < l.totalUnits,
      )
    : [],
)
// 다 만든 뒤 생긴 단위(선별 밖 파일 설명·나중에 넣은 파일·새 흐름)가 있는 수준 (#465): 빠진 것만 마저 만든다
const missing = computed(() =>
  props.mine
    ? (store.levels?.levels ?? []).filter((l) => l.status === 'DONE' && l.doneUnits < l.totalUnits)
    : [],
)
// 보이는 수준 설명을 불러오지 못함 (#379). 원래 수준도 문단 메타(고친 글·메모·신고) 때문에 읽는다 (PR②)
const explainError = computed(() =>
  store.shownLevel ? (store.explainErrors[store.shownLevel] ?? '') : '',
)
const canRetry = computed(() => requestable.value)

async function request(level) {
  const ok = await store.request(level, { focusFileId: props.focusFileId })
  aiUsage.refresh()
  if (ok && level !== props.modelValue) emit('update:modelValue', level)
}

async function choose(level) {
  if (level === props.modelValue) return
  if (isViewableLevel(store.entry(level))) {
    emit('update:modelValue', level)
    return
  }
  if (requestable.value) await request(level)
}

function cancel() {
  if (store.running) store.cancel(store.running.level)
}

function isTyping(target) {
  if (!(target instanceof Element)) return false
  return target.closest('input, textarea, select, [contenteditable=""], [contenteditable="true"]')
}

function onKeydown(event) {
  if (event.key !== '[' && event.key !== ']') return
  if (event.defaultPrevented || event.ctrlKey || event.metaKey || event.altKey) return
  if (isTyping(event.target)) return
  const order = LEVELS.map((l) => l.value)
  const at = order.indexOf(props.modelValue)
  const made = order.filter((level) => isMade(store.entry(level)))
  const next =
    event.key === '['
      ? made.filter((level) => order.indexOf(level) < at).at(-1)
      : made.find((level) => order.indexOf(level) > at)
  if (next) emit('update:modelValue', next)
}

// 남은 횟수·초기화 시각이 바뀌면(요청·자정 지남) 수준 목록의 canRequest를 다시 읽는다 (#379).
// resetsAt은 항목이 아니라 응답 최상위에 있다 (GET /api/users/me/ai-usage)
watch(
  () => {
    const item = props.mine ? aiUsage.item('ANALYSIS') : null
    return item ? `${item.remaining}|${aiUsage.usage?.resetsAt}` : null
  },
  (now, before) => {
    if (now && before && now !== before) store.refreshLevels()
  },
)

// 작업이 끝나면 남은 횟수를 다시 읽는다 (실패·취소로 만든 것이 없으면 차감되지 않는다)
watch(
  () => store.running?.level ?? null,
  (now, before) => {
    if (props.mine && before && !now) aiUsage.refresh()
  },
)

onMounted(() => {
  if (props.mine) aiUsage.load()
  window.addEventListener('keydown', onKeydown)
})
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))
</script>

<template>
  <div class="flex flex-col gap-2" data-section="level-switcher">
    <p class="m-0 flex flex-wrap items-baseline gap-x-3 gap-y-1">
      <span class="text-sm font-semibold">설명 수준 바꾸기</span>
      <!-- NU-2 AC5: 터치 기기에는 키보드가 없어 단축키 키캡만 숨긴다 -->
      <span class="text-xs text-text-muted"
        ><span class="pointer-coarse:hidden" data-role="level-hotkeys"
          ><BaseKbd :keys="['[']" /> <BaseKbd :keys="[']']" /> · </span
        >개요·파일·실행 흐름 글이 함께 바뀌어요</span
      >
    </p>
    <!-- NU-1e AC-E1: 3칸 분할 버튼. 지금 수준의 표시 막대(data-role=level-indicator)가 바뀐 칸으로 0.35초 밀려 간다 -->
    <div
      class="relative grid max-w-[760px] grid-cols-3 rounded-md border border-border bg-surface-2 p-1.5"
      role="group"
      aria-label="설명 수준"
    >
      <span
        v-if="pressedIndex >= 0"
        class="pointer-events-none absolute top-1.5 bottom-1.5 left-1.5 rounded-sm border border-primary bg-surface shadow-1 transition-transform duration-[var(--vn-dur-ui)] ease-[var(--vn-ease)] motion-reduce:transition-none"
        :style="indicatorStyle"
        aria-hidden="true"
        data-role="level-indicator"
        ><span class="absolute inset-x-0 bottom-0 h-[3px] rounded-b-sm bg-primary"
      /></span>
      <button
        v-for="tab in tabs"
        :key="tab.level"
        type="button"
        class="relative flex min-h-11 cursor-pointer flex-col items-start justify-center gap-0.5 rounded-sm px-3.5 py-2 text-left sm:min-h-16 sm:justify-start sm:py-2.5 disabled:cursor-not-allowed disabled:opacity-50"
        :class="tab.level === modelValue ? '' : 'hover:bg-surface/60'"
        :data-level="tab.level"
        :aria-pressed="tab.level === modelValue ? 'true' : 'false'"
        :disabled="tab.disabled"
        :aria-describedby="tab.disabled && disabledReason ? 'level-disabled-reason' : undefined"
        @click="choose(tab.level)"
      >
        <span class="flex flex-wrap items-center gap-2 text-base font-bold" data-role="level-name">
          {{ tab.label }}
          <span
            v-if="tab.original"
            class="rounded-full border border-border bg-surface px-2 text-xs font-medium text-text-muted"
            data-mark="original"
            >원래</span
          >
          <span
            v-if="tab.justMade"
            class="rounded-full border border-success bg-surface px-2 text-xs font-medium text-success"
            data-mark="just-made"
            >방금 만듦</span
          >
          <span
            v-else-if="tab.inProgress"
            class="rounded-full border border-border bg-surface px-2 text-xs font-medium text-text-muted"
            >만드는 중</span
          >
        </span>
        <small class="hidden text-xs leading-snug text-text-muted sm:block">{{
          tab.description
        }}</small>
      </button>
    </div>
    <p
      v-if="pressedDescription"
      class="m-0 text-sm text-text-muted sm:hidden"
      data-role="level-desc"
    >
      {{ pressedDescription }}
    </p>

    <p v-if="chargeNote" class="m-0 text-sm text-text-muted" data-message="level-charge">
      {{ chargeNote }}
    </p>
    <p
      v-if="disabledReason"
      id="level-disabled-reason"
      class="m-0 text-sm text-text-muted"
      data-message="level-disabled"
    >
      {{ disabledReason }}
    </p>

    <p
      v-if="store.running"
      class="m-0 flex flex-wrap items-center gap-x-2 text-sm text-text-muted"
      role="status"
      data-section="level-progress"
    >
      <span>
        {{ labelOf(store.running.level) }} 설명을 만드는 중…
        <template v-if="store.running.totalUnits > 0">
          {{ store.running.doneUnits }}/{{ store.running.totalUnits }}
        </template>
        <template v-if="remaining != null"> · 오늘 {{ remaining }}회 남음</template>
        · {{ NO_CHARGE_NOTE }}
      </span>
      <button
        v-if="mine"
        type="button"
        class="cursor-pointer text-primary underline disabled:cursor-not-allowed"
        data-action="cancel-level"
        :disabled="store.busy"
        @click="cancel"
      >
        취소
      </button>
    </p>

    <p
      v-for="entry in failed"
      :key="entry.level"
      class="m-0 flex flex-wrap items-center gap-2 text-sm text-danger"
      data-message="level-failed"
    >
      {{ labelOf(entry.level) }} 설명을 만들지 못했어요
      <BaseButton
        v-if="mine && canRetry"
        variant="secondary"
        size="sm"
        data-action="retry-level"
        @click="request(entry.level)"
      >
        다시 시도
      </BaseButton>
    </p>

    <p
      v-for="entry in stopped"
      :key="entry.level"
      class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
      data-message="level-stopped"
    >
      {{ labelOf(entry.level) }} 설명 {{ entry.doneUnits }}/{{ entry.totalUnits }} 만들고 멈춤
      <BaseButton
        v-if="canRetry"
        variant="secondary"
        size="sm"
        data-action="resume-level"
        @click="request(entry.level)"
      >
        이어서 만들기
      </BaseButton>
    </p>

    <p
      v-for="entry in missing"
      :key="entry.level"
      class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
      data-message="level-missing"
    >
      {{ labelOf(entry.level) }} 설명 {{ entry.totalUnits - entry.doneUnits }}개 없음
      <BaseButton
        v-if="canRetry"
        variant="secondary"
        size="sm"
        data-action="complete-level"
        @click="request(entry.level)"
      >
        마저 만들기
      </BaseButton>
    </p>

    <p
      v-if="explainError"
      class="m-0 flex flex-wrap items-center gap-2 text-sm text-danger"
      role="alert"
      data-error="level-explanations"
    >
      설명을 불러오지 못했어요
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="retry-explanations"
        @click="store.retryExplanations(store.shownLevel)"
      >
        다시 시도
      </BaseButton>
    </p>

    <p v-if="store.actionError" class="m-0 text-sm text-danger" role="alert" data-error="level">
      {{ store.actionError }}
    </p>
  </div>
</template>
