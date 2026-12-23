<script setup>
// 줄 번호가 붙은 코드 상자 (F-06 6절). 하이라이트 라이브러리는 쓰지 않는다.
// 긴 줄은 상자 안에서 줄을 바꾼다 (UX-17: 가로로 밀지 않고 끝까지 읽는다). 이어진 줄은 번호 칸 오른쪽에 맞춘다.
// highlight({ start, end })가 파일 줄 수 안이면 그 줄들을 형광펜 색으로 칠하고 첫 줄을 화면 가운데로 스크롤한다.
// 범위가 줄 수를 넘으면 강조하지 않는다 (I-1a AC15).
// WP-5 AC10(C1·P2): 강조한 줄은 왼쪽 3px 잉크 줄을 긋고, 스크롤한 뒤 포커스를 첫 줄로 옮긴다 (키보드·화면 읽기 프로그램이 그 줄부터 읽는다).
// scrollReady가 false면 스크롤을 미룬다: 위쪽 레이아웃(모바일에서 코드 위에 쌓이는 파일 목록)이 아직 그려지지 않았으면
// 지금 스크롤해도 나중에 코드가 아래로 밀려나기 때문이다. true가 되는 순간 스크롤한다.
// WP-5 AC13: 3,000줄을 넘는 파일은 앞 3,000줄(강조 첫 줄이 그 뒤면 앞뒤 1,500줄 창)만 그리고 안내 한 줄을 보인다 (utils/codeWindow.js).
import { computed, nextTick, ref, watch } from 'vue'
import { codeWindow } from '@/utils/codeWindow'
import { foldableHeader } from '@/utils/codeHeader'
// NU-1e AC-E3 (파일 탭 근거선): preview는 포인터·포커스로 미리 보는 범위다. 주어지면 highlight 대신 그 줄을 칠하고
// (false면 아무 줄도 칠하지 않는다 — 근거선이 다 그려지기 전), 스크롤·포커스는 하지 않는다. 부모가 reveal로 상자 안만 스크롤한다.
// boxed면 상자가 세로로도 스스로 스크롤한다(큰 화면 파일 탭, 시안 최대 620px). lineEls(start, end)는 근거선이 잴 첫·끝 줄 요소다.

const props = defineProps({
  content: { type: String, default: '' },
  label: { type: String, default: '코드' },
  highlight: { type: Object, default: null },
  scrollReady: { type: Boolean, default: true },
  preview: { type: [Object, Boolean], default: null },
  boxed: { type: Boolean, default: false },
  // false면 highlight가 바뀌어도 첫 줄로 포커스를 옮기지 않는다 (파일 탭 근거 목록에서 고정할 때, NU-1e)
  focusOnHighlight: { type: Boolean, default: true },
  // 미리 보려는 줄. 3,000줄을 넘는 파일에서 이 줄이 그리는 창 밖이면 이 줄 기준 창을 그린다 (NU-1e, Codex #525)
  windowAt: { type: Number, default: null },
  // AU-1 AC31: 앞의 라이선스·import가 5줄을 넘으면 "import N줄 펼치기"로 접는다 (칠할 줄이 그 안이면 펼친다)
  foldHeader: { type: Boolean, default: false },
  // FR-1d AC42: 칠한 줄 왼쪽 띠를 요청 따라가기 색(way, 4px)으로. 스텝퍼 순서도의 지금 노드와 같은 색
  trace: { type: Boolean, default: false },
  // UX-17: 바깥 잉크 상자를 채운다 (테두리·모서리는 바깥 상자가, 스크롤은 이 상자가)
  fill: { type: Boolean, default: false },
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

const windowFocus = computed(() => {
  const at = props.windowAt
  if (Number.isInteger(at) && at >= 1 && at <= lines.value.length) return at
  return range.value?.start ?? null
})
const view = computed(() => codeWindow(lines.value.length, windowFocus.value))
const headerLines = computed(() =>
  props.foldHeader && view.value.from === 1 ? foldableHeader(lines.value) : 0,
)
const headerOpened = ref(false)
watch(
  () => props.content,
  () => {
    headerOpened.value = false
  },
)
const folded = computed(() => {
  const n = headerLines.value
  if (n === 0 || headerOpened.value) return 0
  // 칠하거나 미리 볼 줄·창 기준 줄이 앞머리 안이면 접지 않는다
  const touches = [range.value, props.preview && props.preview !== false ? props.preview : null]
    .filter(Boolean)
    .some((r) => r.start <= n)
  const at = props.windowAt
  return touches || (Number.isInteger(at) && at <= n) ? 0 : n
})
const shown = computed(() =>
  lines.value
    .slice(view.value.from - 1, view.value.to)
    .map((text, i) => ({ no: view.value.from + i, text }))
    .filter((line) => line.no > folded.value),
)

const shownRange = computed(() => {
  if (props.preview === false) return null
  const p = props.preview
  if (p && Number.isInteger(p.start) && Number.isInteger(p.end)) return p
  return range.value
})

function highlighted(lineNo) {
  const r = shownRange.value
  return r !== null && lineNo >= r.start && lineNo <= r.end
}

function lineEl(no) {
  return root.value?.querySelector(`[data-line="${no}"]`) ?? null
}

function lineEls(start, end) {
  const first = lineEl(start)
  const last = lineEl(end ?? start)
  return first && last ? [first, last] : null
}

// 상자 안만 스크롤해 범위를 가운데쯤에 둔다 (페이지는 움직이지 않는다)
function reveal(start, end = start) {
  const box = root.value
  const first = lineEl(start)
  const last = lineEl(end) ?? first
  if (!box || !first) return
  const top = first.offsetTop
  const bottom = last.offsetTop + last.offsetHeight
  const target = top - Math.max(0, (box.clientHeight - (bottom - top)) / 2)
  box.scrollTop = Math.max(0, target)
}

defineExpose({ lineEls, reveal })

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
    if (props.focusOnHighlight) first?.focus?.({ preventScroll: true })
  },
  { immediate: true, flush: 'post' },
)
</script>

