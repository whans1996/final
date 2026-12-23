<script setup>
// 팀 담당 지도 그림 (UX-18 시안 teamproject): 층은 구역, 담당 폴더는 건물, 건물에 담당자 얼굴과 설명할 수 있는 사람 수가 있다.
// 고른 폴더(current)는 파란 테두리다. 읽기는 옆 목록이 맡아 그림은 화면 낭독기에서 뺀다. 휴대폰은 구역이 세로로 쌓인다.
import { computed } from 'vue'
import BuddyFace from '@/components/way/BuddyFace.vue'
import { folderLayer, folderTileLabel, ownershipLayers } from './ownershipLayers'

const props = defineProps({
  /** @type {import('@/api/teams').OwnershipFolder[]} */
  folders: { type: Array, required: true },
  current: { type: String, default: null },
})
const ZONES = {
  '화면 (Vue)': 'bg-(--zone-1) text-(--zone-text-1)',
  '컨트롤러·보안': 'bg-(--zone-2) text-(--zone-text-2)',
  서비스: 'bg-(--zone-3) text-(--zone-text-3)',
  '저장소·DB': 'bg-(--zone-4) text-(--zone-text-4)',
  기타: 'bg-(--city-ground) text-text-muted',
}
const zones = computed(() =>
  ownershipLayers(props.folders).map(({ name }) => ({
    name,
    tone: ZONES[name],
    folders: props.folders
      .filter((f) => folderLayer(f.path) === name)
      .map((f) => {
        const [folder, who] = folderTileLabel(f).split(' · ')
        return { path: f.path, folder, who, owner: f.owners?.[0] ?? null, count: f.understoodCount }
      }),
  })),
)
</script>

<template>
  <div
    class="flex flex-col gap-1.5 overflow-hidden rounded-md bg-(--city-road) sm:flex-row sm:flex-wrap"
    aria-hidden="true"
  >
    <section
      v-for="zone in zones"
      :key="zone.name"
      class="flex min-w-0 flex-col gap-3 px-3.5 pt-3 pb-5 sm:flex-[1_1_9.5rem]"
      :class="zone.tone"
      :data-layer="zone.name"
    >
      <b class="text-base font-extrabold">{{ zone.name }}</b>
      <div
        v-for="f in zone.folders"
        :key="f.path"
        class="press flex min-w-0 items-center gap-2 rounded-[10px] bg-(--bldg) px-2.5 py-2.5 text-text"
        :class="
          f.path === current
            ? '[--edge:var(--vn-primary)] [--line:var(--vn-primary)]'
            : '[--edge:var(--bldg-edge)] [--line:var(--bldg-edge)]'
        "
        :data-current="f.path === current ? 'true' : undefined"
      >
        <BuddyFace v-if="f.owner" :name="f.owner.nickname" :size="36" />
        <span class="min-w-0 leading-snug wrap-anywhere"
          ><b class="font-mono text-sm">{{ f.folder }}</b
          ><span class="sr-only"> · </span><span class="block text-xs">{{ f.who }}</span></span
        >
      </div>
    </section>
  </div>
</template>
