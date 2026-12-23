<script setup>
// UX-17 AC35 대시보드 "어떤 프로젝트를 공부할까요?": 끝난 분석이 둘 이상인데 아직 고르지 않았으면 이어서 하기 자리에 먼저 보인다.
// 고르면 이어서 하기·오늘의 길·왜이코드 길이 모두 그 프로젝트를 따른다. 바꾸는 줄은 대시보드 맨 위에 남는다 (DashboardView).
// UX-18: 프로젝트마다 갈림길 하나.
import { ArrowRight } from 'lucide-vue-next'
import WayBuddy from '@/components/way/WayBuddy.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'

defineProps({
  /** 끝난 분석이 있는 프로젝트 [{ projectId, projectName, next }] (next: 다음 할 일 글, 없으면 null) */
  projects: { type: Array, required: true },
  /** 전에 골랐는데 다시 묻는 까닭. 처음 고르는 것이면 빈 글 */
  reason: { type: String, default: '' },
  /** 고른 뒤 새로 끝난 분석 ID */
  newIds: { type: Array, default: () => [] },
})
const emit = defineEmits(['choose'])
</script>

<template>
  <div class="flex h-full flex-col gap-4">
    <div class="flex flex-col sm:items-center sm:text-center">
      <WayBuddy :size="120" pose="tilt" mood="curious" class="mb-2 self-center" />
      <h2 class="m-0 text-xl font-black sm:text-[2rem]">어떤 프로젝트를 공부할까요?</h2>
      <p v-if="reason" class="m-0 mt-1 text-base font-bold" role="status" data-role="ask-reason">
        {{ reason }}
      </p>
      <p class="m-0 mt-1 text-base text-text-muted">
        고르면 그 프로젝트의 다음 할 일이 바로 나와요.
      </p>
    </div>
    <ul class="way-fork m-0 w-full max-w-[45rem] list-none self-center">
      <li v-for="p in projects" :key="p.projectId">
        <button
          type="button"
          class="press flex min-h-16 w-full cursor-pointer items-center gap-4 rounded-sm border-0 bg-surface-raised px-5 py-3.5 text-left text-text [--edge:var(--vn-edge)] [--line:var(--vn-edge)] hover:bg-way-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          data-action="choose-project"
          :data-project="p.projectId"
          @click="emit('choose', p.projectId)"
        >
          <span class="flex min-w-0 flex-1 flex-col">
            <span class="flex flex-wrap items-center gap-2">
              <strong class="text-lg leading-snug wrap-anywhere">{{ p.projectName }}</strong>
              <BaseBadge v-if="newIds.includes(p.analysisId)" tone="primary">새 분석</BaseBadge>
            </span>
            <!-- 다음 할 일을 모르면(앞 5개 밖이거나 못 불러옴) 아무 말도 하지 않는다 -->
            <span v-if="p.next" class="text-base text-text-muted wrap-anywhere">{{ p.next }}</span>
          </span>
          <ArrowRight class="size-6 shrink-0" aria-hidden="true" />
        </button>
      </li>
    </ul>
  </div>
</template>
