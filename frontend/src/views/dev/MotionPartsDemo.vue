<script setup>
// 물음길 연출 부품 예시 (NU-1b AC-B1). ComponentGalleryView가 지금 테마와 다크 고정으로 두 번 그린다.
// "다시 보기"는 부모가 key를 바꿔 이 부품 전체를 다시 마운트한다. 파일 이름·줄은 지어낸 예시다.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import EvidenceLine from '@/components/motion/EvidenceLine.vue'
import TextHighlighter from '@/components/motion/TextHighlighter.vue'
import QCodeMap3D from '@/components/motion/QCodeMap3D.vue'
import QLogo from '@/components/motion/QLogo.vue'
import QPath from '@/components/motion/QPath.vue'
import RedPen from '@/components/motion/RedPen.vue'

defineProps({
  // 같은 화면에 두 번 그리므로 id가 겹치지 않게 붙인다
  idPrefix: { type: String, required: true },
})

const PATH_D = 'M20 60C20 30 44 14 70 14C96 14 112 32 112 52C112 76 90 80 78 88C68 95 66 102 66 112'
const ROAD_D = `${PATH_D}Q66 124 80 124L380 124`

const layers = [
  { name: '필터·설정', files: ['JwtTokenFilter.java', 'SecurityConfig.java'] },
  { name: '컨트롤러', files: ['ArticleController.java'] },
  { name: '서비스', files: ['ArticleService.java'] },
  { name: '저장소·DB', files: ['ArticleMapper.xml'] },
]
const step = ref(0)
const current = computed(() => ({ layer: step.value, file: layers[step.value].files[0] }))

// 근거선: 설명 항목 → 코드 줄 범위
const codeLines = [
  'protected void doFilterInternal(...) {',
  '  String token = resolve(request);',
  '  if (token != null && jwt.valid(token)) {',
  '    setAuthentication(token);',
  '  }',
  '  chain.doFilter(request, response);',
  '}',
]
const evidence = [
  { text: '요청마다 헤더에서 토큰을 꺼낸다', from: 1, to: 1, grade: 'CODE' },
  { text: '토큰이 맞으면 로그인한 사람으로 본다', from: 2, to: 3, grade: 'CODE' },
  { text: '틀린 토큰이어도 다음 필터로 넘긴다', from: 5, to: 5, grade: 'AI' },
]
const stage = ref(null)
const items = ref([])
const lines = ref([])
const picked = ref(0)
const lit = ref(false)
const fromEl = computed(() => items.value[picked.value] ?? null)
const toEls = computed(() => {
  const e = evidence[picked.value]
  return [lines.value[e.from], lines.value[e.to]].filter(Boolean)
})
function pick(i) {
  if (picked.value === i) return
  lit.value = false
  picked.value = i
}
const isLit = (n) => {
  const e = evidence[picked.value]
  return lit.value && n >= e.from && n <= e.to
}

const pens = [
  { variant: 'circle', tone: 'ok', mark: '○', label: '정답', text: 'B. 서비스' },
  { variant: 'slash', tone: 'pen', mark: '／', label: '틀림', text: 'A. 컨트롤러' },
  { variant: 'strike', tone: 'pen', mark: '', label: '내 답, 틀림', text: 'SQL을 두 번 보낸다' },
  { variant: 'underline', tone: 'pen', mark: '', label: '고칠 곳', text: '트랜잭션이 없다' },
]
const penPlay = ref(false)
// 들어오고 조금 뒤 채점을 그린다 (화면에서는 제출을 누를 때)
let penTimer = null
onMounted(() => (penTimer = setTimeout(() => (penPlay.value = true), 300)))
onBeforeUnmount(() => clearTimeout(penTimer))
</script>

