<script setup>
// SC-41 팀 "약한 곳 → 할 일" (NU-3 AC18). 담당 지도(OwnershipMap)와 같은 fetchTeamStatus 응답의 폴더에서
// 설명할 수 있는 팀원이 0명인 담당 폴더만 골라 담당자가 많은 순(같으면 경로 순서 그대로)으로 위에 놓는다.
// 행마다 "담당자에게 질문하기"(담당 지도와 같은 대상: 나를 뺀 첫 담당자, `ask` { toUserId, path }).
// "내 분석에서 이 폴더 보기"는 두지 않는다: 팀 현황 응답에 내 기준 분석 id가 없고 분석 화면에 폴더 쿼리도 없다 (새 API 없이, spec 5절 C4).
// 수를 숨긴(#454, null) 폴더는 약한 곳으로 세지 않고, 그런 폴더가 있으면 "모두 설명" 대신 숨긴 이유를 적는다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed } from 'vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'

const props = defineProps({
  /** @type {import('@/api/teams').OwnershipFolder[]} */
  folders: { type: Array, required: true },
  meId: { type: Number, default: null },
})

const emit = defineEmits(['ask'])

const spots = computed(() =>
  props.folders
    .map((folder, index) => ({ folder, index }))
    .filter(({ folder }) => folder.understoodCount === 0)
    .sort((a, b) => b.folder.owners.length - a.folder.owners.length || a.index - b.index)
    .map(({ folder }) => folder),
)
const hiddenCount = computed(() => props.folders.filter((f) => f.understoodCount == null).length)

/** 나를 뺀 첫 담당자. 없으면 null (OwnershipMap과 같은 규칙) */
function askTarget(folder) {
  return folder.owners.find((o) => o.userId !== props.meId) ?? null
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-2" data-section="weak-spots">
    <h2 class="m-0 text-lg font-bold">약한 곳</h2>
    <RowList v-if="spots.length > 0" class="min-w-0 [&>li:last-child]:border-b-0">
      <RowItem v-for="folder in spots" :key="folder.path" :data-weak-spot="folder.path">
        <div class="flex flex-col gap-1 lg:flex-row lg:items-center lg:gap-3">
          <span class="font-mono text-sm font-semibold wrap-anywhere">{{ folder.path }}/</span>
          <span class="text-sm" data-role="weak-state"
            ><StateIcon state="todo" /> 설명할 수 있는 팀원 0명</span
          >
          <span class="text-sm text-text-muted">
            담당
            <template v-if="folder.owners.length > 0">{{
              folder.owners.map((o) => o.nickname).join(', ')
            }}</template>
            <template v-else>없음</template>
          </span>
          <button
            v-if="askTarget(folder)"
            type="button"
            class="min-h-11 shrink-0 cursor-pointer self-start press rounded-sm border-0 bg-surface px-4.5 [--edge:var(--vn-edge)] [--line:var(--vn-edge)] text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary lg:ms-auto lg:self-center"
            data-action="ask-owner"
            @click="emit('ask', { toUserId: askTarget(folder).userId, path: folder.path })"
          >
            담당자에게 질문하기
          </button>
        </div>
      </RowItem>
    </RowList>
    <p v-if="hiddenCount > 0" class="m-0 text-sm text-text-muted" data-role="weak-hidden">
      인원이 적어 {{ hiddenCount }}곳은 설명할 수 있는 팀원 수를 숨겼어요
    </p>
    <p v-else-if="spots.length === 0" class="m-0 text-text-muted" data-role="no-weak-spots">
      모든 담당 폴더를 누군가 설명할 수 있어요
    </p>
  </section>
</template>
