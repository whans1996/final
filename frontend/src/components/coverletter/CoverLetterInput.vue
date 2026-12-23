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
      <div class="relative">
        <label for="cover-letter-text" class="sr-only">자소서</label>
        <textarea
          id="cover-letter-text"
          v-model="text"
          rows="8"
          class="block w-full resize-y rounded-sm border-2 border-border-input bg-bg px-4.5 pt-4 pb-14 text-[17px] leading-relaxed text-text placeholder:text-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-primary"
          :aria-invalid="textError ? 'true' : undefined"
          aria-describedby="cover-letter-counts cover-letter-text-hint"
          placeholder="확인할 자소서 문단을 붙여 넣어 주세요. 문장마다 내 코드에서 근거를 찾아요."
          data-input="text"
        />
        <p
          id="cover-letter-counts"
          class="pointer-events-none absolute right-5 bottom-4 m-0 flex gap-3 rounded-[10px] bg-bg px-2 font-num text-sm text-text-muted"
        >
          <span data-count="sentences">문장 {{ sentenceCount }}개</span>
          <span data-count="chars" :class="length > TEXT_MAX ? 'font-semibold text-danger' : ''"
            >{{ length }} / {{ TEXT_MAX }}</span
          >
        </p>
      </div>
      <p
        id="cover-letter-text-hint"
        class="m-0 px-2 text-sm text-danger empty:hidden"
        data-hint="text"
      >
        {{ textError }}
      </p>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-x-8 gap-y-4">
      <div class="flex min-w-0 flex-col">
        <label class="flex min-h-11 cursor-pointer items-center gap-3">
          <input
            v-model="consent"
            type="checkbox"
            class="size-5 shrink-0 accent-primary"
            data-input="consent"
          />
          <span>자소서가 AI(외부 LLM)로 보내져요. 결과는 나만 봐요</span>
        </label>
        <p v-if="fieldErrors.consent" class="m-0 ps-8 text-sm text-danger" data-hint="consent">
          {{ fieldErrors.consent }}
        </p>
        <label class="flex min-h-11 cursor-pointer items-center gap-3">
          <input
            v-model="saveOriginal"
            type="checkbox"
            class="size-5 shrink-0 accent-primary"
            data-input="save-original"
          />
          <span class="flex flex-wrap items-baseline gap-x-2">
            <span>원문 저장</span>
            <span class="text-sm text-text-muted">끄면 확인이 끝난 뒤 원문을 지워요</span>
          </span>
        </label>
      </div>
      <div class="flex flex-wrap items-center gap-x-4 gap-y-2 max-sm:w-full">
        <AiRemainingNote id="cover-letter-remaining" kind="COVER_LETTER" fresh />
        <BaseButton
          class="max-sm:w-full"
          :loading="submitting"
          :disabled="!canSubmit"
          aria-describedby="cover-letter-remaining"
          data-action="submit"
          @click="emit('submit')"
        >
          확인하기
        </BaseButton>
      </div>
    </div>

    <p class="m-0 text-sm text-text-muted" data-notice="limits">
      AI 확인은 틀릴 수 있어요. 문장을 고쳐 주거나 대신 쓰지 않아요
    </p>
  </div>
</template>
