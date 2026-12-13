<script setup>
// 예제 코드 + 복사 버튼 (F-10 AC9). 복사하면 2초간 "복사됨", 실패하면 안내를 보여 준다.
import { onBeforeUnmount, ref } from 'vue'

const props = defineProps({
  code: { type: String, required: true },
})

const COPIED_MS = 2000

const copied = ref(false)
const failed = ref(false)
let timer = null

async function copy() {
  failed.value = false
  try {
    await navigator.clipboard.writeText(props.code)
    copied.value = true
    clearTimeout(timer)
    timer = setTimeout(() => {
      copied.value = false
    }, COPIED_MS)
  } catch {
    copied.value = false
    failed.value = true
  }
}

onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div class="min-w-0 rounded-sm border border-border bg-code-bg text-code-text">
    <div class="flex items-center justify-end gap-2 px-3 pt-2 text-sm">
      <span v-if="failed" class="text-danger" role="alert">복사하지 못했습니다.</span>
      <button
        type="button"
        class="cursor-pointer rounded-sm border border-border bg-surface px-3 py-1 text-text hover:bg-bg focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
        data-action="copy-code"
        @click="copy"
      >
        {{ copied ? '복사됨' : '복사' }}
      </button>
    </div>
    <pre class="m-0 overflow-x-auto p-3 text-sm leading-normal"><code>{{ code }}</code></pre>
  </div>
</template>
