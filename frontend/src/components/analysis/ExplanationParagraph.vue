<script setup>
// 설명 문단 하나 (WP-6 PR② I3 AC24, C5 AC20). 지금 보이는 수준의 문단을 store에서 찾아 그린다.
// 고친 문단이면 누구에게나 "작성자 수정"과 "원본 보기"(AI 원문으로 바꿔 보기), 주인에게는 "고치기"(그 자리 편집·메모, Esc 취소)와
// "되돌리기"를 보인다. 로그인 회원에게는 "틀렸어요"(이유 3개)가 있고, 이미 신고했으면 "신고함 · 이유 바꾸기"다.
// 그 수준 문단이 아직 없거나(만드는 중·빠짐·불러오는 중) active가 false면 fallback 글만 보인다.
// UX-7 AC78: 글 속 사전 용어는 처음 한 번만 점선 밑줄 GlossaryTerm(뜻·카드 링크)이 된다.
// UX-7 AC57: symbols(코드의 메서드 이름 → 줄)를 받으면 용어가 아닌 조각 속 그 이름을 버튼으로 만들고, 누르면 goto-line(줄 번호)을 알린다.
import { computed, nextTick, ref, watch } from 'vue'
import { errorMessage } from '@/api/http'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { REPORT_REASONS } from '@/utils/explanationParagraphs'
import BaseButton from '@/components/common/BaseButton.vue'
import GlossaryTerm from '@/components/common/GlossaryTerm.vue'
import { splitGlossary } from '@/utils/glossary'
import { splitSymbols } from '@/utils/symbolLines'

const props = defineProps({
  analysisId: { type: Number, default: null },
  targetType: { type: String, required: true },
  targetId: { type: Number, default: null },
  field: { type: String, required: true },
  /** store에 문단이 없을 때 보일 글 */
  fallback: { type: String, default: '' },
  /** false면 고치기·신고를 보이지 않는다 (만드는 중이라 흐린 원래 글 등) */
  active: { type: Boolean, default: true },
  textClass: { type: [String, Array, Object], default: '' },
  /** 코드의 메서드 이름 → 줄 번호 (utils/symbolLines `codeSymbols`). 없으면 이름 버튼을 만들지 않는다 (UX-7 AC57) */
  symbols: { type: Map, default: null },
})

// shown-text: 지금 보이는 글 (고친 글 ↔ 원본 보기를 바꾸면 다시 알린다, TR-1 AC7)
const emit = defineEmits(['goto-line', 'shown-text'])

const store = useAnalysisExplanationsStore()
const target = computed(() => ({
  targetType: props.targetType,
  targetId: props.targetId,
  field: props.field,
}))
const paragraph = computed(() =>
  props.active && props.targetId != null ? store.paragraph(props.analysisId, target.value) : null,
)
const owner = computed(() => store.owner && paragraph.value != null)
const member = computed(() => store.member && paragraph.value != null)
const edited = computed(() => paragraph.value?.edited === true)

const showOriginal = ref(false)
const text = computed(() => {
  if (!paragraph.value) return props.fallback
  return showOriginal.value && edited.value ? paragraph.value.aiText : paragraph.value.text
})
watch(text, (now) => emit('shown-text', now ?? ''), { immediate: true })

