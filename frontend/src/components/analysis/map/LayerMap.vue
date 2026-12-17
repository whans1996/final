<script setup>
// 층 → 모듈 → 파일 지도 (AX-1 AC18). 처음에는 층 상자와 한 줄 요약만, 층을 누르면 모듈, 모듈을 누르면 파일이 펼쳐진다.
// 버튼이라 Enter·Space로도 펼친다. 정적 간선(F-21a)은 둘 다 펼쳐 보이는 파일 사이만 파일 줄 아래 "이어진 파일"로 적는다.
// 요약이 아직 없는 상자는 이름만 보인다. 추정(grounded=false)은 점선 테두리 + "추정" 글자.
import { computed, reactive } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'

const props = defineProps({
  // GET /map 의 layers
  layers: { type: Array, required: true },
  // 패널에 열린 파일
  selectedFileId: { type: Number, default: null },
  // 구조 간선 [{ from, to }] (없으면 이어진 파일을 적지 않는다)
  edges: { type: Array, default: () => [] },
})

const emit = defineEmits(['select-file'])

const openLayers = reactive(new Set())
const openModules = reactive(new Set())

function toggle(set, key) {
  if (set.has(key)) set.delete(key)
  else set.add(key)
}

// 지금 화면에 보이는 파일 (펼친 층의 펼친 모듈)
const visibleFiles = computed(() => {
  const map = new Map()
  for (const layer of props.layers) {
    if (!openLayers.has(layer.group)) continue
    for (const m of layer.modules) {
      if (!openModules.has(m.key)) continue
      for (const f of m.files) map.set(f.fileId, f)
    }
  }
  return map
})

function linked(fileId) {
  const seen = new Set()
  const out = []
  for (const e of props.edges) {
    const other = e.from === fileId ? e.to : e.to === fileId ? e.from : null
    if (other == null || other === fileId || seen.has(other)) continue
    const f = visibleFiles.value.get(other)
    if (!f) continue
    seen.add(other)
    out.push(f.name)
  }
  return out
}

const guessBox = (grounded, summary) => (summary && !grounded ? 'border-dashed' : 'border-solid')
</script>

<template>
  <ul class="m-0 flex list-none flex-col gap-3 ps-0" data-section="layer-map">
    <li
      v-for="layer in layers"
      :key="layer.group"
      class="rounded-md border border-border bg-surface"
      :class="guessBox(layer.grounded, layer.summary)"
      :data-layer="layer.group"
    >
      <button
        type="button"
        class="flex w-full cursor-pointer flex-col items-start gap-1 rounded-md bg-transparent p-4 text-left hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
        :aria-expanded="openLayers.has(layer.group)"
        data-action="toggle-layer"
        @click="toggle(openLayers, layer.group)"
      >
        <span class="flex flex-wrap items-center gap-2">
          <span aria-hidden="true">{{ openLayers.has(layer.group) ? '▾' : '▸' }}</span>
          <span class="font-semibold">{{ layer.label }}</span>
          <span class="font-num text-sm text-text-muted">파일 {{ layer.fileCount }}개</span>
          <BaseBadge v-if="layer.summary && !layer.grounded">추정</BaseBadge>
        </span>
        <span v-if="layer.summary" class="text-sm text-text-muted">{{ layer.summary }}</span>
      </button>

      <ul
        v-if="openLayers.has(layer.group)"
        class="m-0 flex list-none flex-col gap-2 px-4 pb-4 ps-8"
        data-section="modules"
      >
        <li
          v-for="m in layer.modules"
          :key="m.key"
          class="rounded-sm border border-border"
          :class="guessBox(m.grounded, m.summary)"
          :data-module="m.key"
        >
          <button
            type="button"
            class="flex w-full cursor-pointer flex-col items-start gap-1 rounded-sm bg-transparent px-3 py-2 text-left hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
            :aria-expanded="openModules.has(m.key)"
            data-action="toggle-module"
            @click="toggle(openModules, m.key)"
          >
            <span class="flex flex-wrap items-center gap-2">
              <span aria-hidden="true">{{ openModules.has(m.key) ? '▾' : '▸' }}</span>
              <span class="font-medium">{{ m.name }}</span>
              <span class="font-num text-sm text-text-muted">{{ m.fileCount }}개</span>
              <BaseBadge v-if="m.summary && !m.grounded">추정</BaseBadge>
            </span>
            <span v-if="m.summary" class="text-sm text-text-muted">{{ m.summary }}</span>
            <code class="text-xs text-text-muted">{{ m.key }}</code>
          </button>

          <ul
            v-if="openModules.has(m.key)"
            class="m-0 flex list-none flex-col px-3 pb-2 ps-7"
            data-section="files"
          >
            <li v-for="f in m.files" :key="f.fileId" :data-file="f.fileId">
              <button
                type="button"
                class="flex w-full cursor-pointer flex-col items-start gap-0.5 rounded-sm border-l-2 bg-transparent px-2 py-1.5 text-left hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
                :class="
                  selectedFileId === f.fileId
                    ? 'border-text bg-primary-soft font-semibold'
                    : 'border-transparent'
                "
                :aria-pressed="selectedFileId === f.fileId"
                data-action="select-file"
                @click="emit('select-file', f)"
              >
                <span class="flex flex-wrap items-center gap-2">
                  <span>{{ f.name }}</span>
                  <BaseBadge v-if="!f.selected && f.summarySource === 'DIGEST'"
                    >간단 해설</BaseBadge
                  >
                  <BaseBadge v-if="f.summarySource && !f.grounded">추정</BaseBadge>
                </span>
                <span v-if="f.role" class="text-sm font-normal text-text-muted">{{ f.role }}</span>
                <span
                  v-if="linked(f.fileId).length > 0"
                  class="text-xs font-normal text-text-muted"
                  data-message="linked"
                >
                  이어진 파일: {{ linked(f.fileId).join(', ') }}
                </span>
              </button>
            </li>
          </ul>
        </li>
      </ul>
    </li>
  </ul>
</template>
