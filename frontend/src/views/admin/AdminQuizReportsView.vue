<script setup>
// 관리자 퀴즈 문항 신고 (UC-2 R1 AC15). 상태 탭(처리 전·인정·기각)마다 신고된 문항을 한 행으로 보인다:
// 질문·코드·보기(정답 표시)·해설·생성 때 확인한 근거 인용·신고 수·사유 칩·최근 설명. 처리 전 행에는 "인정(무효)"·"기각" 버튼이 있고,
// 처리하면 지금 쪽을 다시 받는다 (AdminCommunityReportsView와 같은 처리).
// NU-1h AC-H3: 신고 3종 공유 탭 머리(ReportTabs) 아래 문항마다 카드. 연출은 하나 — 목록이 들어오면 "표시된 정답"에
// 빨간 펜 동그라미(RedPen circle)를 한 번 그린다 (동작 줄이기면 다 그린 채). "· 표시된 정답" 글자가 뜻을 말한다.
import { computed, onMounted, ref, watch } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import PageNav from '@/components/common/PageNav.vue'
import RowList from '@/components/common/RowList.vue'
import ReportTabs from '@/components/admin/ReportTabs.vue'
import RedPen from '@/components/motion/RedPen.vue'
import { formatDateTime } from '@/components/community/boardTypes'
import {
  QUIZ_REPORT_PAGE_SIZE,
  acceptQuizReport,
  fetchQuizReports,
  rejectQuizReport,
} from '@/api/adminQuizReports'
import { QUIZ_REPORT_REASONS } from '@/api/quizzes'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'

const STATUSES = [
  { value: 'OPEN', label: '처리 전' },
  { value: 'ACCEPTED', label: '인정' },
  { value: 'REJECTED', label: '기각' },
]

const status = ref('OPEN')
const items = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const loadError = ref('')
const actionError = ref('')
const latest = useLatestRequest()

// 빨간 펜은 첫 진입에 한 번만 그린다. 처음 목록이 들어오면 켜고(그 뒤 끄지 않는다), 그 뒤 탭·쪽을 바꾸거나 처리해
// 다시 받을 때는 새로 그려지는 카드의 그리기 애니메이션을 지워 다 그린 채로 보인다
const penPlay = ref(false)
const penSettled = ref(false)
// RedPen은 그리기 애니메이션을 인라인 style로 주므로, 다 그린 채로 두려면 important로 덮어야 한다 (RedPen 부품은 그대로 둔다)
const PEN_STILL = '[&_[data-role=pen-stroke]]:animate-none!'

