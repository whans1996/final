<script setup>
// SC-24 멤버별 이해도 (F-20b AC12). 행 = 멤버(닉네임 → SC-18, 최근 점수), 열 = 모듈, 칸 = 맞힌 수/문항 수 또는 "–".
// 좁은 화면에서는 표 영역 안에서만 가로로 스크롤한다 (NF-02).
// 다른 멤버가 공개 수준을 '합계만'·'숨김'으로 두면 점수 칸 대신 "합계만 공개"·"비공개"를 보인다 (WP-1 AC14).
import { RouterLink } from 'vue-router'
import { layerLabel } from '@/utils/layers'
import { restrictedLabel } from '@/components/team/teamLabels'
import BuddyFace from '@/components/way/BuddyFace.vue'

defineProps({
  modules: { type: Array, required: true },
  members: { type: Array, required: true },
  meId: { type: Number, default: null },
})

function cell(member, layer) {
  const m = member.modules.find((x) => x.layer === layer)
  return m ? `${m.correct}/${m.total}` : '–'
}
</script>

<template>
  <!-- 표는 이 상자 안에서만 가로로 스크롤한다 (375px에서 페이지 가로 스크롤 없음) -->
  <div class="max-w-full overflow-x-auto">
    <table class="min-w-full border-collapse whitespace-nowrap">
      <thead>
        <tr class="border-b border-border text-sm text-text-muted">
          <th scope="col" class="px-3 py-2 text-left font-normal">멤버</th>
          <th scope="col" class="px-3 py-2 text-left font-normal">최근 점수</th>
          <th
            v-for="m in modules"
            :key="m.layer"
            scope="col"
            class="px-3 py-2 text-left font-normal"
          >
            {{ layerLabel(m.layer) }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr
          v-for="member in members"
          :key="member.userId"
          class="border-b border-border"
          :data-member-row="member.userId"
        >
          <th scope="row" class="px-3 py-2 text-left font-bold">
            <span class="flex items-center gap-2.5"
              ><BuddyFace :name="member.nickname" :size="40" /><RouterLink
                :to="`/users/${member.userId}`"
                class="text-text no-underline hover:underline"
                >{{ member.nickname }}</RouterLink
              ></span
            >
          </th>
          <td
            v-if="restrictedLabel(member, meId)"
            :colspan="modules.length + 1"
            class="px-3 py-2 text-left text-text-muted"
            data-cell="restricted"
          >
            {{ restrictedLabel(member, meId) }}
          </td>
          <template v-else>
            <td class="px-3 py-2 text-left">
              <template v-if="member.lastAttempt">
                {{ member.lastAttempt.score }}/{{ member.lastAttempt.total }}
              </template>
              <span v-else class="text-text-muted">아직 풀지 않음</span>
            </td>
            <td v-for="m in modules" :key="m.layer" class="px-3 py-2 text-left" data-cell>
              {{ cell(member, m.layer) }}
            </td>
          </template>
        </tr>
      </tbody>
    </table>
  </div>
</template>
