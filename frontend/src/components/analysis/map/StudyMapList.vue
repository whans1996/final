<script setup>
// UX-7 AC42 지도 목록 보기: 좁은 화면(<640)의 기본. 층별 접힘 목록에 파일과 나가는 연결을 글로 적는다.
// 파일 이름을 누르면 공부용 지도처럼 파일 패널을 연다.
// UX-17: 파일마다 하는 일 한 줄 + 부르는 곳 세 개까지. 층마다 설명·연결이 많은 여덟 개만 먼저 보인다
// (우리 저장소는 모두 펼치면 휴대폰에서 화면 26개 길이였다)
import { computed, reactive } from 'vue'
import InlineCode from '@/components/common/InlineCode.vue'
import { layerList } from '@/utils/mapTour'

const props = defineProps({
  structure: { type: Object, required: true },
  // 선 이름표 { 'from-to': '호출 이름' }
  edgeLabels: { type: Object, default: () => ({}) },
  openFileId: { type: Number, default: null },
})
const emit = defineEmits(['open'])

const FIRST = 8
const LINKS = 3
const weight = (item) => (item.node.role ? 1000 : 0) + item.links.length
const groups = computed(() =>
  layerList(props.structure, props.edgeLabels).map((g) => ({
    ...g,
    files: [...g.files].sort((a, b) => weight(b) - weight(a)),
  })),
)
const full = reactive(new Set())
const shownFiles = (g) => (full.has(g.layer) ? g.files : g.files.slice(0, FIRST))
function linkLine(links) {
  // "A.js → B.java (HTTP 호출)"에서 이 파일 이름만 뺀다. 그냥 불러 쓰는 것은 이름만
  const names = links
    .slice(0, LINKS)
    .map((l) => (l.type === 'IMPORT' ? l.to.name : l.text.split(' → ').at(-1)))
  return names.join(', ') + (links.length > LINKS ? ` 외 ${links.length - LINKS}개` : '')
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-2" data-view-panel="list" aria-label="지도 목록 보기">
    <p class="m-0 text-sm text-text-muted">
      층마다 파일이 하는 일과 부르는 곳을 적었어요. 파일 이름을 누르면 설명이 열려요.
    </p>
    <details
      v-for="(group, i) in groups"
      :key="group.layer"
      :open="i < 1"
      class="border-b-2 border-border py-4"
      :data-list-layer="group.layer"
    >
      <summary class="cursor-pointer py-2.5 font-semibold">
        {{ group.label }} <span class="text-sm text-text-muted">{{ group.files.length }}개</span>
      </summary>
      <ul class="m-0 mt-2 flex list-none flex-col gap-2 ps-0">
        <li v-for="item in shownFiles(group)" :key="item.node.fileId" class="flex flex-col gap-0.5">
          <button
            type="button"
            class="min-h-11 self-start rounded-sm text-left font-mono text-sm font-semibold hover:underline focus-visible:outline-2 focus-visible:outline-primary"
            :class="openFileId === item.node.fileId ? 'text-primary' : ''"
            :aria-pressed="openFileId === item.node.fileId ? 'true' : 'false'"
            :data-list-file="item.node.fileId"
            @click="emit('open', item.node)"
          >
            {{ item.node.name }}
          </button>
          <p v-if="item.node.role" class="m-0 text-sm" data-list-role>
            <InlineCode :text="item.node.role" />
          </p>
          <p
            v-if="item.links.length"
            class="m-0 text-sm wrap-anywhere text-text-muted"
            data-list-link
          >
            부르는 곳: {{ linkLine(item.links) }}
          </p>
        </li>
      </ul>
      <button
        v-if="group.files.length > FIRST && !full.has(group.layer)"
        type="button"
        class="mt-3 min-h-11 cursor-pointer rounded-sm border-2 border-border bg-bg px-4 text-sm font-semibold hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-primary"
        :data-list-more="group.layer"
        @click="full.add(group.layer)"
      >
        나머지 {{ group.files.length - FIRST }}개 보기
      </button>
    </details>
  </section>
</template>
