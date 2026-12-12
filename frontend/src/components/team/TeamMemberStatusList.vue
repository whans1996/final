<script setup>
// SC-41 멤버 행 (WP-10 AC11). 서버 순서(팀장 → 가입 순) 그대로 보이고 점수로 정렬하지 않는다 (순위표가 아니다).
// 개인 값이 null인 남의 행은 수치 대신 공개 범위 문구("합계만 공개"·"비공개")를 보인다.
// 공개된 행(본인·자세히 공개)에는 "자세히" 버튼이 있고 누르면 `open`(서랍, AC28). 수치가 null인 행은 열 수 없다.
import BaseBadge from '@/components/common/BaseBadge.vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'
import { restrictedLabel, roleLabel } from './teamLabels'

defineProps({
  /** @type {import('@/api/teams').TeamMemberStatus[]} */
  members: { type: Array, required: true },
})

const emit = defineEmits(['open'])

function restricted(member) {
  if (member.me) return null
  return restrictedLabel(member, null)
}
</script>

<template>
  <RowList :empty="members.length === 0" class="border-t border-border">
    <RowItem v-for="member in members" :key="member.userId" :data-member-row="member.userId">
      <div class="flex flex-col gap-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="font-semibold wrap-anywhere">{{ member.nickname }}</span>
          <BaseBadge v-if="member.me" tone="primary" data-role="me">나</BaseBadge>
          <span class="text-sm text-text-muted">{{ roleLabel(member.role) }}</span>
          <button
            v-if="!restricted(member)"
            type="button"
            class="ms-auto text-sm text-text underline"
            data-action="open-member"
            @click="emit('open', { userId: member.userId, nickname: member.nickname })"
          >
            자세히
          </button>
        </div>
        <p v-if="restricted(member)" class="m-0 text-sm text-text-muted" data-role="restricted">
          {{ restricted(member) }}
        </p>
        <template v-else>
          <p class="m-0 text-sm" data-role="last-study">
            마지막 학습일 {{ member.lastStudyDate ?? '아직 없음' }}
          </p>
          <p class="m-0 text-sm text-text-muted" data-role="counts">
            퀴즈 {{ member.quizCount ?? 0 }} · 복습 {{ member.reviewCount ?? 0 }} · 면접 답변
            {{ member.interviewAnswerCount ?? 0 }}
          </p>
          <p v-if="member.mine || member.notMine" class="m-0 text-sm" data-role="ownership-result">
            <span v-if="member.mine"
              >내 담당 {{ member.mine.correct }}/{{ member.mine.total }}</span
            >
            <span v-if="member.mine && member.notMine"> · </span>
            <span v-if="member.notMine"
              >안 만든 부분 {{ member.notMine.correct }}/{{ member.notMine.total }}</span
            >
          </p>
        </template>
        <ul
          v-if="member.ownedPaths.length > 0"
          class="m-0 flex list-none flex-wrap gap-1 ps-0"
          data-role="owned-paths"
        >
          <li
            v-for="path in member.ownedPaths"
            :key="path"
            class="rounded-sm bg-code-bg px-2 py-0.5 font-mono text-xs text-code-text wrap-anywhere"
          >
            {{ path }}/
          </li>
        </ul>
      </div>
    </RowItem>
  </RowList>
</template>
