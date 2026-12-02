<script setup>
// SC-29 멤버별 이해도 (T-1a AC13). 행 = 멤버(닉네임 → SC-18, 분석 수준 또는 "분석 전", 담당 폴더 수),
// 열 = 레이어 + 내 담당 + 안 만든 부분, 칸 = 맞힌 수/문항 수 또는 "–". 좁은 화면에서는 표 영역 안에서만 가로 스크롤 (NF-02).
import { RouterLink } from 'vue-router'
import { layerLabel } from '@/utils/layers'
import { levelLabel } from '@/components/team/teamLabels'

defineProps({
  layers: { type: Array, required: true },
  members: { type: Array, required: true },
})

function cell(member, layer) {
  const m = member.modules.find((x) => x.layer === layer)
  return m ? `${m.correct}/${m.total}` : '–'
}

const count = (c) => (c && c.total > 0 ? `${c.correct}/${c.total}` : '–')
</script>

<template>
  <div class="overflow-x-auto" data-role="members-table">
    <table class="w-full border-collapse text-sm whitespace-nowrap">
      <thead>
        <tr class="border-b border-border text-left">
          <th scope="col" class="px-2 py-2 font-semibold">멤버</th>
          <th scope="col" class="px-2 py-2 font-semibold">분석</th>
          <th scope="col" class="px-2 py-2 font-semibold">담당 폴더</th>
          <th v-for="layer in layers" :key="layer" scope="col" class="px-2 py-2 font-semibold">
            {{ layerLabel(layer) }}
          </th>
          <th scope="col" class="px-2 py-2 font-semibold">내 담당</th>
          <th scope="col" class="px-2 py-2 font-semibold">안 만든 부분</th>
        </tr>
      </thead>
      <tbody>
        <tr
          v-for="member in members"
          :key="member.userId"
          class="border-b border-border"
          :data-member-row="member.userId"
        >
          <th scope="row" class="px-2 py-2 text-left font-normal">
            <RouterLink :to="`/users/${member.userId}`">{{ member.nickname }}</RouterLink>
          </th>
          <td class="px-2 py-2" data-cell="analysis">
            <template v-if="member.analysis">
              {{ levelLabel(member.analysis.level) }}
              <span v-if="!member.lastAttempt" class="text-text-muted"> · 아직 풀지 않음</span>
            </template>
            <span v-else class="text-text-muted">분석 전</span>
          </td>
          <td class="px-2 py-2" data-cell="owned">{{ member.ownedPaths.length }}개</td>
          <td v-for="layer in layers" :key="layer" class="px-2 py-2" data-cell="layer">
            {{ cell(member, layer) }}
          </td>
          <td class="px-2 py-2" data-cell="mine">{{ count(member.mine) }}</td>
          <td class="px-2 py-2" data-cell="not-mine">{{ count(member.notMine) }}</td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
