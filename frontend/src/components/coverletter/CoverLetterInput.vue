<script setup>
// 자소서 입력 (WP-9 AC22). 글자 수 n / 3000·문장 수(서버와 같은 규칙으로 나눔), 원문 저장(기본 꺼짐), 외부 LLM 전송 동의,
// 고지(P5), 남은 횟수. 동의가 꺼졌거나 길이가 맞지 않거나 오늘 횟수를 다 썼거나 AI를 잠시 멈췄으면 버튼을 끈다.
// 문장 40개 초과는 서버가 details.text로 알린다 (fieldErrors). 화면에서도 미리 알린다.
import { computed } from 'vue'
import { MAX_SENTENCES, TEXT_MAX, TEXT_MIN } from '@/api/coverLetters'
import { useAiUsageStore } from '@/stores/aiUsage'
import { splitSentences, textLength } from '@/utils/coverLetterLabels'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const text = defineModel('text', { type: String, default: '' })
const saveOriginal = defineModel('saveOriginal', { type: Boolean, default: false })
const consent = defineModel('consent', { type: Boolean, default: false })

const props = defineProps({
  submitting: { type: Boolean, default: false },
  /** 서버 400 details ({ text, consent, mode }) */
  fieldErrors: { type: Object, default: () => ({}) },
})

const emit = defineEmits(['submit'])

const aiUsage = useAiUsageStore()

const length = computed(() => textLength(text.value))
const sentenceCount = computed(() => splitSentences(text.value).length)
const lengthHint = computed(() => {
  if (length.value === 0) return ''
  if (length.value < TEXT_MIN) return `자소서는 ${TEXT_MIN}자 이상이어야 해요`
  if (length.value > TEXT_MAX) return `자소서는 ${TEXT_MAX}자 이하여야 해요`
  if (sentenceCount.value > MAX_SENTENCES) return `문장이 ${MAX_SENTENCES}개를 넘어요`
  return ''
})
const textError = computed(() => lengthHint.value || props.fieldErrors.text || '')
const blocked = computed(() => aiUsage.isBlocked('COVER_LETTER'))
const canSubmit = computed(
  () =>
    consent.value &&
    !blocked.value &&
    length.value >= TEXT_MIN &&
    length.value <= TEXT_MAX &&
    sentenceCount.value <= MAX_SENTENCES,
)
</script>

<template>
  <div class="flex flex-col gap-4" data-section="cover-letter-input">
    <div class="flex flex-col gap-2">
      <label for="cover-letter-text" class="font-semibold">자소서</label>
      <textarea
        id="cover-letter-text"
        v-model="text"
        rows="10"
        class="w-full rounded-sm border border-border bg-surface px-3 py-2 text-text"
        :aria-invalid="textError ? 'true' : undefined"
        aria-describedby="cover-letter-counts cover-letter-text-hint"
        placeholder="확인할 자소서 문단을 붙여 넣어 주세요. 문장마다 내 코드에서 근거를 찾아요."
        data-input="text"
      />
      <p id="cover-letter-counts" class="m-0 flex gap-3 font-mono text-xs text-text-muted">
        <span data-count="chars">{{ length }} / {{ TEXT_MAX }}</span>
        <span data-count="sentences">문장 {{ sentenceCount }}개</span>
      </p>
      <p id="cover-letter-text-hint" class="m-0 text-sm text-danger" data-hint="text">
        {{ textError }}
      </p>
    </div>

    <label class="flex items-start gap-2">
      <input v-model="saveOriginal" type="checkbox" class="mt-1" data-input="save-original" />
      <span class="flex flex-col">
        <span>원문 저장</span>
        <span class="text-sm text-text-muted">끄면 확인이 끝난 뒤 원문을 지워요</span>
      </span>
    </label>

    <label class="flex items-start gap-2">
      <input v-model="consent" type="checkbox" class="mt-1" data-input="consent" />
      <span>자소서가 AI(외부 LLM)로 보내져요. 결과는 나만 봐요</span>
    </label>
    <p v-if="fieldErrors.consent" class="m-0 text-sm text-danger" data-hint="consent">
      {{ fieldErrors.consent }}
    </p>

    <p class="m-0 text-sm text-text-muted" data-notice="limits">
      AI 확인은 틀릴 수 있어요. 문장을 고쳐 주거나 대신 쓰지 않아요
    </p>

    <div class="flex flex-col items-start gap-2">
      <BaseButton
        :loading="submitting"
        :disabled="!canSubmit"
        aria-describedby="cover-letter-remaining"
        data-action="submit"
        @click="emit('submit')"
      >
        확인하기
      </BaseButton>
      <AiRemainingNote id="cover-letter-remaining" kind="COVER_LETTER" fresh />
    </div>
  </div>
</template>
