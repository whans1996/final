<script setup>
// SC-41 담당 지도 (WP-10 AC12). 폴더마다 담당자와 "이 폴더를 설명할 수 있는 팀원"(퀴즈 정답률 60% 이상) 수를 보인다.
// 이름은 서버가 준 understoodBy(본인·자세히 공개)만 적는다. 1명이면 "버스 지수" 경고, 0명이면 더 강한 경고.
// 멤버가 1명이면 지도 대신 초대 안내 (함께 이해하는 지도라 혼자서는 뜻이 없다).
// 나 말고 담당자가 있는 폴더에는 "이 폴더 담당자에게 질문하기" (P13 AC26, `ask` { toUserId: 첫 담당자, path }).
// NU-1g AC-T4: 같은 폴더·담당자 데이터를 층(레이어 라벨)에 놓은 3D 담당 지도(QCodeMap3D, aria-hidden)를 옆에 둔다.
// 폴더 이름 버튼(aria-pressed)을 누르면 그 폴더 타일이 지도에서 떠오른다(표시만). 읽기는 오른쪽 평면 목록이 맡는다.
import { computed, ref } from 'vue'
import QCodeMap3D from '@/components/motion/QCodeMap3D.vue'
import { folderLayer, folderTileLabel, ownershipLayers } from './ownershipLayers'
import BaseBadge from '@/components/common/BaseBadge.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'

const props = defineProps({
  /** @type {import('@/api/teams').OwnershipFolder[]} */
  folders: { type: Array, required: true },
  memberCount: { type: Number, required: true },
  meId: { type: Number, default: null },
})

const emit = defineEmits(['ask'])

const layers = computed(() => ownershipLayers(props.folders))

// 처음에는 내가 맡은 첫 폴더(없으면 첫 폴더)를 띄운다
const picked = ref(null)
const liftedPath = computed(() => {
  if (picked.value && props.folders.some((f) => f.path === picked.value)) return picked.value
  const mine = props.folders.find((f) => f.owners.some((o) => o.userId === props.meId))
  return (mine ?? props.folders[0])?.path ?? null
})
const current = computed(() => {
  const folder = props.folders.find((f) => f.path === liftedPath.value)
  return folder ? { layer: folderLayer(folder.path), file: folderTileLabel(folder) } : null
})

/** 나를 뺀 첫 담당자. 없으면 null */
function askTarget(folder) {
  return folder.owners.find((o) => o.userId !== props.meId) ?? null
}

function warning(folder) {
  // 수를 숨겼으면(#454, null) 경고도 하지 않는다
  if (folder.understoodCount == null) return ''
  if (folder.understoodCount === 0) return '아직 설명할 수 있는 팀원이 없어요'
  if (folder.understoodCount === 1) return '이 폴더는 1명만 설명할 수 있어요'
  return ''
}
</script>

<template>
  <p v-if="memberCount <= 1" class="m-0 text-text-muted" data-role="map-solo">
    팀원을 초대하면 담당 지도가 생겨요
  </p>
  <EmptyState
    v-else-if="folders.length === 0"
    data-role="map-empty"
    message="아직 담당 폴더를 고른 팀원이 없어요. 팀 프로젝트 화면에서 담당 폴더를 고르면 지도가 생겨요."
  />
  <div
    v-else
    class="grid min-w-0 gap-5 lg:grid-cols-[minmax(0,1fr)_minmax(0,380px)] lg:items-start"
  >
    <div
      class="min-w-0 overflow-hidden rounded-md bg-surface-2 px-2 lg:sticky lg:top-20"
      data-role="map-3d"
    >
      <QCodeMap3D :layers="layers" :current="current" :size="220" :gap="76" :max-files="3" />
    </div>
    <RowList class="min-w-0 [&>li:last-child]:border-b-0">
      <RowItem v-for="folder in folders" :key="folder.path" :data-folder="folder.path">
        <div class="flex flex-col gap-1">
          <div class="flex flex-wrap items-center gap-2">
            <button
              type="button"
              class="min-h-11 cursor-pointer rounded-full border-0 px-4 text-left font-mono text-sm font-semibold wrap-anywhere"
              :class="
                liftedPath === folder.path ? 'bg-ink text-bg' : 'bg-field hover:bg-primary-soft'
              "
              :aria-pressed="liftedPath === folder.path ? 'true' : 'false'"
              data-action="lift-folder"
              @click="picked = folder.path"
            >
              <span data-role="folder-path">{{ folder.path }}/</span
              ><span class="sr-only"> 지도에서 띄우기</span>
            </button>
            <BaseBadge v-if="folder.missing" tone="warning" data-role="missing-folder"
              >지금 분석에 없는 폴더예요</BaseBadge
            >
          </div>
          <div class="flex flex-wrap items-center gap-2 text-sm">
            <span class="text-text-muted">담당</span>
            <template v-if="folder.owners.length > 0">
              <span
                v-for="owner in folder.owners"
                :key="owner.userId"
                class="rounded-full bg-primary-soft px-3 py-0.5 font-semibold text-primary"
                data-role="owner"
                >{{ owner.nickname }}</span
              >
            </template>
            <span v-else class="text-text-muted" data-role="no-owner">담당 없음</span>
          </div>
          <p class="m-0 text-sm" data-role="understood">
            <template v-if="folder.understoodCount == null"
              >이해한 팀원 수는 인원이 적어 숨겼어요</template
            >
            <template v-else>이해한 팀원 {{ folder.understoodCount }}명</template>
            <span v-if="folder.understoodBy.length > 0" class="text-text-muted">
              ({{ folder.understoodBy.map((m) => m.nickname).join(', ') }})
            </span>
          </p>
          <p
            v-if="warning(folder)"
            class="m-0 text-sm font-semibold"
            :class="folder.understoodCount === 0 ? 'text-danger' : 'text-text'"
            data-role="bus-warning"
          >
            {{ warning(folder) }}
          </p>
          <button
            v-if="askTarget(folder)"
            type="button"
            class="min-h-11 cursor-pointer self-start rounded-full border-0 bg-field px-4.5 text-sm font-semibold text-text hover:bg-primary-soft"
            data-action="ask-owner"
            @click="emit('ask', { toUserId: askTarget(folder).userId, path: folder.path })"
          >
            이 폴더 담당자에게 질문하기
          </button>
        </div>
      </RowItem>
    </RowList>
  </div>
</template>