async function load({ quiet = false } = {}) {
  if (penPlay.value) penSettled.value = true
  const req = latest.begin()
  if (!quiet) loading.value = true
  loadError.value = ''
  try {
    const result = await fetchQuizReports({
      status: status.value,
      page: page.value,
      size: QUIZ_REPORT_PAGE_SIZE,
    })
    if (!req.isCurrent()) return
    items.value = result.items
    total.value = result.total
  } catch (e) {
    if (req.isCurrent()) loadError.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

onMounted(load)

// 목록이 처음 들어오면 표시된 정답에 빨간 펜을 한 번 그린다 (그 뒤로는 그린 채로 둔다)
watch([loading, () => items.value.length], ([isLoading, count]) => {
  if (!isLoading && count > 0) penPlay.value = true
})

function onStatusChange(next) {
  status.value = next
  page.value = 1
  load()
}

function onPageChange(next) {
  page.value = next
  load()
}

const reasonLabel = (value) => QUIZ_REPORT_REASONS.find((r) => r.value === value)?.label ?? value
const reasonsOf = (row) => Object.entries(row.reasons ?? {})

// 처리 확인창: { kind: 'accept' | 'reject', row }
const pending = ref(null)
const processing = ref(false)
const dialogOpen = computed({
  get: () => pending.value !== null,
  set: (open) => {
    if (!open) pending.value = null
  },
})
const dialog = computed(() => {
  if (!pending.value) return { title: '' }
  return pending.value.kind === 'accept'
    ? {
        title: '신고를 인정할까요?',
        message:
          '이 문항을 무효로 해 모든 사람의 퀴즈·오답 노트·정답률에서 빼요. 분석 주인도 다시 보이게 할 수 없어요.',
        confirmLabel: '인정',
        danger: true,
      }
    : {
        title: '신고를 기각할까요?',
        message: '문항은 그대로 두고 신고만 처리해요.',
        confirmLabel: '기각',
        danger: false,
      }
})

async function confirmAction() {
  const { kind, row } = pending.value
  processing.value = true
  actionError.value = ''
  try {
    if (kind === 'accept') await acceptQuizReport(row.questionId)
    else await rejectQuizReport(row.questionId)
    await load({ quiet: true })
    if (items.value.length === 0 && total.value > 0 && page.value > 1) {
      page.value = Math.max(1, Math.ceil(total.value / QUIZ_REPORT_PAGE_SIZE))
      load()
    }
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    processing.value = false
    pending.value = null
  }
}
</script>

<template>
  <section class="flex flex-col gap-6">
    <!-- NU-1h AC-H3: 신고 3종이 같은 탭 머리를 쓴다 (탭 = RouterLink, 라우트 그대로) -->
    <ReportTabs />
    <div class="flex flex-col gap-2">
      <h2 class="m-0 text-xl">퀴즈 신고</h2>
      <p class="m-0 max-w-[44em] text-base text-text-muted">
        학습자가 "문항이 틀렸어요"라고 신고한 퀴즈 문항이에요. 인정하면 문항이 무효가 되어 퀴즈·오답
        노트·정답률에서 빠져요.
      </p>
    </div>
    <FilterTabs
      :model-value="status"
      :items="STATUSES"
      label="신고 상태"
      @update:model-value="onStatusChange"
    />
    <p v-if="actionError" class="m-0 text-danger" role="alert">{{ actionError }}</p>

    <RowList
      framed
      :loading="loading"
      :error="loadError"
      :empty="items.length === 0"
      empty-message="신고된 문항이 없어요"
      @retry="load"
    >
      <li
        v-for="row in items"
        :key="row.questionId"
        class="mb-4 flex flex-col gap-3.5 rounded-md border border-border bg-surface p-6 shadow-1 dark:bg-surface-raised"
        :class="penSettled ? PEN_STILL : ''"
        :data-quiz-report-row="row.questionId"
      >
        <p class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-text-muted">
          <span
            >분석 #<span class="font-num">{{ row.analysisId }}</span></span
          >
          <span
            >신고 <b class="font-num text-text">{{ row.reportCount }}</b></span
          >
          <span>{{ formatDateTime(row.lastReportedAt) }}</span>
          <BaseBadge v-for="[reason, count] in reasonsOf(row)" :key="reason" data-reason>
            {{ reasonLabel(reason) }} {{ count }}
          </BaseBadge>
        </p>
        <p class="m-0 flex flex-wrap items-baseline gap-2">
          <BaseBadge>{{ row.type }}</BaseBadge>
          <span class="min-w-0 text-lg font-bold break-words" data-part="question">{{
            row.question
          }}</span>
        </p>
        <CodeBlock v-if="row.code" :code="row.code" />
        <ol class="m-0 flex list-none flex-col items-start gap-1.5 p-0">
          <li
            v-for="(choice, index) in row.choices"
            :key="index"
            class="flex items-baseline gap-2.5 rounded-sm px-3 py-2 text-base break-words"
            :class="index === row.answerIndex ? 'font-bold' : ''"
            :data-answer="index === row.answerIndex ? '' : undefined"
          >
            <span class="font-num text-text-muted">{{ index + 1 }}</span>
            <span>{{ choice }}</span>
            <small
              v-if="index === row.answerIndex"
              class="text-xs font-bold whitespace-nowrap text-danger"
            >
              <RedPen variant="circle" :play="penPlay" data-role="answer-pen">· 표시된 정답</RedPen>
            </small>
          </li>
        </ol>
        <p v-if="row.explanation" class="m-0 text-base break-words">해설: {{ row.explanation }}</p>
        <div v-if="row.evidence" class="flex flex-col gap-2 text-sm" data-part="evidence">
          <p class="m-0 font-mono text-text-muted">근거: {{ row.evidence.path }}</p>
          <CodeBlock :code="row.evidence.quote" />
        </div>
        <ul v-if="row.comments.length" class="m-0 ps-5 text-sm" data-part="comments">
          <li v-for="(c, i) in row.comments" :key="i" class="break-words">{{ c }}</li>
        </ul>
        <div v-if="status === 'OPEN'" class="flex flex-wrap gap-3">
          <BaseButton
            variant="secondary"
            data-action="reject-quiz-report"
            @click="pending = { kind: 'reject', row }"
            >기각</BaseButton
          >
          <BaseButton
            variant="danger"
            data-action="accept-quiz-report"
            @click="pending = { kind: 'accept', row }"
            >인정(무효)</BaseButton
          >
        </div>
      </li>
    </RowList>

    <PageNav
      v-if="!loading && !loadError && items.length"
      :page="page"
      :size="QUIZ_REPORT_PAGE_SIZE"
      :total="total"
      @change="onPageChange"
    />

    <ConfirmDialog
      v-model:open="dialogOpen"
      :title="dialog.title"
      :message="dialog.message"
      :confirm-label="dialog.confirmLabel"
      :danger="dialog.danger"
      :loading="processing"
      @confirm="confirmAction"
    />
  </section>
</template>
