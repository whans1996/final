<script setup>
// 소개 스크립트 하나 (I-2 AC15): 본문, 글자 수·읽는 시간(초당 5자), 복사. 본문은 텍스트로만 넣는다.
// WP-9 AC40(I7): "고치기"로 글을 고쳐 저장하면 "내가 고친 글" 배지와 "AI 원본 보기"·"AI 원본으로 되돌리기"(확인창)가 생긴다.
// 저장·되돌리기는 부모(PitchTab)가 API로 한다 (30초·2분 소개를 함께 보내므로).
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useSessionDraft } from '@/composables/useSessionDraft'
import { readingSeconds } from '@/utils/pitchFormat'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'

const COPIED = '복사했어요'
const COPY_FAILED = '복사하지 못했어요. 직접 선택해 복사해 주세요.'

const props = defineProps({
  title: { type: String, required: true },
  /** 지금 보이는 글 (고친 글이 있으면 고친 글) */
  text: { type: String, required: true },
  /** AI 원본. 고친 글이 있을 때 "AI 원본 보기"에 쓴다 */
  original: { type: String, default: null },
  edited: { type: Boolean, default: false },
  /** 고칠 수 있는 최대 글자 수. 0이면 고치기 버튼이 없다 */
  max: { type: Number, default: 0 },
  saving: { type: Boolean, default: false },
  saveError: { type: String, default: '' },
  /** 다른 카드를 저장하거나 되돌리는 중이면 참. 저장·되돌리기는 두 글을 함께 바꾸므로 앞 요청이 끝난 뒤에만 받는다 (Codex 리뷰) */
  locked: { type: Boolean, default: false },
  /** 고치던 글을 둘 sessionStorage 키 (회원·분석·소개 종류). 비우면 두지 않는다 */
  draftKey: { type: String, default: '' },
})

const emit = defineEmits(['save', 'reset'])

const copyMessage = ref('')
const copyFailed = ref(false)
let timer = null

const seconds = computed(() => readingSeconds(props.text))

async function copy() {
  clearTimeout(timer)
  try {
    if (!navigator.clipboard?.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(props.text)
    copyFailed.value = false
    copyMessage.value = COPIED
    timer = setTimeout(() => {
      copyMessage.value = ''
    }, 2000)
  } catch {
    copyFailed.value = true
    copyMessage.value = COPY_FAILED
  }
}

onBeforeUnmount(() => clearTimeout(timer))

// 고치기. 고치던 글은 탭·화면을 옮겨 카드가 사라졌다 와도 이어 고치게 둔다. 저장된 글과 같으면 둘 것이 없다
const kept = props.draftKey ? useSessionDraft(() => props.draftKey) : null
if (kept?.text.value.trim() === props.text.trim()) kept.discard()
const draft = ref(kept?.text.value ?? '')
const editing = ref(props.max > 0 && draft.value !== '')
watch(draft, (value) => {
  if (kept) kept.text.value = value.trim() === props.text.trim() ? '' : value
})
const draftLength = computed(() => [...draft.value.trim()].length)
const draftValid = computed(() => draftLength.value >= 1 && draftLength.value <= props.max)

function startEdit() {
  draft.value = props.text
  editing.value = true
}

function stopEdit() {
  kept?.discard()
  editing.value = false
}

// 보낸 초안. 저장을 기다리는 동안 더 고쳤으면 저장 뒤에도 편집 칸을 닫지 않는다 (Codex 리뷰)
let sentDraft = null

function save() {
  if (!draftValid.value || props.locked) return
  sentDraft = draft.value.trim()
  emit('save', sentDraft)
}

// 저장이 끝났고(saving true → false) 오류가 없으며 보낸 초안 그대로면 편집을 닫는다. 같은 글을 다시 저장해 text가 그대로여도 닫힌다
watch(
  () => props.saving,
  (now, before) => {
    if (before && !now && !props.saveError && draft.value.trim() === sentDraft) {
      stopEdit()
    }
  },
)

const originalOpen = ref(false)
const resetOpen = ref(false)

function confirmReset() {
  resetOpen.value = false
  if (props.locked) return
  emit('reset')
}
</script>

<template>
  <article class="flex min-w-0 flex-col gap-4 rounded-md bg-surface p-5 sm:p-7">
    <header class="flex flex-wrap items-center gap-x-3 gap-y-1">
      <h3 class="text-lg font-bold">{{ title }}</h3>
      <BaseBadge v-if="edited" data-badge="edited">내가 고친 글</BaseBadge>
      <span v-if="!editing" class="ms-auto text-sm text-text-muted" data-meta
        >{{ text.length }}자 · 약 {{ seconds }}초</span
      >
    </header>

    <template v-if="editing">
      <textarea
        v-model="draft"
        rows="8"
        class="motion-drop block w-full resize-y rounded-sm border-2 border-border-input bg-bg px-4.5 py-3.5 text-base leading-relaxed focus-visible:outline-3 focus-visible:outline-primary"
        :aria-label="`${title} 고치기`"
        data-input="script"
      />
      <p class="m-0 text-sm text-text-muted" data-meta="draft">
        {{ draftLength }} / {{ max }}자 · 약 {{ readingSeconds(draft) }}초
      </p>
      <p v-if="saveError" class="m-0 text-sm text-danger" role="alert" data-error="save">
        {{ saveError }}
      </p>
      <div class="flex items-center gap-3">
        <BaseButton
          size="sm"
          :disabled="!draftValid || locked"
          :loading="saving"
          data-action="save"
          @click="save"
        >
          저장
        </BaseButton>
        <BaseButton variant="ghost" size="sm" data-action="cancel" @click="stopEdit">
          취소
        </BaseButton>
      </div>
    </template>
    <p v-else class="m-0 text-[17px] leading-[1.8] whitespace-pre-line wrap-anywhere" data-script>
      {{ text }}
    </p>

    <div v-if="!editing" class="mt-auto flex flex-wrap items-center gap-2 pt-1">
      <BaseButton
        v-if="max > 0"
        variant="secondary"
        size="sm"
        data-action="edit"
        @click="startEdit"
      >
        고치기
      </BaseButton>
      <BaseButton variant="secondary" size="sm" data-action="copy" @click="copy">복사</BaseButton>
    </div>

    <p
      v-if="copyMessage"
      :class="copyFailed ? 'text-sm text-danger' : 'text-sm text-success'"
      role="status"
      data-message="copy"
    >
      {{ copyMessage }}
    </p>

    <template v-if="edited && !editing">
      <BaseDisclosure v-model:open="originalOpen" label="AI 원본 보기" data-disclosure="original">
        <p class="whitespace-pre-line text-text-muted wrap-anywhere" data-original>
          {{ original }}
        </p>
      </BaseDisclosure>
      <BaseButton
        variant="ghost"
        size="sm"
        class="-ms-4 self-start"
        :disabled="locked"
        data-action="reset"
        @click="resetOpen = true"
      >
        AI 원본으로 되돌리기
      </BaseButton>
      <ConfirmDialog
        v-model:open="resetOpen"
        title="AI 원본으로 되돌릴까요?"
        message="고친 30초·2분 소개가 모두 지워지고 AI가 만든 글로 돌아가요."
        confirm-label="되돌리기"
        danger
        @confirm="confirmReset"
      />
    </template>
  </article>
</template>
