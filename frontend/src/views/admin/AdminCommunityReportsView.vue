<script setup>
// SC-39 관리자 커뮤니티 신고 대기열 (WP-13b A2 AC26). 대상(글·댓글)마다 한 행: 종류·발췌·작성자·신고 수·사유 칩·최근 시각.
// 행의 발췌를 누르면 그 글(댓글이면 #comment-{id})을 새 탭으로 연다. "삭제"는 대상 삭제 API, "무시"는 신고만 지운다. 처리하면 지금 쪽을 다시 받는다 (#408).
import { computed, onMounted, ref } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import PageNav from '@/components/common/PageNav.vue'
import RowList from '@/components/common/RowList.vue'
import ReportTabs from '@/components/admin/ReportTabs.vue'
import { formatDateTime } from '@/components/community/boardTypes'
import { reportReasonLabel } from '@/components/community/reportReasons'
import {
  COMMUNITY_REPORT_PAGE_SIZE,
  dismissCommunityReport,
  fetchCommunityReports,
} from '@/api/adminCommunityReports'
import { deleteComment, deletePost } from '@/api/posts'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'

const items = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const loadError = ref('')
const actionError = ref('')
const latest = useLatestRequest()

// quiet: 처리 뒤 다시 받기는 목록을 "불러오는 중"으로 바꾸지 않는다 (#408)
async function load({ quiet = false } = {}) {
  const req = latest.begin()
  if (!quiet) loading.value = true
  loadError.value = ''
  try {
    const result = await fetchCommunityReports({
      page: page.value,
      size: COMMUNITY_REPORT_PAGE_SIZE,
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

function onPageChange(next) {
  page.value = next
  load()
}

const keyOf = (row) => `${row.targetType}-${row.targetId}`
const linkOf = (row) =>
  row.targetType === 'COMMENT'
    ? `/community/${row.postId}#comment-${row.targetId}`
    : `/community/${row.postId}`
const reasonsOf = (row) => Object.entries(row.reasons ?? {})

// 처리 확인창: { kind: 'delete' | 'dismiss', row }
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
  const what = pending.value.row.targetType === 'POST' ? '글' : '댓글'
  return pending.value.kind === 'delete'
    ? {
        title: `이 ${what}을 삭제할까요?`,
        message: `관리자 권한으로 지우고 신고도 함께 정리해요. 되돌릴 수 없어요.`,
        confirmLabel: '삭제',
        danger: true,
      }
    : {
        title: '이 신고를 무시할까요?',
        message: `${what}은 그대로 두고 신고만 대기열에서 빼요.`,
        confirmLabel: '무시',
        danger: false,
      }
})

async function confirmAction() {
  const { kind, row } = pending.value
  processing.value = true
  actionError.value = ''
  try {
    if (kind === 'dismiss') await dismissCommunityReport(row.targetType, row.targetId)
    else if (row.targetType === 'POST') await deletePost(row.postId)
    else await deleteComment(row.postId, row.targetId)
    // 행만 빼면 다음 쪽 행이 당겨 오지 않으니 지금 쪽을 서버에서 다시 받는다 (#408)
    await load({ quiet: true })
    // 이 쪽이 비었는데 다른 쪽이 남았으면 남은 마지막 쪽으로 옮겨 다시 부른다 (PR 리뷰, 쇼케이스 AC21과 같은 처리)
    if (items.value.length === 0 && total.value > 0 && page.value > 1) {
      page.value = Math.max(1, Math.ceil(total.value / COMMUNITY_REPORT_PAGE_SIZE))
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
    <!-- NU-1h AC-H3: 신고 3종이 같은 탭 머리를 쓴다 (탭 = RouterLink, 라우트 그대로). 이 탭은 연출 없이 조용하다 -->
    <ReportTabs />
    <div class="flex flex-col gap-2">
      <h2 class="m-0 text-xl">글 신고</h2>
      <p class="m-0 max-w-[44em] text-base text-text-muted">
        신고된 글·댓글이에요. 지우거나 무시하면 목록에서 빠져요.
      </p>
    </div>
    <p v-if="actionError" class="m-0 text-danger" role="alert">{{ actionError }}</p>

    <RowList
      framed
      :loading="loading"
      :error="loadError"
      :empty="items.length === 0"
      empty-message="처리할 신고가 없어요"
      @retry="load"
    >
      <li
        v-for="row in items"
        :key="keyOf(row)"
        class="mb-3 flex flex-col gap-2 rounded-md border border-border bg-surface px-5 py-4 shadow-1 sm:flex-row sm:items-center sm:gap-5 dark:bg-surface-raised"
        :data-report-target="keyOf(row)"
      >
        <div class="min-w-0 flex-1">
          <p class="m-0 flex flex-wrap items-baseline gap-2">
            <BaseBadge>{{ row.targetType === 'POST' ? '글' : '댓글' }}</BaseBadge>
            <a
              :href="linkOf(row)"
              target="_blank"
              rel="noopener"
              class="min-w-0 truncate text-base font-semibold text-text"
              data-role="report-target-link"
              >{{ row.excerpt || '(내용 없음)' }}</a
            >
          </p>
          <p class="m-0 flex flex-wrap gap-x-3 gap-y-1 text-sm text-text-muted">
            <span>{{ row.authorNickname ?? '알 수 없음' }}</span>
            <span
              >신고 <b class="font-num text-text">{{ row.reportCount }}</b></span
            >
            <span>{{ formatDateTime(row.lastReportedAt) }}</span>
          </p>
          <p class="m-0 mt-1 flex flex-wrap gap-1">
            <BaseBadge v-for="[reason, count] in reasonsOf(row)" :key="reason" data-reason>
              {{ reportReasonLabel(reason) }} {{ count }}
            </BaseBadge>
          </p>
        </div>
        <div class="flex shrink-0 gap-2">
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="dismiss-report"
            @click="pending = { kind: 'dismiss', row }"
          >
            무시
          </BaseButton>
          <BaseButton
            variant="danger"
            size="sm"
            data-action="delete-report-target"
            @click="pending = { kind: 'delete', row }"
          >
            삭제
          </BaseButton>
        </div>
      </li>
    </RowList>

    <PageNav
      v-if="!loading && !loadError && items.length"
      :page="page"
      :size="COMMUNITY_REPORT_PAGE_SIZE"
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
