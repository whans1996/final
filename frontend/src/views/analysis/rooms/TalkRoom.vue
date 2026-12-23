<script setup>
// FR-1a 말하기 방 (/analyses/:id/talk). 이 분석의 면접 질문·답·피드백(I-1a, 프로젝트 면접 화면과 같은 InterviewTab)을 바로 보이고,
// 1분 소개(피치)·자소서는 프로젝트 면접 화면 탭으로 잇는다. 면접 질문은 분석 주인만 만들고 답한다.
// 비회원(샘플 포함)은 "가입하고 답해 보기"(AC11), 남의 공개 분석을 보는 회원은 내 분석에서 답하라고 안내한다.
// 답변↔코드 대조·꼬리 질문·받아쓰기(FR-1e)는 InterviewTab 안에서 붙는다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useAnalysisRoomContext } from '@/composables/useAnalysisRoom'
import InterviewTab from '@/components/interview/InterviewTab.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from '@/views/landing/links'
import FactBadge from '@/components/analysis/room/FactBadge.vue'

const ctx = useAnalysisRoomContext()
const { analysis, mine, guest } = ctx
const projectId = computed(() => analysis.value.project?.id ?? null)
function interviewTo(tab) {
  return {
    name: 'project-interview',
    params: { id: String(projectId.value) },
    query: { ...(tab ? { tab } : {}), analysisId: String(analysis.value.id) },
  }
}
const PILL =
  'inline-flex min-h-11 items-center rounded-full bg-field px-4.5 text-sm font-semibold text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4" data-section="talk-room">
    <!-- data-coach: FR-1b AC22 이 방을 처음 열 때 한 번 뜨는 말풍선 자리 -->
    <header
      class="flex flex-wrap items-center justify-between gap-x-6 gap-y-3"
      data-coach="talk-room"
    >
      <div class="flex flex-wrap items-center gap-x-4 gap-y-1">
        <h2 class="m-0 text-lg">내 프로젝트를 내 말로 설명해 봐요</h2>
        <!-- AC9: 다른 방과 같은 표시로 AI가 쓴 글임을 알린다 (#582) -->
        <p
          v-if="mine"
          class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
          data-message="talk-ai-note"
        >
          면접 질문과 피드백 글 <FactBadge kind="ai" />
        </p>
      </div>
      <nav
        v-if="mine && projectId != null"
        class="flex flex-wrap gap-2"
        aria-label="말하기 더 보기"
        data-section="talk-links"
      >
        <RouterLink :to="interviewTo('pitch')" :class="PILL" data-action="talk-pitch"
          >1분 소개</RouterLink
        >
        <RouterLink :to="interviewTo('cover-letter')" :class="PILL" data-action="talk-cover-letter"
          >자소서와 맞춰 보기</RouterLink
        >
        <RouterLink :to="interviewTo(null)" :class="PILL" data-action="talk-project-interview"
          >프로젝트 면접</RouterLink
        >
      </nav>
    </header>
    <div
      v-if="guest"
      class="flex flex-col items-start gap-3 rounded-md bg-surface p-6"
      data-message="talk-signup"
    >
      <p class="m-0">
        면접 질문에 답하고 피드백을 받으려면 가입해 주세요. 내 코드로 분석하면 내 프로젝트 질문이
        만들어져요.
      </p>
      <BaseButton :to="SIGNUP_TO" data-action="talk-signup">가입하고 답해 보기</BaseButton>
    </div>
    <div
      v-else-if="!mine"
      class="flex flex-col items-start gap-3 rounded-md bg-surface p-6"
      data-message="talk-not-mine"
    >
      <p class="m-0">
        면접 질문은 분석 주인만 답할 수 있어요. 내 코드로 분석하면 내 질문으로 연습해요.
      </p>
      <BaseButton :to="{ name: 'analysis-new' }" variant="secondary" data-action="talk-analyze">
        내 코드로 분석하기
      </BaseButton>
    </div>
    <template v-else>
      <InterviewTab :key="analysis.id" :analysis-id="analysis.id" />
    </template>
  </div>
</template>
