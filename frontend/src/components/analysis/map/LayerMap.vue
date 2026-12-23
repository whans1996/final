<script setup>
// 층 → 모듈 → 파일 지도 (AX-1 AC18). 처음에는 층 상자와 한 줄 요약만, 층을 누르면 모듈, 모듈을 누르면 파일이 펼쳐진다.
// 버튼이라 Enter·Space로도 펼친다. 정적 간선(F-21a)은 둘 다 펼쳐 보이는 파일 사이만 파일 줄 아래 "이어진 파일"로 적는다.
// 요약이 아직 없는 상자는 이름만 보인다. 추정(grounded=false)은 점선 테두리 + "추정" 글자.
// AC32 기준 분석과 비교한 변화(새 파일·바뀜)를 파일·모듈·층에 표시하고, changedOnly면 바뀐 파일과 그 모듈·층만 그린다.
// AC33 지워진 파일은 기준 분석 쪽 모듈 아래 "지워진 파일"로, 지금 지도에 없는 모듈의 것은 맨 아래에 모은다.
// AC27 데이터 층을 펼치면 마이그레이션을 버전 순서로 따로 보인다.
import { computed, reactive } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  // GET /map 의 layers
  layers: { type: Array, required: true },
  // 패널에 열린 파일
  selectedFileId: { type: Number, default: null },
  // 구조 간선 [{ from, to }] (없으면 이어진 파일을 적지 않는다)
  edges: { type: Array, default: () => [] },
  // true면 바뀐(ADDED·MODIFIED) 파일과 그 모듈·층만
  changedOnly: { type: Boolean, default: false },
  // GET /map 의 deletedFiles [{ path, moduleKey }]
  deletedFiles: { type: Array, default: () => [] },
})

// 층 이름은 지도의 다른 보기와 같게 (utils/layers.js)
const LAYER_NAME = { SERVICE: '업무 처리' }
const CHANGE_LABEL = { ADDED: '새 파일', MODIFIED: '바뀜' }

// changedOnly면 바뀐 파일만 남기고 빈 모듈·층은 뺀다. 지워진 파일만 있는 모듈은 그 삭제를 보이도록 남긴다 (AC33, Codex 리뷰)
const shown = computed(() => {
  if (!props.changedOnly) return props.layers
  const out = []
  for (const layer of props.layers) {
    const modules = []
    for (const m of layer.modules) {
      const files = m.files.filter((f) => f.change)
      if (files.length > 0 || deletedByModule.value.has(m.key)) {
        modules.push({ ...m, files, fileCount: files.length })
      }
    }
    if (modules.length > 0) {
      out.push({ ...layer, modules, fileCount: modules.reduce((n, m) => n + m.fileCount, 0) })
    }
  }
  return out
})

const changedCount = (layer) =>
  layer.modules.reduce((n, m) => n + m.files.filter((f) => f.change).length, 0)

const deletedByModule = computed(() => {
  const map = new Map()
  for (const d of props.deletedFiles) {
    if (!map.has(d.moduleKey)) map.set(d.moduleKey, [])
    map.get(d.moduleKey).push(d)
  }
  return map
})

// 지금 지도에 모듈이 없는 지워진 파일
const orphanDeleted = computed(() => {
  const keys = new Set(props.layers.flatMap((l) => l.modules.map((m) => m.key)))
  return props.deletedFiles.filter((d) => !keys.has(d.moduleKey))
})

const fileName = (path) => path.slice(path.lastIndexOf('/') + 1)
// 모듈 이름은 LLM 요약이 없거나 실패하면 null이다 (BE Module.name nullable). 폴더 이름으로 대신한다 (PR 리뷰)
// AU-1 AC26: 내부 키(`be/web@API`)의 층 접미사는 보이지 않는다. 표시 이름만
const plainKey = (key) => key.replace(/@[A-Z_]+$/, '').replace(/\/+$/, '')
const moduleName = (m) => m.name || fileName(plainKey(m.key)) || plainKey(m.key)

