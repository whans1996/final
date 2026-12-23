<script setup>
// SC-29 멤버별 이해도 (T-1a AC13). 행 = 멤버(닉네임 → SC-18, 분석 수준 또는 "분석 전", 담당 폴더 수),
// 열 = 레이어 + 내 담당 + 안 만든 부분, 칸 = 맞힌 수/문항 수 또는 "–". 좁은 화면에서는 표 영역 안에서만 가로 스크롤 (NF-02).
// 다른 멤버가 공개 수준을 '합계만'·'숨김'으로 두면 분석·점수 칸 대신 "합계만 공개"·"비공개"를 보인다. 담당 폴더는 늘 보인다 (WP-1 AC14).
// 멤버 이름 옆에 희망 직무 배지 (WP-8 AC25, 값이 있을 때만. 서버가 본인·DETAIL 행에만 준다)
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { layerLabel } from '@/utils/layers'
import { levelLabel, restrictedLabel } from '@/components/team/teamLabels'
import BuddyFace from '@/components/way/BuddyFace.vue'

defineProps({
  layers: { type: Array, required: true },
  members: { type: Array, required: true },
  meId: { type: Number, default: null },
  /** 직무 코드 → 이름 (응답 jobs) */
  jobNames: { type: Object, default: () => ({}) },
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
            <span class="inline-flex items-center gap-2 align-middle"
              ><BuddyFace :name="member.nickname" :size="36" /><RouterLink
                :to="`/users/${member.userId}`"
                class="font-bold text-text no-underline hover:underline"
                >{{ member.nickname }}</RouterLink
              ></span
            >
            <BaseBadge v-if="member.desiredJob" class="ms-2" data-role="desired-job">{{
              jobNames[member.desiredJob] ?? member.desiredJob
            }}</BaseBadge>
          </th>
          <template v-if="restrictedLabel(member, meId)">
            <td class="px-2 py-2 text-text-muted" data-cell="analysis">–</td>
            <td class="px-2 py-2" data-cell="owned">{{ member.ownedPaths.length }}개</td>
            <td
              :colspan="layers.length + 2"
              class="px-2 py-2 text-text-muted"
              data-cell="restricted"
            >
              {{ restrictedLabel(member, meId) }}
            </td>
          </template>
          <template v-else>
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
          </template>
        </tr>
      </tbody>
    </table>
  </div>
</template>
