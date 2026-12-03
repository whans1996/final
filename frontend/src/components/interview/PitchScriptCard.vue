<script setup>
// 소개 스크립트 하나 (I-2 AC15): 본문, 글자 수·읽는 시간(초당 5자), 복사. 본문은 텍스트로만 넣는다.
import { computed, onBeforeUnmount, ref } from 'vue'
import { readingSeconds } from '@/utils/pitchFormat'
import BaseButton from '@/components/common/BaseButton.vue'

const COPIED = '복사했어요'
const COPY_FAILED = '복사하지 못했어요. 직접 선택해 복사해 주세요.'

const props = defineProps({
  title: { type: String, required: true },
  text: { type: String, required: true },
})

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
</script>

<template>
  <article class="flex min-w-0 flex-col gap-3 rounded-md border border-border bg-surface p-4">
    <header class="flex flex-wrap items-center justify-between gap-2">
      <h3 class="text-base font-semibold">{{ title }}</h3>
      <div class="flex items-center gap-3">
        <span class="text-sm text-text-muted" data-meta
          >{{ text.length }}자 · 약 {{ seconds }}초</span
        >
        <BaseButton variant="secondary" size="sm" data-action="copy" @click="copy">
          복사
        </BaseButton>
      </div>
    </header>
    <p class="whitespace-pre-line wrap-anywhere" data-script>{{ text }}</p>
    <p
      v-if="copyMessage"
      :class="copyFailed ? 'text-sm text-danger' : 'text-sm text-success'"
      role="status"
      data-message="copy"
    >
      {{ copyMessage }}
    </p>
  </article>
</template>
