<script setup>
// 관리자 퀴즈 문항 신고 (UC-2 R1 AC15). 상태 탭(처리 전·인정·기각)마다 신고된 문항을 한 행으로 보인다:
// 질문·코드·보기(정답 표시)·해설·생성 때 확인한 근거 인용·신고 수·사유 칩·최근 설명. 처리 전 행에는 "인정(무효)"·"기각" 버튼이 있고,
// 처리하면 지금 쪽을 다시 받는다 (AdminCommunityReportsView와 같은 처리).
import { computed, onMounted, ref } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import PageNav from '@/components/common/PageNav.vue'
import RowList from '@/components/common/RowList.vue'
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

async function load({ quiet = false } = {}) {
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
  <section>
    <h1 class="mt-0">퀴즈 신고</h1>
    <p class="text-text-muted">
      학습자가 "문항이 틀렸어요"라고 신고한 퀴즈 문항이에요. 인정하면 문항이 무효가 되어 퀴즈·오답
      노트·정답률에서 빠져요.
    </p>
    <FilterTabs
      :model-value="status"
      :items="STATUSES"
      label="신고 상태"
      @update:model-value="onStatusChange"
    />
    <p v-if="actionError" class="text-danger" role="alert">{{ actionError }}</p>

    <RowList
      :loading="loading"
      :error="loadError"
      :empty="items.length === 0"
      empty-message="신고된 문항이 없어요"
      @retry="load"
    >
      <li
        v-for="row in items"
        :key="row.questionId"
        class="flex flex-col gap-2 border-b border-border py-3"
        :data-quiz-report-row="row.questionId"
      >
        <p class="m-0 flex flex-wrap items-baseline gap-2">
          <BaseBadge>{{ row.type }}</BaseBadge>
          <span class="min-w-0 font-semibold break-words" data-part="question">{{
            row.question
          }}</span>
        </p>
        <CodeBlock v-if="row.code" :code="row.code" />
        <ol class="m-0 flex list-none flex-col gap-1 p-0 text-sm">
          <li
            v-for="(choice, index) in row.choices"
            :key="index"
            class="rounded-sm border px-2 py-1 break-words"
            :class="index === row.answerIndex ? 'border-success bg-success-soft' : 'border-border'"
            :data-answer="index === row.answerIndex ? '' : undefined"
          >
            {{ choice }}
            <span v-if="index === row.answerIndex" class="text-success">· 표시된 정답</span>
          </li>
        </ol>
        <p v-if="row.explanation" class="m-0 text-sm break-words">해설: {{ row.explanation }}</p>
        <div v-if="row.evidence" class="text-sm" data-part="evidence">
          <p class="m-0 text-text-muted">근거: {{ row.evidence.path }}</p>
          <CodeBlock :code="row.evidence.quote" />
        </div>
        <p class="m-0 flex flex-wrap gap-x-3 gap-y-1 text-sm text-text-muted">
          <span>분석 #{{ row.analysisId }}</span>
          <span>신고 {{ row.reportCount }}</span>
          <span>{{ formatDateTime(row.lastReportedAt) }}</span>
        </p>
        <p class="m-0 flex flex-wrap gap-1">
          <BaseBadge v-for="[reason, count] in reasonsOf(row)" :key="reason" data-reason>
            {{ reasonLabel(reason) }} {{ count }}
          </BaseBadge>
        </p>
        <ul v-if="row.comments.length" class="m-0 ps-5 text-sm" data-part="comments">
          <li v-for="(c, i) in row.comments" :key="i" class="break-words">{{ c }}</li>
        </ul>
        <div v-if="status === 'OPEN'" class="flex gap-2">
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="reject-quiz-report"
            @click="pending = { kind: 'reject', row }"
            >기각</BaseButton
          >
          <BaseButton
            variant="danger"
            size="sm"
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
