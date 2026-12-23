<script setup>
// SC-29 팀 프로젝트 "직무 분포" (WP-8 AC25). 응답 jobs(코드 개념 많은 순, 같으면 고정 순서)를 행으로:
// 직무 이름, "희망 n명", "코드 개념 m개" 막대(가장 많은 직무 기준 길이). 코드 개념은 있는데 희망자가 없으면 "희망자 없음" 칩.
// 코드 개념이 모두 0이면 절을 그리지 않는다. HIDDEN 멤버는 서버가 이미 뺐다 (WP-1 합계 규칙)
import { computed } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'

const props = defineProps({
  /** [{ code, name, memberCount, conceptCount }] */
  jobs: { type: Array, default: () => [] },
})

const max = computed(() => Math.max(0, ...props.jobs.map((j) => j.conceptCount)))
const width = (count) => `${max.value > 0 ? Math.round((count / max.value) * 100) : 0}%`
</script>

<template>
  <section
    v-if="max > 0"
    class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    data-section="job-distribution"
  >
    <h2 class="m-0 text-lg font-bold">직무 분포</h2>
    <p class="m-0 text-sm text-text-muted">
      팀원이 바라는 직무와, 팀 코드에서 그 직무 능력단위에 걸린 개념 수예요.
    </p>
    <ul class="m-0 list-none p-0 [&>li:last-child]:border-b-0">
      <li
        v-for="job in jobs"
        :key="job.code"
        class="flex flex-col gap-1 border-b border-border py-2"
        :data-job="job.code"
      >
        <div class="flex flex-wrap items-baseline gap-x-3 gap-y-1">
          <strong>{{ job.name }}</strong>
          <span class="text-sm text-text-muted">희망 {{ job.memberCount }}명</span>
          <BaseBadge
            v-if="job.conceptCount > 0 && job.memberCount === 0"
            tone="warning"
            data-role="no-members"
            >희망자 없음</BaseBadge
          >
        </div>
        <div class="flex items-center gap-2">
          <div class="h-3.5 flex-1 overflow-hidden rounded-full bg-field">
            <div
              class="h-full rounded-full bg-primary"
              data-role="bar"
              :style="{ width: width(job.conceptCount) }"
            ></div>
          </div>
          <span class="min-w-24 text-right text-sm">코드 개념 {{ job.conceptCount }}개</span>
        </div>
      </li>
    </ul>
  </section>
</template>
