<script setup>
// SC-07 분석 개요 탭 위 직무 한 줄 (WP-8 AC24). GET /api/analyses/{id}/job-focus 응답을 받는다 (부르는 쪽은 useJobFocus).
// - job이 있으면 "내 직무(세분류)와 이어지는 곳: 파일 n개 · 개념 m개"와 상위 파일 3개(누르면 파일 탭 그 파일)
// - job이 null(비회원·희망 직무 없음)이면 "직무로 보기" 선택(6개)만. 골라 보는 중이면 한 줄과 함께 선택을 남긴다
// - 실패하면 이 자리에만 한 줄 에러와 다시 시도 (다른 탭은 그대로)
// - UC-8 AC11: job이 있는데 이어지는 파일·개념이 0개면 안내 문구와 대시보드 직무 지도 링크(골라 보는 직무면 ?job=으로 그 직무 지도).
//   대시보드는 회원 화면이라 비회원에게는 안내 문구만 보인다
// - FR-1f AC70: 목표 공고가 있으면(hasPosting) 아래에 요구 스킬 대조(JobPostingSkills)를 붙인다
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import FilePath from '@/components/analysis/FilePath.vue'
import JobPostingSkills from '@/components/job/JobPostingSkills.vue'

const TOP_FILES = 3

const props = defineProps({
  /** job-focus 응답. 불러오기 전이면 null */
  focus: { type: Object, default: null },
  /** 6개 직무 (GET /api/jobs). "직무로 보기" 선택지 */
  jobs: { type: Array, default: () => [] },
  /** ?job=으로 골라 보는 직무 (없으면 null = 내 희망 직무) */
  selectedJob: { type: String, default: null },
  error: { type: String, default: '' },
})

const emit = defineEmits(['select-file', 'select-job', 'retry'])

const job = computed(() => props.focus?.job ?? null)
const topFiles = computed(() => (props.focus?.files ?? []).slice(0, TOP_FILES))
const auth = useAuthStore()
const mapLink = computed(() => ({
  path: '/dashboard',
  query: props.selectedJob ? { job: props.selectedJob } : {},
  hash: '#job-map',
}))
const nothing = computed(
  () => !!job.value && !props.focus.files?.length && !props.focus.concepts?.length,
)
const hasPosting = computed(() => !!props.focus?.hasPosting)
const showSelect = computed(
  () => !!props.focus && (!job.value || !!props.selectedJob) && props.jobs.length > 0,
)
</script>

<template>
  <div
    v-if="error || showSelect || job || hasPosting"
    class="flex flex-col gap-2 border-b border-border pb-4"
    data-section="job-focus"
  >
    <div v-if="error" role="alert" class="flex flex-wrap items-center gap-3 text-sm">
      <p class="m-0 text-danger">{{ error }}</p>
      <button
        type="button"
        class="h-8 rounded-sm border border-border bg-surface px-3 text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
        data-action="retry-job-focus"
        @click="emit('retry')"
      >
        다시 시도
      </button>
    </div>
    <template v-else>
      <template v-if="job">
        <p class="m-0" data-role="job-focus-line">
          {{ selectedJob ? `${job.subClass} 직무` : `내 직무(${job.subClass})` }}와 이어지는 곳:
          파일 {{ focus.files.length }}개 · 개념 {{ focus.concepts.length }}개
        </p>
        <p v-if="nothing" class="m-0 text-sm text-text-muted" data-role="job-focus-empty">
          이 분석의 코드에는 {{ job.subClass }} 직무 카드와 이어지는 곳이 없어요.
          <RouterLink v-if="auth.isLoggedIn" :to="mapLink" class="ms-1" data-action="open-job-map"
            >직무 지도에서 카드 보기</RouterLink
          >
        </p>
        <ul v-if="topFiles.length > 0" class="m-0 flex list-none flex-col gap-1 p-0">
          <li v-for="file in topFiles" :key="file.fileId">
            <button
              type="button"
              class="max-w-full cursor-pointer text-left text-sm text-primary wrap-anywhere hover:underline"
              data-action="open-job-file"
              @click="emit('select-file', file.fileId)"
            >
              <FilePath :path="file.path" />
              <span class="text-text-muted"> · 개념 {{ file.conceptCount }}개</span>
            </button>
          </li>
        </ul>
      </template>
      <label v-if="showSelect" class="flex flex-wrap items-center gap-2 text-sm">
        <span class="text-text-muted">직무로 보기</span>
        <select
          :value="selectedJob ?? ''"
          class="h-9 rounded-sm border border-border bg-surface px-2 text-text"
          data-role="job-select"
          @change="emit('select-job', $event.target.value)"
        >
          <option value="" disabled>직무 고르기</option>
          <option v-for="j in jobs" :key="j.code" :value="j.code">{{ j.name }}</option>
        </select>
      </label>
      <JobPostingSkills v-if="hasPosting" :skills="focus.skills ?? []" />
    </template>
  </div>
</template>
