<script setup>
// SC-24 팀 목표 하나의 멤버별 진행 (F-20c AC12). 달성 판정은 서버 값을 그대로 쓴다.
// NU-1g AC-T5 팀 목표 길 (시안 Q-Career-Team "팀 분석"): 들어올 때 길이 달성한 팀원까지 1.2초에 한 번 그려지고 팀원 점이 차례로 찍힌다.
// 길은 팀원 목록(ol, "팀원 N명 중 M명 달성") 하나이고 점마다 이름·달성(○·–)·정답률을 붙인다 (NU-3 A5: 같은 내용을
// 도식과 아래 목록으로 두 번 보이지 않는다). "다시 보기"가 한 번 더 그린다.
// 동작 줄이기면 끝 상태로 바로 보이고 "다시 보기"가 없다.
import { computed, ref } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { useSeenOnce } from '@/composables/useSeenOnce'
import { attemptRate, challengeStatusLabel, shortDate } from './teamLabels'

const props = defineProps({
  challenge: { type: Object, required: true },
})

const pathRoot = ref(null)
const { seen, reduced, replay } = useSeenOnce(pathRoot, { threshold: 0.3 })

// 달성한 팀원을 앞에 두고(서버 순서 유지) 길 위에 고르게 놓는다. 길은 4%~96%
const stations = computed(() => {
  const members = [...props.challenge.members].sort(
    (a, b) => Number(Boolean(b.achieved)) - Number(Boolean(a.achieved)),
  )
  const n = members.length
  return members.map((m, i) => ({
    userId: m.userId,
    nickname: m.nickname,
    initial: [...(m.nickname ?? '?')][0]?.toUpperCase() ?? '?',
    achieved: Boolean(m.achieved),
    attempt: m.attempt ?? null,
    left: n <= 1 ? 50 : 8 + (i * 84) / (n - 1),
    // 점은 길(1.2초) 안팎에 모두 찍는다: 사람이 많으면 간격을 줄인다
    delay: `${(0.3 + i * Math.min(0.3, 1.2 / n)).toFixed(2)}s`,
  }))
})
// 팀은 최대 10명이라 좁은 화면에서 점이 겹치지 않게 6명이 넘으면 점을 줄이고 이름을 뺀다(이름은 아래 접힌 "팀원별 결과 보기"에 있다)
const crowded = computed(() => stations.value.length > 6)
const stationLabel = (s) => `${s.achieved ? '○' : '–'}${crowded.value ? '' : ` ${s.nickname}`}`
// 길(4%~96%) 안에서 마지막으로 달성한 팀원 점까지 채운다
const fillPercent = computed(() => {
  const done = stations.value.filter((s) => s.achieved)
  if (!done.length) return 0
  return Math.round(((done[done.length - 1].left - 4) / 92) * 100)
})
const pathLabel = computed(
  () => `팀원 ${props.challenge.memberCount}명 중 ${props.challenge.achievedMemberCount}명 달성`,
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-2" :data-challenge="challenge.challengeId">
    <p class="flex flex-wrap items-center gap-2">
      <strong data-role="goal">
        정답률 {{ challenge.targetRate }}% 이상 · {{ shortDate(challenge.startDate) }} ~
        {{ shortDate(challenge.endDate) }}
      </strong>
      <!-- 진행 중만 primary로 강조한다 (예정·종료는 neutral) -->
      <BaseBadge :tone="challenge.status === 'ONGOING' ? 'primary' : 'neutral'" data-role="status">
        {{ challengeStatusLabel(challenge) }}
      </BaseBadge>
      <button
        v-if="!reduced && stations.length"
        type="button"
        class="ms-auto inline-flex min-h-11 items-center rounded-sm border border-dashed border-border px-3 text-sm text-text-muted hover:border-evidence hover:text-text"
        data-action="replay-goal-path"
        @click="replay"
      >
        다시 보기
      </button>
    </p>

    <ol
      v-if="stations.length"
      ref="pathRoot"
      class="relative m-0 mt-2 h-32 min-w-0 list-none ps-0"
      :aria-label="pathLabel"
      data-role="goal-path"
      :data-drawn="seen ? 'true' : 'false'"
    >
      <li
        class="absolute inset-x-[4%] top-[20px] h-1 rounded-full bg-border"
        aria-hidden="true"
        data-role="goal-track"
      >
        <i
          class="absolute inset-y-0 left-0 origin-left rounded-full bg-evidence"
          :class="
            seen
              ? 'scale-x-100 transition-transform duration-[1200ms] ease-(--vn-ease) motion-reduce:transition-none'
              : 'scale-x-0 transition-none'
          "
          :style="{ width: `${fillPercent}%`, transitionDelay: seen ? '0.2s' : '0s' }"
          data-role="goal-line"
        ></i>
      </li>
      <li
        v-for="s in stations"
        :key="s.userId"
        class="absolute top-0 flex -translate-x-1/2 flex-col items-center gap-1"
        :class="[
          crowded ? 'w-8' : 'w-12 sm:w-20',
          seen
            ? 'scale-100 opacity-100 transition-[opacity,scale] duration-[400ms] ease-(--vn-ease) motion-reduce:transition-none'
            : 'scale-40 opacity-0 transition-none',
        ]"
        :style="{ left: `${s.left}%`, transitionDelay: seen ? s.delay : '0s' }"
        :data-station="s.userId"
        :data-challenge-member="s.userId"
        :data-achieved="s.achieved ? 'true' : 'false'"
      >
        <span
          class="grid place-items-center rounded-full border-[3px] font-bold"
          :class="[
            crowded ? 'size-8 text-xs' : 'size-11',
            s.achieved
              ? 'border-evidence bg-primary-soft text-primary'
              : 'border-dashed border-border bg-surface text-text-muted',
          ]"
          aria-hidden="true"
          >{{ s.initial }}</span
        >
        <!-- 상태는 색만이 아니라 모양으로도: 달성 ○, 아직 – (사람이 많으면 이름은 화면 읽기용 글로만) -->
        <small
          class="max-w-full truncate text-xs"
          :class="s.achieved ? 'font-bold text-text' : 'text-text-muted'"
          data-role="station-label"
          >{{ stationLabel(s) }}</small
        >
        <span v-if="crowded" class="sr-only">{{ s.nickname }}</span>
        <span class="sr-only">{{ s.achieved ? '달성' : '미달성' }},</span>
        <!-- NU-3 A5: 점수는 따로 된 목록 대신 그 팀원 점 아래에 붙인다 -->
        <small
          class="max-w-full truncate text-xs text-text-muted"
          :title="s.attempt ? `${s.attempt.score}/${s.attempt.total} 정답` : undefined"
          data-role="result"
          >{{ s.attempt ? `${attemptRate(s.attempt)}%` : '풀이 없음' }}</small
        >
      </li>
    </ol>

    <!-- 7명 이상이면 점에서 이름을 빼므로, 같은 첫 글자 팀원을 구별할 수 있게 접힌 목록으로 이름·달성·결과를 둔다 (Codex P2) -->
    <details v-if="crowded" class="text-sm" data-role="crowded-results">
      <summary class="cursor-pointer text-text-muted">팀원별 결과 보기</summary>
      <ul class="m-0 mt-1 flex list-none flex-wrap gap-x-4 gap-y-1 p-0">
        <li v-for="s in stations" :key="s.userId">
          {{ s.achieved ? '○' : '–' }} {{ s.nickname }} ·
          {{ s.attempt ? `${attemptRate(s.attempt)}%` : '풀이 없음' }}
        </li>
      </ul>
    </details>

    <p class="flex flex-wrap items-center gap-2">
      <span data-role="progress"
        >{{ challenge.achievedMemberCount }}/{{ challenge.memberCount }}명 달성</span
      >
      <BaseBadge v-if="challenge.achieved" tone="primary" data-role="achieved">달성</BaseBadge>
      <BaseBadge v-else-if="challenge.status === 'ENDED'" tone="danger" data-role="missed">
        미달성
      </BaseBadge>
    </p>
  </div>
</template>
