<script setup>
// SC-41 담당 지도 (WP-10 AC12). 폴더마다 담당자와 "이 폴더를 설명할 수 있는 팀원"(퀴즈 정답률 60% 이상) 수를 보인다.
// 이름은 서버가 준 understoodBy(본인·자세히 공개)만 적는다. 1명이면 "버스 지수" 경고, 0명이면 더 강한 경고.
// 멤버가 1명이면 지도 대신 초대 안내 (함께 이해하는 지도라 혼자서는 뜻이 없다).
// 나 말고 담당자가 있는 폴더에는 "이 폴더 담당자에게 질문하기" (P13 AC26, `ask` { toUserId: 첫 담당자, path }).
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
  <RowList v-else class="border-t border-border">
    <RowItem v-for="folder in folders" :key="folder.path" :data-folder="folder.path">
      <div class="flex flex-col gap-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="font-mono text-sm font-semibold wrap-anywhere" data-role="folder-path"
            >{{ folder.path }}/</span
          >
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
              class="rounded-sm border border-border px-2 py-0.5"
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
          class="self-start text-sm text-text underline"
          data-action="ask-owner"
          @click="emit('ask', { toUserId: askTarget(folder).userId, path: folder.path })"
        >
          이 폴더 담당자에게 질문하기
        </button>
      </div>
    </RowItem>
  </RowList>
</template>
