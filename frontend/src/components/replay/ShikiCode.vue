<script>
// 불러오기 실패 경고는 컴포넌트가 몇 개든 한 번만 (AC6)
let warned = false
</script>

<script setup>
// 문법 색이 칠해진 코드 상자 (U-1a AC5·AC6). 줄 구조는 analysis/CodeViewer와 같다 (data-line, 줄 번호 aria-hidden,
// 범위 줄 data-highlighted + bg-highlight). 토큰은 span으로 그리고 v-html을 쓰지 않는다.
// 색은 Shiki 토큰의 --shiki-light·--shiki-dark 변수를 .dark에서 바꿔 쓴다 (아래 scoped 스타일).
// Shiki를 아직 못 불러왔거나 실패하면 같은 구조의 평문으로 그리고, 형광펜·스크롤은 그대로 한다.
// CodeViewer와 달리 상자 안에서 세로로도 스크롤하고(max-h), 범위 첫 줄을 상자 가운데로 옮긴다.
// animate가 true면 형광펜을 0.3초 동안 왼쪽에서 오른쪽으로 칠하고 smooth로 스크롤한다 (reduced-motion이면 부르는 쪽이 false).
import { computed, nextTick, ref, watch } from 'vue'
import { useShiki } from '@/composables/useShiki'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { shikiLang } from '@/utils/shikiLang'

const props = defineProps({
  content: { type: String, default: '' },
  path: { type: String, default: '' },
  highlight: { type: Object, default: null },
  label: { type: String, default: '코드' },
  animate: { type: Boolean, default: false },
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

function highlighted(lineNo) {
  return range.value !== null && lineNo >= range.value.start && lineNo <= range.value.end
}

watch(
  [() => props.content, () => props.path],
  async ([content, path]) => {
    tokens.value = null
    const lang = shikiLang(path)
    if (!lang || !content) {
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
        console.warn('[ShikiCode] 문법 색을 불러오지 못해 평문으로 보여 줍니다.', error)
      }
    }
  },
  { immediate: true },
)

watch(
  [range, lines],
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
    class="relative max-h-[28rem] max-w-full overflow-auto rounded-md border border-border bg-code-bg text-code-text"
    role="region"
    data-code-box
    :aria-label="label"
    tabindex="0"
  >
    <pre class="m-0 py-3 font-mono text-sm leading-relaxed break-normal whitespace-pre"><code><span
      v-for="(text, index) in lines"
      :key="index"
      class="block pr-4"
      :class="{
        'bg-highlight': highlighted(index + 1),
        'replay-sweep': animate && highlighted(index + 1),
      }"
      :data-line="index + 1"
      :data-highlighted="highlighted(index + 1) ? 'true' : undefined"
    ><span
      class="mr-3 inline-block min-w-[3.5em] border-r border-border pr-2 text-right text-text-muted select-none"
      aria-hidden="true"
    >{{ index + 1 }}</span><template v-if="rows[index]"><span
      v-for="(token, t) in rows[index]"
      :key="t"
      class="shiki-token"
      data-token
      :style="token.htmlStyle"
    >{{ token.content }}</span></template><template v-else>{{ text || ' ' }}</template></span></code></pre>
  </div>
</template>

<style scoped>
/* 코드 하이라이트·애니메이션은 토큰으로 안 되어 scoped 예외 (frontend/CLAUDE.md) */
.shiki-token {
  color: var(--shiki-light);
}

:root.dark .shiki-token {
  color: var(--shiki-dark);
}

.replay-sweep {
  background-color: transparent;
  background-image: linear-gradient(var(--color-highlight), var(--color-highlight));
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