// V12__x.sql·V1_2__y.sql 같은 Flyway 이름의 버전 (없으면 맨 뒤)
function version(name) {
  const m = /^V(\d+(?:[._]\d+)*)__/i.exec(name)
  return m ? m[1].split(/[._]/).map(Number) : null
}

function byVersion(a, b) {
  const va = version(a.name)
  const vb = version(b.name)
  if (!va || !vb) return va ? -1 : vb ? 1 : a.name.localeCompare(b.name)
  for (let i = 0; i < Math.max(va.length, vb.length); i++) {
    const d = (va[i] ?? 0) - (vb[i] ?? 0)
    if (d !== 0) return d
  }
  return 0
}

function migrations(layer) {
  if (layer.group !== 'DATA') return []
  return layer.modules
    .flatMap((m) => m.files)
    .filter((f) => f.kind === 'MIGRATION')
    .sort(byVersion)
}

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
      v-for="layer in shown"
      :key="layer.group"
      class="rounded-md bg-surface"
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
          <span class="font-semibold">{{ LAYER_NAME[layer.group] ?? layer.label }}</span>
          <span class="font-num text-sm text-text-muted">파일 {{ layer.fileCount }}개</span>
          <BaseBadge v-if="layer.summary && !layer.grounded">추정</BaseBadge>
          <BaseBadge v-if="changedCount(layer) > 0" data-badge="layer-changed"
            >바뀐 파일 {{ changedCount(layer) }}</BaseBadge
          >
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
          class="rounded-sm bg-field"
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
              <span class="font-medium">{{ moduleName(m) }}</span>
              <span class="font-num text-sm text-text-muted">{{ m.fileCount }}개</span>
              <BaseBadge v-if="m.summary && !m.grounded">추정</BaseBadge>
              <BaseBadge v-if="m.changed" data-badge="module-changed">{{
                m.changed === 'ADDED' ? '새 모듈' : '바뀜'
              }}</BaseBadge>
            </span>
            <span v-if="m.summary" class="text-sm text-text-muted"
              ><InlineCode :text="m.summary"
            /></span>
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
                  <BaseBadge v-if="f.change" data-badge="file-change">{{
                    CHANGE_LABEL[f.change]
                  }}</BaseBadge>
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
            <li v-if="deletedByModule.has(m.key)" class="px-2 py-1.5" data-section="deleted-files">
              <p class="m-0 text-sm font-semibold text-text-muted">지워진 파일</p>
              <ul class="m-0 list-none ps-0 text-sm text-text-muted">
                <li v-for="d in deletedByModule.get(m.key)" :key="d.path" class="line-through">
                  {{ fileName(d.path) }}
                </li>
              </ul>
            </li>
          </ul>
        </li>
      </ul>

      <div
        v-if="openLayers.has(layer.group) && migrations(layer).length > 0"
        class="px-4 pb-4 ps-8"
        data-section="migrations"
      >
        <p class="m-0 mb-1 text-sm font-semibold">마이그레이션 순서</p>
        <ol class="m-0 flex flex-col gap-0.5 ps-5 text-sm">
          <li v-for="f in migrations(layer)" :key="f.fileId">
            <button
              type="button"
              class="cursor-pointer bg-transparent p-0 text-left hover:underline"
              data-action="select-migration"
              @click="emit('select-file', f)"
            >
              {{ f.name }}
            </button>
          </li>
        </ol>
      </div>
    </li>
    <li
      v-if="orphanDeleted.length > 0"
      class="rounded-md border border-dashed border-border p-4"
      data-section="deleted-modules"
    >
      <p class="m-0 mb-1 text-sm font-semibold text-text-muted">지워진 파일</p>
      <ul class="m-0 list-none ps-0 text-sm text-text-muted">
        <li v-for="d in orphanDeleted" :key="d.path" class="line-through">
          <code>{{ d.path }}</code>
        </li>
      </ul>
    </li>
  </ul>
</template>
