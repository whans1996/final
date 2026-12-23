<script setup>
// 내 팀 목록 카드 (F-20a AC12). 이름, 역할, 인원, 소개(없으면 생략). 누르면 SC-23.
// featured(UX-17 시안 Teams): 맨 앞 팀은 주황 큰 카드로 팀원 얼굴과 이번 주 숫자까지 보인다.
// 숫자는 팀 현황 API(SC-41)에서 읽고, 실패하거나 인원이 적어 숨긴 값이면 그 줄만 뺀다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import { fetchTeamStatus } from '@/api/teams'
import BaseBadge from '@/components/common/BaseBadge.vue'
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
    class="group flex min-w-0 flex-col gap-4 rounded-md p-5 no-underline focus-visible:outline-3 focus-visible:outline-offset-3 focus-visible:outline-primary sm:p-7"
    :class="featured ? 'bg-way text-on-way' : 'bg-surface text-text hover:ring-2 hover:ring-rail'"
    :data-team-card="team.id"
  >
    <div class="flex flex-wrap items-center gap-x-4 gap-y-3">
      <div class="min-w-0 flex-[1_1_13rem]">
        <strong
          class="block font-black wrap-anywhere"
          :class="featured ? 'text-xl sm:text-2xl' : 'text-lg'"
          data-role="name"
          >{{ team.name }}</strong
        >
        <p v-if="team.description" class="m-0 mt-1 wrap-anywhere" data-role="description">
          {{ team.description }}
        </p>
      </div>
      <span
        v-if="featured"
        class="inline-flex min-h-13 items-center gap-2 rounded-full bg-night px-6 font-bold text-night-text"
        >팀 열기<ArrowRight class="size-5" stroke-width="3" aria-hidden="true"
      /></span>
      <ArrowRight v-else class="size-5 shrink-0" stroke-width="3" aria-hidden="true" />
    </div>

    <ul
      v-if="featured && members.length > 0"
      class="m-0 flex list-none flex-wrap gap-x-5 gap-y-2 ps-0"
      aria-label="팀원"
      data-role="faces"
    >
      <li v-for="m in members" :key="m.userId" class="flex items-center gap-2 font-bold">
        <span
          class="grid size-10 shrink-0 place-items-center rounded-full bg-night text-night-text"
          aria-hidden="true"
          >{{ m.nickname.slice(0, 1) }}</span><span class="wrap-anywhere">{{ m.nickname }}</span>
      </li>
    </ul>

    <!-- 주황 판 안의 흰 표: 이 팀의 이번 주 (팀 상세·현황과 같은 값) -->
    <dl v-if="featured" class="m-0 rounded-md bg-surface px-5 py-1 text-text" data-role="week">
      <div class="flex min-h-13 items-center gap-3">
        <dt class="flex-1">내 역할</dt>
        <dd class="m-0 text-lg font-black" data-role="role">{{ roleLabel(team.myRole) }}</dd>
      </div>
      <div class="flex min-h-13 items-center gap-3 border-t-2 border-border">
        <dt class="flex-1">함께하는 사람</dt>
        <dd class="m-0 text-lg font-black" data-role="count">{{ team.memberCount }}명</dd>
      </div>
      <div
        v-for="row in weekRows"
        :key="row.label"
        class="flex min-h-13 items-center gap-3 border-t-2 border-border"
      >
        <dt class="flex-1">{{ row.label }}</dt>
        <dd class="m-0 text-lg font-black">{{ row.value }}</dd>
      </div>
    </dl>
    <p v-else class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted">
      <BaseBadge data-role="role">{{ roleLabel(team.myRole) }}</BaseBadge>
      <span data-role="count">{{ team.memberCount }}명</span>
    </p>
  </RouterLink>
</template>
