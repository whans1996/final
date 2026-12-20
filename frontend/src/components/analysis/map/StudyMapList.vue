<script setup>
// UX-7 AC42 지도 목록 보기: 좁은 화면(<640)의 기본. 층별 접힘 목록에 파일과 나가는 연결을 글로 적는다.
// 파일 이름을 누르면 공부용 지도처럼 파일 패널을 연다.
import { computed } from 'vue'
import { layerList } from '@/utils/mapTour'

const props = defineProps({
  structure: { type: Object, required: true },
  // 선 이름표 { 'from-to': '호출 이름' }
  edgeLabels: { type: Object, default: () => ({}) },
  openFileId: { type: Number, default: null },
})
const emit = defineEmits(['open'])

const groups = computed(() => layerList(props.structure, props.edgeLabels))
</script>

<template>
  <section class="flex min-w-0 flex-col gap-2" data-view-panel="list" aria-label="지도 목록 보기">
    <p class="m-0 text-sm text-text-muted">
      층마다 파일과 그 파일이 부르는 곳을 글로 적었어요. 파일 이름을 누르면 설명이 열려요.
    </p>
    <details
      v-for="(group, i) in groups"
      :key="group.layer"
      :open="i < 3"
      class="rounded-md border border-border bg-surface p-2"
      :data-list-layer="group.layer"
    >
      <summary class="cursor-pointer font-semibold">
        {{ group.label }} <span class="text-sm text-text-muted">{{ group.files.length }}개</span>
      </summary>
      <ul class="m-0 mt-2 flex list-none flex-col gap-2 ps-0">
        <li v-for="item in group.files" :key="item.node.fileId" class="flex flex-col gap-0.5">
          <button
            type="button"
            class="self-start rounded-sm text-left font-mono text-sm font-semibold hover:underline focus-visible:outline-2 focus-visible:outline-primary"
            :class="openFileId === item.node.fileId ? 'text-primary' : ''"
            :aria-pressed="openFileId === item.node.fileId ? 'true' : 'false'"
            :data-list-file="item.node.fileId"
            @click="emit('open', item.node)"
          >
            {{ item.node.name }}
          </button>
          <ul v-if="item.links.length" class="m-0 list-none ps-3 text-sm text-text-muted">
            <li v-for="link in item.links" :key="link.to.fileId" data-list-link>
              {{ link.text }}
            </li>
          </ul>
        </li>
      </ul>
    </details>
  </section>
</template>
