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
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4" data-section="talk-room">
    <!-- data-coach: FR-1b AC22 이 방을 처음 열 때 한 번 뜨는 말풍선 자리 -->
    <header class="flex flex-col gap-1" data-coach="talk-room">
      <h2 class="m-0 text-lg">말하기</h2>
      <p class="m-0 text-sm text-text-muted">
        내 프로젝트를 내 말로 설명해 봐요. 답하면 코드 근거와 함께 피드백을 받아요.
      </p>
    </header>
    <div
      v-if="guest"
      class="flex flex-col items-start gap-3 rounded-md border border-border bg-surface p-5"
      data-message="talk-signup"
    >
      <p class="m-0">
        면접 질문에 답하고 피드백을 받으려면 가입해 주세요. 내 코드로 분석하면 내 프로젝트 질문이
        만들어져요.
      </p>
      <BaseButton :to="{ name: 'signup' }" data-action="talk-signup">가입하고 답해 보기</BaseButton>
    </div>
    <div
      v-else-if="!mine"
      class="flex flex-col items-start gap-3 rounded-md border border-border bg-surface p-5"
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
      <nav
        v-if="projectId != null"
        class="flex flex-wrap gap-x-4 gap-y-1 text-sm"
        aria-label="말하기 더 보기"
        data-section="talk-links"
      >
        <RouterLink :to="interviewTo('pitch')" data-action="talk-pitch"
          >1분 프로젝트 소개 →</RouterLink
        >
        <RouterLink :to="interviewTo('cover-letter')" data-action="talk-cover-letter"
          >자소서와 맞춰 보기 →</RouterLink
        >
        <RouterLink :to="interviewTo(null)" data-action="talk-project-interview"
          >프로젝트 면접 화면 →</RouterLink
        >
      </nav>
      <!-- AC9: 다른 방과 같은 표시로 AI가 쓴 글임을 알린다 (#582) -->
      <p
        class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
        data-message="talk-ai-note"
      >
        <span>근거로 붙은 파일·줄을 눌러 내 코드에서 확인해요.</span>
        <span>면접 질문과 피드백 글은</span> <FactBadge kind="ai" />
      </p>
      <InterviewTab :key="analysis.id" :analysis-id="analysis.id" />
    </template>
  </div>
</template>