<template>
  <div class="flex flex-col gap-6">
    <section class="flex flex-col gap-2">
      <h3 class="text-base font-bold">QLogo</h3>
      <div class="flex flex-wrap items-end gap-6">
        <figure
          v-for="size in [16, 24, 32, 64]"
          :key="size"
          class="m-0 flex flex-col items-center gap-1"
        >
          <QLogo :size="size" />
          <figcaption class="font-num text-xs text-text-muted">{{ size }}</figcaption>
        </figure>
        <span class="flex items-center gap-2">
          <QLogo :size="24" decorative />
          <span class="text-lg font-black">왜이코드</span>
          <span class="font-num text-xs text-text-muted">WayCode</span>
        </span>
      </div>
    </section>

    <section class="flex flex-col gap-2">
      <h3 class="text-base font-bold">QPath · 길 그리기 + 빛 점</h3>
      <QPath
        :d="ROAD_D"
        view-box="0 0 400 140"
        glow
        :stroke-width="6"
        class="h-28 w-full max-w-md"
      />
    </section>

    <section class="flex flex-col gap-2">
      <h3 class="text-base font-bold">QCodeMap3D · 층 지도</h3>
      <div role="group" aria-label="요청이 지나는 층" class="flex flex-wrap gap-1">
        <button
          v-for="(layer, i) in layers"
          :key="layer.name"
          type="button"
          class="h-9 rounded-sm border px-3 text-sm"
          :class="
            step === i ? 'border-evidence font-bold text-evidence' : 'border-border-input text-text'
          "
          :aria-pressed="step === i"
          @click="step = i"
        >
          {{ layer.name }}
        </button>
      </div>
      <p class="m-0 text-sm text-text-muted" aria-live="polite">
        지금 층: {{ layers[step].name }} · {{ current.file }}
      </p>
      <QCodeMap3D :layers="layers" :current="current" class="max-w-sm" />
    </section>

    <section class="flex flex-col gap-2">
      <h3 class="text-base font-bold">EvidenceLine · 근거선</h3>
      <div ref="stage" class="relative grid gap-6 sm:grid-cols-[220px_1fr]">
        <ul class="m-0 flex list-none flex-col gap-2 ps-0">
          <li v-for="(e, i) in evidence" :key="i">
            <button
              :ref="(el) => (items[i] = el)"
              type="button"
              class="w-full rounded-sm border bg-surface p-2 text-left text-sm"
              :class="picked === i ? 'border-evidence' : 'border-border'"
              :aria-pressed="picked === i"
              :aria-describedby="`${idPrefix}-code`"
              @click="pick(i)"
              @mouseenter="pick(i)"
              @focus="pick(i)"
            >
              {{ e.text }}
              <span class="mt-1 block text-xs text-text-muted">
                {{ e.grade === 'CODE' ? '■ 코드로 확인' : '□ AI 해석' }} ·
                <span class="font-num">{{ e.from + 1 }}–{{ e.to + 1 }}줄</span>
              </span>
            </button>
          </li>
        </ul>
        <div class="overflow-x-auto rounded-md bg-code-bg py-2 font-mono text-sm text-code-text">
          <p :id="`${idPrefix}-code`" class="m-0 px-3 pb-1 text-xs text-text-muted">
            JwtTokenFilter.java
          </p>
          <div
            v-for="(line, n) in codeLines"
            :key="n"
            :ref="(el) => (lines[n] = el)"
            class="flex px-3 whitespace-pre"
            :class="isLit(n) ? 'hl-sweep' : ''"
            :data-highlighted="isLit(n) ? 'true' : undefined"
          >
            <span class="w-6 shrink-0 text-right text-text-muted">{{ n + 1 }}</span>
            <span class="ps-3">{{ line }}</span>
          </div>
        </div>
        <!-- 좁은 화면(세로 배치)에서는 선이 코드 상자를 가로지르므로 숨긴다. done은 시간으로 오므로 형광펜은 그대로 칠해진다 -->
        <EvidenceLine
          class="max-sm:hidden"
          :from="fromEl"
          :to="toEls"
          :container="stage"
          @done="lit = true"
        />
      </div>
    </section>

    <section class="flex flex-col gap-2">
      <h3 class="text-base font-bold">RedPen · 빨간 펜</h3>
      <ul class="m-0 flex list-none flex-wrap gap-x-8 gap-y-3 ps-0 text-base">
        <li v-for="pen in pens" :key="pen.variant" class="flex items-center gap-2">
          <span
            v-if="pen.mark"
            aria-hidden="true"
            :class="pen.tone === 'ok' ? 'text-ok' : 'text-pen'"
          >
            {{ pen.mark }}
          </span>
          <RedPen :variant="pen.variant" :tone="pen.tone" :play="penPlay" :label="pen.label">
            {{ pen.text }}
          </RedPen>
          <span class="font-num text-xs text-text-muted">{{ pen.variant }}</span>
        </li>
      </ul>
    </section>

    <section class="flex flex-col gap-2">
      <h3 class="text-base font-bold">TextHighlighter · 형광펜</h3>
      <p class="m-0 max-w-[70ch]">
        JwtTokenFilter는
        <TextHighlighter :delay="300">컨트롤러보다 먼저</TextHighlighter>
        돌아서, 로그인하지 않은 요청을 서비스까지 보내지 않는다.
      </p>
    </section>
  </div>
</template>
