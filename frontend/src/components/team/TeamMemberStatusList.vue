<script setup>
// SC-41 멤버 행 (WP-10 AC11, NU-3 AC20). 서버 순서(팀장 → 가입 순) 그대로 보이고 점수로 정렬하지 않는다 (순위표가 아니다).
// 1024 이상에서 한 줄: 이름·나·역할 · 활동 요약(마지막 학습·퀴즈) · 담당 결과 한 문장("담당 2곳 모두 설명했어요") · 자세히.
// 자세한 숫자(퀴즈·복습·면접 답변, 내 담당·안 만든 부분 정답, 담당 폴더)는 "자세히"(details)를 펼쳐야 보이고,
// 그 안의 "주별 기록 보기"가 서랍을 연다(`open`, AC28). 개인 값이 null인 남의 행은 수치 대신 공개 범위 문구("합계만 공개"·"비공개").
// 담당 결과는 담당 지도 폴더(folders)의 understoodBy로 센다. 프로젝트를 고르지 않았으면(folders null) "담당 n곳"만 적는다.
import StateIcon from '@/components/common/StateIcon.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'
import { restrictedLabel, roleLabel } from './teamLabels'

const props = defineProps({
  /** @type {import('@/api/teams').TeamMemberStatus[]} */
  members: { type: Array, required: true },
  /** 담당 지도 폴더 (프로젝트를 고르지 않았으면 null) @type {import('@/api/teams').OwnershipFolder[] | null} */
  folders: { type: Array, default: null },
})

const emit = defineEmits(['open'])

function restricted(member) {
  if (member.me) return null
  return restrictedLabel(member, null)
}

function hasDetail(member) {
  return !restricted(member) || member.ownedPaths.length > 0
}

/** 글자 모양(■◧□) → 상태 아이콘 (UX-1, AU-1 AC51) */
const MARK_STATE = { '■': 'done', '◧': 'partial', '□': 'todo' }

/** 담당 결과 한 문장 (모양 ■◧□ + 글자). 공개하지 않은 행·담당 없는 행은 null */
function ownershipSentence(member) {
  const total = member.ownedPaths.length
  if (restricted(member) || total === 0) return null
  if (!props.folders) return { mark: '', text: `담당 ${total}곳` }
  // 공개 범위가 숨김(HIDDEN)인 회원은 서버가 팀 집계(understoodBy)에서 늘 빼므로 지도로 판정하지 않는다 (본인만 이 행을 본다, Codex P2)
  if (member.shareLevel === 'HIDDEN') {
    return { mark: '', text: `담당 ${total}곳 · 공개 범위가 숨김이라 팀 집계에 넣지 않아요` }
  }
  const explained = member.ownedPaths.filter((path) =>
    props.folders.some(
      (f) => f.path === path && f.understoodBy.some((m) => m.userId === member.userId),
    ),
  ).length
  if (explained === total) return { mark: '■', text: `담당 ${total}곳 모두 설명했어요` }
  if (explained === 0) return { mark: '□', text: `담당 ${total}곳 중 아직 설명한 곳이 없어요` }
  return { mark: '◧', text: `담당 ${total}곳 중 ${explained}곳 설명했어요` }
}
</script>

<template>
  <RowList :empty="members.length === 0" class="[&>li:last-child]:border-b-0">
    <RowItem v-for="member in members" :key="member.userId" :data-member-row="member.userId">
      <component
        :is="hasDetail(member) ? 'details' : 'div'"
        class="group min-w-0"
        :data-role="hasDetail(member) ? 'member-detail' : undefined"
      >
        <component
          :is="hasDetail(member) ? 'summary' : 'div'"
          class="flex min-w-0 list-none flex-wrap items-center gap-x-3 gap-y-1 lg:flex-nowrap [&::-webkit-details-marker]:hidden"
          :class="hasDetail(member) ? 'cursor-pointer' : ''"
          data-role="member-line"
        >
          <span class="flex shrink-0 items-center gap-2">
            <span
              class="grid size-10 shrink-0 place-items-center rounded-full bg-primary-soft font-bold text-primary"
              aria-hidden="true"
              >{{ member.nickname.slice(0, 1) }}</span
            >
            <span class="font-semibold wrap-anywhere">{{ member.nickname }}</span>
            <BaseBadge v-if="member.me" tone="primary" data-role="me">나</BaseBadge>
            <span class="text-sm text-text-muted">{{ roleLabel(member.role) }}</span>
          </span>
          <span class="min-w-0 text-sm lg:truncate" data-role="activity">
            <span v-if="restricted(member)" class="text-text-muted" data-role="restricted">{{
              restricted(member)
            }}</span>
            <template v-else>
              <span data-role="last-study"
                >마지막 학습 {{ member.lastStudyDate ?? '아직 없음' }}</span
              >
              · 퀴즈 {{ member.quizCount ?? 0 }}
            </template>
          </span>
          <span
            v-if="ownershipSentence(member)"
            class="min-w-0 text-sm lg:truncate"
            data-role="ownership-sentence"
            ><StateIcon
              v-if="ownershipSentence(member).mark"
              :state="MARK_STATE[ownershipSentence(member).mark]"
              class="mr-1"
            />{{ ownershipSentence(member).text }}</span
          >
          <span
            v-if="hasDetail(member)"
            class="ms-auto inline-flex min-h-11 shrink-0 items-center gap-1 text-sm font-semibold"
          >
            자세히
            <span aria-hidden="true" class="font-mono group-open:hidden">▸</span>
            <span aria-hidden="true" class="hidden font-mono group-open:inline">▾</span>
          </span>
        </component>
        <div
          v-if="hasDetail(member)"
          class="motion-drop flex flex-col gap-1 pt-2"
          data-role="member-detail-body"
        >
          <template v-if="!restricted(member)">
            <p class="m-0 text-sm text-text-muted" data-role="counts">
              퀴즈 {{ member.quizCount ?? 0 }} · 복습 {{ member.reviewCount ?? 0 }} · 면접 답변
              {{ member.interviewAnswerCount ?? 0 }}
            </p>
            <p
              v-if="member.mine || member.notMine"
              class="m-0 text-sm"
              data-role="ownership-result"
            >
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
          <button
            v-if="!restricted(member)"
            type="button"
            class="mt-1 min-h-11 cursor-pointer self-start rounded-full border-0 bg-field px-4.5 text-sm font-semibold text-text hover:bg-primary-soft"
            data-action="open-member"
            @click="emit('open', { userId: member.userId, nickname: member.nickname })"
          >
            주별 기록 보기
          </button>
        </div>
      </component>
    </RowItem>
  </RowList>
</template>
