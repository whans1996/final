<script setup>
// 내 팀 목록 카드 (F-20a AC12). 이름, 역할, 인원, 소개(없으면 생략). 누르면 SC-23.
// featured: 맨 앞 팀은 팀원 얼굴과 이번 주 숫자까지 보인다 (UX-18 시안 teams: 흰 칸에 이름·한 줄·얼굴).
// 숫자는 팀 현황 API(SC-41)에서 읽고, 실패하거나 인원이 적어 숨긴 값이면 그 줄만 뺀다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { ChevronRight } from 'lucide-vue-next'
import { fetchTeamStatus } from '@/api/teams'
import BuddyFace from '@/components/way/BuddyFace.vue'
import { roleLabel } from './teamLabels'

const props = defineProps({
  team: { type: Object, required: true },
  featured: { type: Boolean, default: false },
})

const status = ref(null)
const members = computed(() => status.value?.members ?? [])

const weekRows = computed(() => {
  const s = status.value?.summary
  if (!s || s.totalsHidden) return []
  return [
    { label: '이번 주에 푼 퀴즈', value: `${s.quizCount ?? 0}개` },
    {
      label: '복습 완료율',
      value: s.reviewDoneRate == null ? '계획 없음' : `${s.reviewDoneRate}%`,
    },
  ]
})

watch(
  () => (props.featured ? props.team.id : null),
  async (id) => {
    status.value = null
    if (id == null) return
    try {
      const result = await fetchTeamStatus(id)
      if (props.featured && props.team.id === id) status.value = result ?? null
    } catch {
      // 이번 주 숫자는 곁들임이라 실패하면 줄만 뺀다
    }
  },
  { immediate: true },
)
</script>

<template>
  <!-- 카드 전체가 링크라 BaseCard(as는 태그 이름만 받는다) 대신 같은 카드 토큰 클래스를 링크에 단다 -->
  <RouterLink
    :to="`/teams/${team.id}`"
    class="group flex min-w-0 flex-wrap items-center gap-x-5 gap-y-3 rounded-md bg-surface p-5 text-text no-underline hover:ring-2 hover:ring-way focus-visible:outline-3 focus-visible:outline-offset-3 focus-visible:outline-primary sm:px-6"
    :data-team-card="team.id"
  >
    <div class="min-w-0 flex-[1_1_16rem]">
      <strong class="block text-lg font-extrabold wrap-anywhere" data-role="name">{{
        team.name
      }}</strong>
      <p v-if="team.description" class="m-0 wrap-anywhere" data-role="description">
        {{ team.description }}
      </p>
      <p class="m-0 mt-1 text-sm text-text-muted">
        <span data-role="role">{{ roleLabel(team.myRole) }}</span> ·
        <span data-role="count">{{ team.memberCount }}명</span>
        <span v-if="featured && weekRows.length" data-role="week">
          <template v-for="row in weekRows" :key="row.label">
            · {{ row.label }} {{ row.value }}</template
          >
        </span>
      </p>
    </div>
    <ul
      v-if="featured && members.length > 0"
      class="m-0 flex list-none flex-wrap gap-1.5 ps-0"
      aria-label="팀원"
      data-role="faces"
    >
      <li v-for="m in members" :key="m.userId">
        <BuddyFace :name="m.nickname" :size="48" :label="m.nickname" />
      </li>
    </ul>
    <ChevronRight class="size-5 shrink-0" stroke-width="2.5" aria-hidden="true" />
  </RouterLink>
</template>
