<script setup>
// SC-04 대시보드 "학습 현황"·"이어서 학습" (L-1c AC14). 한 요청(GET /api/users/me/learning-summary)의 결과를 두 절로 그린다.
// 학습함·읽음은 공개 카드 수, 정답률은 푼 퀴즈가 없으면 "-". 이어서 학습은 아직 풀지 않은 내 분석 퀴즈 최대 3개다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import AsyncState from '@/components/common/AsyncState.vue'

const props = defineProps({
  /** LearningSummaryResponse. 불러오기 전이면 null */
  summary: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  /** 분석이 하나도 없는지 (빈 이어서 학습에 "분석 요청" 링크를 보일지) */
  noAnalyses: { type: Boolean, default: false },
})

const emit = defineEmits(['retry'])

const more = computed(() =>
  props.summary ? props.summary.continueTotal - props.summary.continueQuizzes.length : 0,
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <AsyncState :loading="loading" :error="error" @retry="emit('retry')">
      <template v-if="summary">
        <section data-section="learning-stats">
          <h2 class="mb-3">학습 현황</h2>
          <dl class="m-0 grid grid-cols-2 gap-3 sm:grid-cols-4">
            <div class="rounded-md bg-bg px-3 py-2" data-stat="learned">
              <dt class="text-sm text-text-muted">학습함</dt>
              <dd class="m-0 text-xl font-bold">{{ summary.learnedCount }}</dd>
            </div>
            <div class="rounded-md bg-bg px-3 py-2" data-stat="read">
              <dt class="text-sm text-text-muted">읽음</dt>
              <dd class="m-0 text-xl font-bold">{{ summary.readCount }}</dd>
            </div>
            <div class="rounded-md bg-bg px-3 py-2" data-stat="accuracy">
              <dt class="text-sm text-text-muted">정답률</dt>
              <dd class="m-0 text-xl font-bold">
                {{ summary.quizAccuracy == null ? '-' : `${summary.quizAccuracy}%` }}
              </dd>
            </div>
            <div class="rounded-md bg-bg px-3 py-2" data-stat="wrong-notes">
              <dt class="text-sm text-text-muted">오답 노트</dt>
              <dd class="m-0 text-xl font-bold">
                <RouterLink to="/review?tab=wrong" data-action="stat-wrong-notes"
                  >{{ summary.wrongNoteCount }}개</RouterLink
                >
              </dd>
            </div>
          </dl>
        </section>

        <section data-section="continue">
          <h2 class="mb-3">이어서 학습</h2>
          <div v-if="summary.continueQuizzes.length === 0" class="flex flex-col items-start gap-2">
            <!-- NU-2 AC3: 분석이 없으면 푼 퀴즈도 없다. 칭찬 대신 빈 상태 문구 -->
            <p v-if="noAnalyses" class="text-text-muted" data-message="continue-none">
              아직 푼 퀴즈가 없어요. 첫 분석을 요청하면 퀴즈가 만들어져요.
            </p>
            <p v-else class="text-text-muted" data-message="continue-empty">
              모든 퀴즈를 풀었어요.
            </p>
            <RouterLink v-if="noAnalyses" to="/analyses/new" data-action="new-analysis"
              >분석 요청</RouterLink
            >
          </div>
          <template v-else>
            <ul class="m-0 flex list-none flex-col gap-2 p-0">
              <li
                v-for="q in summary.continueQuizzes"
                :key="q.quizId"
                class="flex min-w-0 items-center justify-between gap-3 rounded-md border border-border px-3 py-2"
                :data-continue-analysis="q.analysisId"
              >
                <span class="min-w-0 truncate">
                  <strong>{{ q.analysisTitle }}</strong>
                  <span class="text-sm text-text-muted"> · {{ q.questionCount }}문항</span>
                </span>
                <RouterLink
                  :to="`/analyses/${q.analysisId}/quiz`"
                  class="shrink-0 text-sm"
                  data-action="solve-quiz"
                  >퀴즈 풀기</RouterLink
                >
              </li>
            </ul>
            <p v-if="more > 0" class="mt-2 text-sm text-text-muted" data-message="continue-more">
              외 {{ more }}개
            </p>
          </template>
        </section>
      </template>
    </AsyncState>
  </div>
</template>