// 용어로 먼저 나누고, 용어가 아닌 조각 안에서 코드 이름을 찾는다 (이름은 문단에서 처음 한 번만)
const pieces = computed(() => {
  const seen = new Set()
  // 목록 줄의 "- "는 글머리표로 보인다 (저장된 글은 그대로)
  const shown = (text.value ?? '').replace(/^[-*] /gm, '• ')
  // `이름`은 백틱을 떼고 코드 글씨로 보인다. 용어·코드 이름 찾기는 백틱을 뗀 글에서 한다
  const codes = []
  let plain = ''
  shown.split(/`([^`\n]+)`/).forEach((part, i) => {
    if (i % 2) codes.push([plain.length, plain.length + part.length])
    plain += part
  })
  let at = 0
  return splitGlossary(plain)
    .flatMap((piece) => (piece.entry ? [piece] : splitSymbols(piece.text, props.symbols, seen)))
    .flatMap((piece) => {
      const start = at
      at += piece.text.length
      return piece.entry || piece.symbol ? [piece] : splitCode(piece.text, start, codes)
    })
})
/** 글 조각을 코드 글씨 자리(codes: [시작, 끝])에서 나눈다 */
function splitCode(text, start, codes) {
  const parts = []
  let last = 0
  for (const [from, to] of codes) {
    const a = Math.max(0, from - start)
    const b = Math.min(text.length, to - start)
    if (a >= b) continue
    if (a > last) parts.push({ text: text.slice(last, a) })
    parts.push({ text: text.slice(a, b), code: true })
    last = b
  }
  if (last < text.length) parts.push({ text: text.slice(last) })
  return parts
}

const editing = ref(false)
const draft = ref('')
const memoDraft = ref('')
const saving = ref(false)
const error = ref('')
const textarea = ref(null)

const reporting = ref(false)
const thanks = ref('')

// 다른 문단·수준으로 바뀌면 열어 둔 편집·신고를 닫는다
watch(
  () => [store.shownLevel, props.targetType, props.targetId, props.field],
  () => {
    editing.value = false
    reporting.value = false
    showOriginal.value = false
    error.value = ''
    thanks.value = ''
  },
)

async function startEdit() {
  draft.value = paragraph.value.text
  memoDraft.value = paragraph.value.memo ?? ''
  error.value = ''
  reporting.value = false
  editing.value = true
  await nextTick()
  textarea.value?.focus()
}

function cancelEdit() {
  editing.value = false
  error.value = ''
}

const aiText = computed(() =>
  edited.value ? paragraph.value.aiText : (paragraph.value?.text ?? ''),
)
const draftInvalid = computed(() => !draft.value.trim() || draft.value.length > 2000)
const memoInvalid = computed(() => memoDraft.value.length > 500)

async function save(text, memo) {
  saving.value = true
  error.value = ''
  try {
    await store.saveNote(target.value, { text, memo })
    editing.value = false
    showOriginal.value = false
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    saving.value = false
  }
}

function submitEdit() {
  if (draftInvalid.value || memoInvalid.value) return
  // AI 원문과 같으면 고친 글로 남기지 않는다
  const nextText = draft.value === aiText.value ? null : draft.value
  const memo = memoDraft.value.trim() ? memoDraft.value : null
  save(nextText, memo)
}

function revert() {
  save(null, paragraph.value.memo ?? null)
}

function toggleReport() {
  editing.value = false
  thanks.value = ''
  error.value = ''
  reporting.value = !reporting.value
}

async function chooseReason(reason) {
  error.value = ''
  try {
    await store.report(target.value, reason)
    reporting.value = false
    thanks.value = '알려 주셔서 고마워요'
  } catch (e) {
    error.value = errorMessage(e)
  }
}
</script>

<template>
  <div class="group/para flex flex-col gap-1" :data-paragraph="field">
    <form
      v-if="editing"
      class="flex flex-col gap-2"
      data-section="paragraph-edit"
      @submit.prevent="submitEdit"
      @keydown.esc.prevent="cancelEdit"
    >
      <label class="sr-only" :for="`paragraph-${targetType}-${targetId}-${field}`">고친 글</label>
      <textarea
        :id="`paragraph-${targetType}-${targetId}-${field}`"
        ref="textarea"
        v-model="draft"
        rows="4"
        maxlength="2000"
        class="w-full rounded-sm border-2 border-border-input bg-bg px-3 py-2.5 text-sm text-text"
        data-input="paragraph-text"
      />
      <label class="flex flex-col gap-1 text-sm text-text-muted">
        메모 (나만 보여요)
        <input
          v-model="memoDraft"
          type="text"
          maxlength="500"
          class="rounded-sm border-2 border-border-input bg-bg px-3 py-2.5 text-sm text-text"
          data-input="paragraph-memo"
        />
      </label>
      <div class="flex flex-wrap gap-2">
        <BaseButton
          type="submit"
          size="sm"
          :disabled="saving || draftInvalid || memoInvalid"
          data-action="save-paragraph"
        >
          저장
        </BaseButton>
        <BaseButton
          type="button"
          variant="secondary"
          size="sm"
          data-action="cancel-paragraph"
          @click="cancelEdit"
        >
          취소
        </BaseButton>
      </div>
    </form>
    <p v-else class="whitespace-pre-line" :class="textClass" data-text="paragraph">
      <template v-for="(piece, i) in pieces" :key="i"
        ><GlossaryTerm v-if="piece.entry" :entry="piece.entry">{{ piece.text }}</GlossaryTerm
        ><button
          v-else-if="piece.symbol"
          type="button"
          class="inline cursor-pointer p-0 text-left font-mono text-primary underline underline-offset-2 [font-size:inherit] hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
          data-action="goto-symbol"
          :data-symbol="piece.symbol"
          :aria-label="`${piece.symbol}: 코드 ${piece.line}번째 줄로 가기`"
          @click="emit('goto-line', piece.line)"
        >
          {{ piece.text }}</button
        ><code v-else-if="piece.code" class="font-mono text-[0.92em]">{{ piece.text }}</code
        ><template v-else>{{ piece.text }}</template></template
      >
    </p>

    <!-- UX-7 AC13: 문단마다 반복되던 고치기·틀렸어요는 마우스를 올리거나 포커스할 때만 보인다 (마우스가 없는 터치 화면은 늘 보임).
         고친 문단·신고 중이면 늘 보인다 -->
    <div
      v-if="paragraph && !editing"
      class="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-text-muted"
      :class="
        edited || reporting
          ? ''
          : '[@media(hover:hover)]:opacity-0 group-hover/para:opacity-100 group-focus-within/para:opacity-100'
      "
      data-role="paragraph-actions"
    >
      <span v-if="edited" class="font-semibold" data-mark="edited">작성자 수정</span>
      <button
        v-if="edited"
        type="button"
        class="cursor-pointer underline"
        :aria-pressed="showOriginal ? 'true' : 'false'"
        data-action="toggle-original"
        @click="showOriginal = !showOriginal"
      >
        {{ showOriginal ? '고친 글 보기' : '원본 보기' }}
      </button>
      <button
        v-if="owner"
        type="button"
        class="cursor-pointer underline"
        data-action="edit-paragraph"
        @click="startEdit"
      >
        고치기
      </button>
      <button
        v-if="owner && edited"
        type="button"
        class="cursor-pointer underline disabled:cursor-not-allowed"
        :disabled="saving"
        data-action="revert-paragraph"
        @click="revert"
      >
        되돌리기
      </button>
      <button
        v-if="member"
        type="button"
        class="cursor-pointer underline"
        :aria-expanded="reporting ? 'true' : 'false'"
        data-action="report-paragraph"
        @click="toggleReport"
      >
        {{ paragraph.myReport ? '신고함 · 이유 바꾸기' : '틀렸어요' }}
      </button>
    </div>

    <p
      v-if="owner && paragraph.memo && !editing"
      class="rounded-sm bg-bg px-2 py-1 text-sm text-text-muted"
      data-section="paragraph-memo"
    >
      메모: {{ paragraph.memo }}
    </p>

    <div
      v-if="reporting"
      class="flex flex-wrap items-center gap-2"
      role="group"
      aria-label="틀린 이유"
      data-section="report-reasons"
    >
      <BaseButton
        v-for="reason in REPORT_REASONS"
        :key="reason.value"
        type="button"
        variant="secondary"
        size="sm"
        :aria-pressed="paragraph.myReport === reason.value ? 'true' : 'false'"
        :data-reason="reason.value"
        @click="chooseReason(reason.value)"
      >
        {{ reason.label }}
      </BaseButton>
    </div>

    <p v-if="thanks" class="text-xs text-success" role="status" data-message="report-thanks">
      {{ thanks }}
    </p>
    <p v-if="error" class="text-xs text-danger" role="alert" data-error="paragraph">{{ error }}</p>
  </div>
</template>
