<script>
// 불러오기 실패 경고는 컴포넌트가 몇 개든 한 번만 (AC6)
let warned = false
</script>

<script setup>
// 문법 색이 칠해진 코드 상자 (U-1a AC5·AC6). 줄 구조는 analysis/CodeViewer와 같다 (data-line, 줄 번호 aria-hidden,
// 범위 줄 data-highlighted + bg-highlight-line). 토큰은 span으로 그리고 v-html을 쓰지 않는다.
// 코드 창 바탕이 모드를 따라가므로(UX-18) 색도 Shiki 토큰의 --shiki-light·--shiki-dark를 모드에 맞춰 쓴다 (아래 scoped 스타일).
// Shiki를 아직 못 불러왔거나 실패하면 같은 구조의 평문으로 그리고, 형광펜·스크롤은 그대로 한다.
// CodeViewer와 달리 상자 안에서 세로로도 스크롤하고(max-h), 범위 첫 줄을 상자 가운데로 옮긴다.
// animate가 true면 형광펜을 0.3초 동안 왼쪽에서 오른쪽으로 칠하고 smooth로 스크롤한다 (reduced-motion이면 부르는 쪽이 false).
// foldLines가 N(>0)이면 1~N줄(라이선스 머리 주석)을 한 줄 버튼으로 접는다 (LP-1 AC5). 줄 번호는 원문 그대로이고,
// 다른 내용으로 바뀌면 다시 접으며, 형광펜 범위가 접힌 줄과 겹치면 자동으로 펼친다. 원문 내용은 지우지 않는다.
// WP-5 AC13(N14): 1,500줄을 넘으면 Shiki를 부르지 않고 평문으로, 3,000줄을 넘으면 앞 3,000줄(또는 형광펜 첫 줄 앞뒤 1,500줄)만 그린다.
import { computed, nextTick, ref, useId, watch } from 'vue'
import { useShiki } from '@/composables/useShiki'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { shikiLang } from '@/utils/shikiLang'
import { codeWindow, plainOnly } from '@/utils/codeWindow'

const props = defineProps({
  content: { type: String, default: '' },
  path: { type: String, default: '' },
  highlight: { type: Object, default: null },
  label: { type: String, default: '코드' },
  animate: { type: Boolean, default: false },
  foldLines: { type: Number, default: 0 },
})

const { tokenize } = useShiki()
const latest = useLatestRequest()
const root = ref(null)
const tokens = ref(null)

const lines = computed(() => {
  const all = props.content.split('\n')
  // 파일 끝 줄바꿈 때문에 생기는 마지막 빈 줄은 보여 주지 않는다
  if (all.length > 1 && all[all.length - 1] === '') all.pop()
  return all
})

const range = computed(() => {
  const h = props.highlight
  if (!h || !Number.isInteger(h.start) || !Number.isInteger(h.end)) return null
  return h.start >= 1 && h.start <= h.end && h.end <= lines.value.length ? h : null
})

// 줄마다 토큰 배열. 토큰이 없거나 줄 수가 어긋나면 그 줄은 평문 한 조각
const rows = computed(() =>
  lines.value.map((text, index) => {
    const lineTokens = tokens.value?.[index]
    return lineTokens?.length ? lineTokens : null
  }),
)

// 접을 줄 수. 0이거나 파일 전체 이상이면 접지 않는다
const foldCount = computed(() => {
  const n = props.foldLines
  return Number.isInteger(n) && n > 0 && n < lines.value.length ? n : 0
})
const folded = ref(true)
const foldId = `shiki-fold-${useId()}`

watch([() => props.content, foldCount], () => {
  folded.value = true
})
watch(
  [range, foldCount, () => props.content],
  () => {
    if (range.value && range.value.start <= foldCount.value) folded.value = false
  },
  { immediate: true },
)

const view = computed(() => codeWindow(lines.value.length, range.value?.start ?? null))

// 그릴 줄 (원문 줄 번호 no). 접혀 있으면 머리 주석 줄을 뺀다
const shown = computed(() => {
  const from = Math.max(folded.value ? foldCount.value : 0, view.value.from - 1)
  return lines.value.slice(from, view.value.to).map((text, i) => ({ no: from + i + 1, text }))
})

