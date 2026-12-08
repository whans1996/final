<script setup>
// 줄 번호가 붙은 코드 상자 (F-06 6절). 하이라이트 라이브러리는 쓰지 않는다.
// 긴 줄은 이 상자 안에서만 가로 스크롤한다 (375px에서 페이지 가로 스크롤 없음, NF-02).
// highlight({ start, end })가 파일 줄 수 안이면 그 줄들을 형광펜 색으로 칠하고 첫 줄을 화면 가운데로 스크롤한다.
// 범위가 줄 수를 넘으면 강조하지 않는다 (I-1a AC15).
// WP-5 AC10(C1·P2): 강조한 줄은 왼쪽 3px 잉크 줄을 긋고, 스크롤한 뒤 포커스를 첫 줄로 옮긴다 (키보드·화면 읽기 프로그램이 그 줄부터 읽는다).
// scrollReady가 false면 스크롤을 미룬다: 위쪽 레이아웃(모바일에서 코드 위에 쌓이는 파일 목록)이 아직 그려지지 않았으면
// 지금 스크롤해도 나중에 코드가 아래로 밀려나기 때문이다. true가 되는 순간 스크롤한다.
// WP-5 AC13: 3,000줄을 넘는 파일은 앞 3,000줄(강조 첫 줄이 그 뒤면 앞뒤 1,500줄 창)만 그리고 안내 한 줄을 보인다 (utils/codeWindow.js).
import { computed, nextTick, ref, watch } from 'vue'
import { codeWindow } from '@/utils/codeWindow'

const props = defineProps({
  content: { type: String, default: '' },
  label: { type: String, default: '코드' },
  highlight: { type: Object, default: null },
  scrollReady: { type: Boolean, default: true },
})

const root = ref(null)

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

const view = computed(() => codeWindow(lines.value.length, range.value?.start ?? null))
const shown = computed(() =>
  lines.value.slice(view.value.from - 1, view.value.to).map((text, i) => ({
    no: view.value.from + i,
    text,
  })),
)

function highlighted(lineNo) {
  return range.value !== null && lineNo >= range.value.start && lineNo <= range.value.end
}

// 범위·내용이 실제로 바뀔 때만 스크롤·포커스한다. 부모가 같은 lines로 새 객체를 만들어도(다른 쿼리 변경) 다시 옮기지 않는다 (WP-5 리뷰)
const rangeKey = computed(() => (range.value ? `${range.value.start}-${range.value.end}` : null))
let moved = { key: null, content: null }

watch(
  [rangeKey, () => props.content, () => props.scrollReady],
  async ([key, content, ready]) => {
    if (!key || !ready) return
    if (moved.key === key && moved.content === content) return
    moved = { key, content }
    await nextTick()
    const first = root.value?.querySelector(`[data-line="${range.value.start}"]`)
    first?.scrollIntoView?.({ block: 'center' })
    first?.focus?.({ preventScroll: true })
  },
  { immediate: true, flush: 'post' },
)
</script>

<template>
  <div
    ref="root"
    class="max-w-full overflow-x-auto rounded-md border border-border bg-code-bg text-code-text"
    role="region"
    :aria-label="label"
    tabindex="0"
  >
    <p
      v-if="view.notice"
      class="m-0 border-b border-border px-4 py-1.5 font-mono text-xs text-text-muted"
      data-message="code-window"
    >
      {{ view.notice }}
    </p>
    <pre class="m-0 py-3 font-mono text-sm leading-relaxed break-normal whitespace-pre"><code><span
      v-for="line in shown"
      :key="line.no"
      class="block pr-4 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
      :class="{
        'bg-highlight-line': highlighted(line.no),
        'border-l-[3px] border-text': highlighted(line.no),
      }"
      :data-line="line.no"
      :tabindex="range && line.no === range.start ? -1 : undefined"
      :data-highlighted="highlighted(line.no) ? 'true' : undefined"
    ><span
      class="mr-3 inline-block min-w-[3.5em] border-r border-border pr-2 text-right text-text-muted select-none"
      aria-hidden="true"
    >{{ line.no }}</span>{{ line.text || ' ' }}</span></code></pre>
  </div>
</template>
