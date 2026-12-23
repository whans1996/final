<script setup>
// 리뷰 작성·수정 폼 (F-11 AC15·AC16). 별을 고르고 내용(앞뒤 공백 제외 1~200자)을 입력해야 제출할 수 있다.
import { computed, ref } from 'vue'
import StarRating from '@/components/concept/StarRating.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const MAX_LENGTH = 200

const props = defineProps({
  /** 수정이면 기존 값 { rating, content } */
  initial: { type: Object, default: null },
  submitLabel: { type: String, default: '등록' },
  submitting: { type: Boolean, default: false },
  /** 서버 details (필드별 사유) */
  errors: { type: Object, default: () => ({}) },
  /** 필드에 묶이지 않는 서버 message */
  error: { type: String, default: '' },
  cancellable: { type: Boolean, default: false },
})
const emit = defineEmits(['submit', 'cancel'])

const rating = ref(props.initial?.rating ?? null)
const content = ref(props.initial?.content ?? '')

const canSubmit = computed(
  () => rating.value !== null && content.value.trim().length > 0 && !props.submitting,
)

function onSubmit() {
  if (!canSubmit.value) return
  emit('submit', { rating: rating.value, content: content.value.trim() })
}
</script>

<template>
  <form class="grid min-w-0 gap-2" novalidate @submit.prevent="onSubmit">
    <StarRating v-model="rating" />
    <p v-if="errors.rating" class="m-0 text-sm text-danger" data-error="rating">
      {{ errors.rating }}
    </p>

    <label class="block">
      <span class="sr-only">리뷰 내용</span>
      <textarea
        v-model="content"
        name="content"
        rows="3"
        :maxlength="MAX_LENGTH"
        placeholder="이 카드가 이해에 도움이 됐나요?"
        class="rounded-sm border-2 border-border-input bg-bg px-4.5 py-4 box-border w-full resize-y text-text"
      />
    </label>
    <div class="flex justify-between gap-2">
      <p v-if="errors.content" class="m-0 text-sm text-danger" data-error="content">
        {{ errors.content }}
      </p>
      <span class="ms-auto text-sm text-text-muted" data-role="count"
        >{{ content.length }}/{{ MAX_LENGTH }}</span
      >
    </div>

    <p v-if="error" class="m-0 text-danger" role="alert">{{ error }}</p>

    <div class="flex justify-end gap-2">
      <BaseButton
        v-if="cancellable"
        variant="secondary"
        size="sm"
        data-action="cancel"
        @click="emit('cancel')"
      >
        취소
      </BaseButton>
      <BaseButton type="submit" size="sm" data-action="submit" :disabled="!canSubmit">
        {{ submitLabel }}
      </BaseButton>
    </div>
  </form>
</template>
