<script setup>
// 코드 상자 (WP-13b J1 AC13): 언어 이름 · 가로 스크롤 · 복사 버튼. 흐름 재생(replay/ShikiCode)과 별개다.
// lang이 Shiki가 아는 언어면 토큰을 <span>으로 그려 색을 칠하고(v-html 없음), 모르거나 못 불러오면 색 없이 글자 그대로 보인다.
import { onBeforeUnmount, ref, watch } from 'vue'
import { useShiki } from '@/composables/useShiki'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  code: { type: String, required: true },
  /** Shiki 언어 (utils/shikiLang.js·postBlocks fenceLang 결과). null이면 색 없음 */
  lang: { type: String, default: null },
  /** 머리에 보일 언어 이름 */
  label: { type: String, default: '' },
  /** 긴 줄을 자르지 않고 접는다 (퀴즈의 짧은 근거 코드) */
  wrap: { type: Boolean, default: false },
})

const COPIED_MS = 2000

const { tokenize } = useShiki()
const latest = useLatestRequest()
const rows = ref(null)
const copied = ref(false)
const failed = ref(false)
let timer = null
let warned = false

watch(
  [() => props.code, () => props.lang],
  async ([code, lang]) => {
    rows.value = null
    if (!lang || !code) {
      latest.invalidate()
      return
    }
    const req = latest.begin()
    try {
      const result = await tokenize(code, lang)
      if (req.isCurrent()) rows.value = result
    } catch (error) {
      if (!req.isCurrent() || warned) return
      warned = true
      console.warn('[CodeBlock] 문법 색을 불러오지 못해 평문으로 보여 줘요.', error)
    }
  },
  { immediate: true },
)

async function copy() {
  failed.value = false
  try {
    await navigator.clipboard.writeText(props.code)
    copied.value = true
    clearTimeout(timer)
    timer = setTimeout(() => (copied.value = false), COPIED_MS)
  } catch {
    copied.value = false
    failed.value = true
  }
}

onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div
    class="min-w-0 overflow-hidden rounded-md bg-night text-night-text [--vn-highlight-line:var(--vn-highlight-night)]"
  >
    <div class="flex items-center gap-2 ps-5 pe-2 pt-2 text-sm">
      <span class="me-auto font-mono text-xs text-night-muted" data-role="code-lang">
        {{ label || '코드' }}
      </span>
      <span v-if="failed" class="text-danger" role="alert">복사하지 못했어요.</span>
      <button
        type="button"
        class="min-h-11 cursor-pointer rounded-full border-0 bg-night-2 px-4 text-sm font-semibold text-night-text transition-colors hover:bg-night-line focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
        data-action="copy-code"
        @click="copy"
      >
        {{ copied ? '복사됨' : '복사' }}
      </button>
    </div>
    <pre
      class="m-0 overflow-x-auto px-5 pt-1 pb-5 font-mono text-sm leading-relaxed"
      :class="
        wrap
          ? 'wrap-anywhere whitespace-pre-wrap'
          : 'whitespace-pre max-sm:wrap-anywhere max-sm:whitespace-pre-wrap'
      "
    ><code><template v-if="rows"><span
      v-for="(row, r) in rows"
      :key="r"
      class="block"
    ><span
      v-for="(token, t) in row"
      :key="t"
      class="code-token"
      data-token
      :style="token.htmlStyle"
    >{{ token.content }}</span><template v-if="row.length === 0">{{ ' ' }}</template></span></template><template v-else>{{ code }}</template></code></pre>
  </div>
</template>

<style scoped>
/* 코드 하이라이트는 토큰으로 안 되어 scoped 예외 (frontend/CLAUDE.md).
   UX-18: 코드 상자 바탕이 모드를 따라가므로 구문 색도 모드에 맞춘다 */
.code-token {
  color: var(--shiki-light);
}

:global(.dark .code-token) {
  color: var(--shiki-dark);
}
</style>