function highlighted(lineNo) {
  return range.value !== null && lineNo >= range.value.start && lineNo <= range.value.end
}

watch(
  [() => props.content, () => props.path],
  async ([content, path]) => {
    tokens.value = null
    const lang = shikiLang(path)
    if (!lang || !content || plainOnly(lines.value.length)) {
      latest.invalidate()
      return
    }
    const req = latest.begin()
    try {
      const result = await tokenize(content, lang)
      if (req.isCurrent()) tokens.value = result
    } catch (error) {
      if (!req.isCurrent()) return
      if (!warned) {
        warned = true
        console.warn('[ShikiCode] 문법 색을 불러오지 못해 평문으로 보여 줘요.', error)
      }
    }
  },
  { immediate: true },
)

watch(
  [range, lines, folded],
  async () => {
    await nextTick()
    const box = root.value
    if (!box?.scrollTo) return
    const behavior = props.animate ? 'smooth' : 'auto'
    const line = range.value ? box.querySelector(`[data-line="${range.value.start}"]`) : null
    const top = line ? Math.max(0, line.offsetTop - (box.clientHeight - line.offsetHeight) / 2) : 0
    box.scrollTo({ top, behavior })
  },
  { immediate: true, flush: 'post' },
)
</script>

<template>
  <div
    ref="root"
    class="relative max-h-[28rem] max-w-full overflow-auto rounded-md bg-night text-night-text [--vn-highlight-line:var(--vn-highlight-night)]"
    role="region"
    data-code-box
    :aria-label="label"
    tabindex="0"
  >
    <button
      v-if="foldCount"
      type="button"
      class="flex w-full items-center gap-2 border-b border-night-line px-4 py-1.5 text-left font-mono text-xs text-night-muted hover:bg-night-2 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
      data-action="toggle-fold"
      :aria-expanded="folded ? 'false' : 'true'"
      :aria-controls="foldId"
      @click="folded = !folded"
    >
      <span aria-hidden="true">{{ folded ? '▸' : '▾' }}</span>
      <span>라이선스 머리 주석 {{ foldCount }}줄{{ folded ? '' : ' 접기' }}</span>
    </button>
    <p
      v-if="view.notice"
      class="m-0 border-b border-night-line px-4 py-1.5 font-mono text-xs text-night-muted"
      data-message="code-window"
    >
      {{ view.notice }}
    </p>
    <pre
      :id="foldId"
      class="m-0 py-3 font-mono text-sm leading-relaxed break-normal whitespace-pre"
    ><code><span
      v-for="line in shown"
      :key="line.no"
      class="block pr-4"
      :class="{
        'bg-highlight-line': highlighted(line.no),
        'shadow-[inset_3px_0_0_var(--vn-way)]': highlighted(line.no),
        'replay-sweep': animate && highlighted(line.no),
      }"
      :data-line="line.no"
      :data-highlighted="highlighted(line.no) ? 'true' : undefined"
    ><span
      class="mr-3 inline-block min-w-[3.5em] border-r border-night-line pr-2 text-right text-night-muted select-none"
      aria-hidden="true"
    >{{ line.no }}</span><template v-if="rows[line.no - 1]"><span
      v-for="(token, t) in rows[line.no - 1]"
      :key="t"
      class="shiki-token"
      data-token
      :style="token.htmlStyle"
    >{{ token.content }}</span></template><template v-else>{{ line.text || ' ' }}</template></span></code></pre>
  </div>
</template>

<style scoped>
/* 코드 하이라이트·애니메이션은 토큰으로 안 되어 scoped 예외 (frontend/CLAUDE.md) */
.shiki-token {
  color: var(--shiki-light);
}

:global(.dark) .shiki-token {
  color: var(--shiki-dark);
}

.replay-sweep {
  background-color: transparent;
  background-image: linear-gradient(var(--vn-highlight-line), var(--vn-highlight-line));
  background-repeat: no-repeat;
  background-size: 100% 100%;
  animation: replay-sweep 0.3s ease-out both;
}

@keyframes replay-sweep {
  from {
    background-size: 0% 100%;
  }
}

@media (prefers-reduced-motion: reduce) {
  .replay-sweep {
    animation: none;
  }
}
</style>