<template>
  <div
    ref="root"
    class="relative max-w-full bg-night text-night-text [--vn-highlight-line:var(--vn-highlight-night)]"
    :class="[
      fill ? 'min-h-0 flex-1 overflow-auto' : 'overflow-x-auto rounded-md border border-night-line',
      boxed ? 'lg:max-h-[min(620px,calc(100dvh-11rem))] lg:overflow-y-auto' : '',
    ]"
    role="region"
    :aria-label="label"
    tabindex="0"
  >
    <p
      v-if="view.notice"
      class="m-0 border-b border-night-line px-4 py-1.5 font-mono text-xs text-night-muted"
      data-message="code-window"
    >
      {{ view.notice }}
    </p>
    <button
      v-if="folded > 0"
      type="button"
      class="block w-full border-b border-night-line px-4 py-1.5 text-left font-mono text-xs text-night-muted hover:bg-night-2 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
      :aria-label="`앞의 라이선스·import ${folded}줄 펼치기`"
      data-action="unfold-header"
      @click="headerOpened = true"
    >
      ▸ import {{ folded }}줄 펼치기 (1–{{ folded }}줄)
    </button>
    <pre
      class="m-0 py-3 font-mono text-sm leading-relaxed whitespace-pre-wrap [overflow-wrap:anywhere]"
    ><code class="block"><span
      v-for="line in shown"
      :key="line.no"
      class="relative block pr-4 pl-17 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
      :class="{
        'bg-highlight-line': highlighted(line.no),
        'shadow-[inset_3px_0_0_var(--vn-night-text)]': highlighted(line.no) && !trace,
        'shadow-[inset_4px_0_0_var(--vn-way)]': highlighted(line.no) && trace,
        'opacity-80': trace && shownRange && !highlighted(line.no),
      }"
      :data-line="line.no"
      :tabindex="range && line.no === range.start ? -1 : undefined"
      :data-highlighted="highlighted(line.no) ? 'true' : undefined"
    ><span
      class="absolute inset-y-0 left-0 w-14 border-r border-night-line pr-2 text-right text-night-muted select-none"
      aria-hidden="true"
    >{{ line.no }}</span>{{ line.text || ' ' }}</span></code></pre>
  </div>
</template>
