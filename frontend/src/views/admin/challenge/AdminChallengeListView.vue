<script setup>
// SC-21 관리자 챌린지 목록 (F-24 AC11·AC12). 조건의 정본은 라우트 쿼리(?status=&page=)다. status가 없으면 전체 탭이다.
// 삭제는 브라우저 confirm 대신 화면 안 대화상자로 참여 기록이 함께 지워진다는 것을 알린다.
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { deleteAdminChallenge, fetchAdminChallenges } from '@/api/adminChallenges'
import { errorMessage } from '@/api/http'
import AdminChallengeStatusTabs from '@/components/challenge/admin/AdminChallengeStatusTabs.vue'
import AdminChallengeTable from '@/components/challenge/admin/AdminChallengeTable.vue'
import { CHALLENGE_STATUSES } from '@/components/challenge/labels'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import PageNav from '@/components/common/PageNav.vue'
import { overflowLastPage } from '@/utils/pagination'
import { useLatestRequest } from '@/composables/useLatestRequest'

const PAGE_SIZE = 20
const STATUSES = CHALLENGE_STATUSES.map((s) => s.value)

const EMPTY_MESSAGES = {
  ALL: '등록된 챌린지가 없습니다.',
  UPCOMING: '예정된 챌린지가 없습니다.',
  ONGOING: '진행 중인 챌린지가 없습니다.',
  ENDED: '종료된 챌린지가 없습니다.',
}

const route = useRoute()
const router = useRouter()

const items = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')
// 편집 화면이 저장 후 history state로 넘긴 안내, 삭제 성공 안내
const notice = ref('')
const actionError = ref('')
// 삭제 확인 대화상자에 띄운 챌린지
const pendingDelete = ref(null)
const deleting = ref(false)
// 대화상자가 열리면 되돌릴 수 없는 삭제 대신 취소에 포커스를 둔다
const cancelButton = ref(null)

const text = (value) => (typeof value === 'string' ? value : '')

/** 라우트 쿼리 → 조건. 모르는 값은 기본값으로 본다. */
const conditions = computed(() => {
  const status = text(route.query.status)
  const page = Number.parseInt(text(route.query.page), 10)
  return {
    tab: STATUSES.includes(status) ? status : 'ALL',
    page: page >= 1 ? page : 1,
  }
})

/** 조건 → 쿼리. 기본값(전체 탭, 1페이지)은 넣지 않는다. */
function toQuery({ tab, page }) {
  const query = {}
  if (tab !== 'ALL') query.status = tab
  if (page > 1) query.page = String(page)
  return query
}

// 화면이 사라지면 남은 요청을 무효로 한다. 늦은 응답이 범위 보정 replace로 다음 화면을 바꾸지 않게 (V-4).
// api가 A 영역이라 signal은 넘기지 않고 무시만 한다
const latest = useLatestRequest()

// 편집 화면이 history state로 넘긴 성공 안내를 꺼내고 그 항목에서 지운다 (새로고침 때 다시 뜨지 않게)
function takeNotice() {
  const history = router.options.history
  const message = history.state?.notice
  if (!message) return ''
  history.replace(history.location, { ...history.state, notice: null })
  return message
}

async function load({ keepNotice = false } = {}) {
  const request = latest.begin()
  const { tab, page } = conditions.value
  let redirecting = false
  loading.value = true
  loadError.value = ''
  if (!keepNotice) notice.value = takeNotice()
  try {
    const result = await fetchAdminChallenges({
      status: tab === 'ALL' ? '' : tab,
      page,
      size: PAGE_SIZE,
    })
    if (!request.isCurrent()) return
    // 마지막 페이지의 챌린지를 지우고 page가 범위를 넘으면 마지막 page로 주소를 바꾼다
    const lastPage = overflowLastPage({
      page,
      size: PAGE_SIZE,
      total: result.total,
      itemCount: result.items.length,
    })
    if (lastPage && route.name === 'admin-challenges') {
      redirecting = true
      router.replace({
        name: 'admin-challenges',
        query: toQuery({ ...conditions.value, page: lastPage }),
        state: notice.value ? { notice: notice.value } : undefined,
      })
      return
    }
    items.value = result.items
    total.value = result.total
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent() && !redirecting) loading.value = false
  }
}

// 편집 화면으로 떠나는 순간의 쿼리 변화로는 조회하지 않는다
watch(
  () => route.query,
  () => {
    if (route.name === 'admin-challenges') load()
  },
  { immediate: true },
)

function go(next) {
  router.push({ name: 'admin-challenges', query: toQuery({ ...conditions.value, ...next }) })
}

const selectTab = (tab) => go({ tab, page: 1 })
const changePage = (page) => go({ page })

async function askDelete(challenge) {
  actionError.value = ''
  pendingDelete.value = challenge
  await nextTick()
  cancelButton.value?.focus()
}

function cancelDelete() {
  if (!deleting.value) pendingDelete.value = null
}

async function confirmDelete() {
  if (deleting.value) return
  const target = pendingDelete.value
  deleting.value = true
  notice.value = ''
  try {
    await deleteAdminChallenge(target.id)
    notice.value = `"${target.title}" 챌린지를 삭제했습니다.`
    pendingDelete.value = null
    await load({ keepNotice: true })
  } catch (error) {
    pendingDelete.value = null
    actionError.value = errorMessage(error)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <section>
    <div class="flex items-center justify-between gap-4">
      <h1 class="m-0">챌린지</h1>
      <BaseButton :to="{ name: 'admin-challenge-new' }" data-action="new">새 챌린지</BaseButton>
    </div>

    <p
      v-if="notice"
      class="mt-4 mb-0 rounded-sm bg-success-soft px-4 py-3 text-success"
      role="status"
    >
      {{ notice }}
    </p>
    <p
      v-if="actionError"
      class="mt-4 mb-0 rounded-sm bg-danger-soft px-4 py-3 text-danger"
      role="alert"
      data-testid="action-error"
    >
      {{ actionError }}
    </p>

    <AdminChallengeStatusTabs :model-value="conditions.tab" @update:model-value="selectTab" />

    <p v-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="mt-6 flex items-center gap-3 text-danger" role="alert">
      <p class="m-0">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry" @click="load()"
        >다시 시도</BaseButton
      >
    </div>
    <EmptyState v-else-if="items.length === 0" :message="EMPTY_MESSAGES[conditions.tab]">
      <template #action>
        <BaseButton :to="{ name: 'admin-challenge-new' }" data-action="new">챌린지 등록</BaseButton>
      </template>
    </EmptyState>
    <template v-else>
      <AdminChallengeTable :items="items" @delete="askDelete" />
      <PageNav :page="conditions.page" :size="PAGE_SIZE" :total="total" @change="changePage" />
    </template>

    <!-- 취소에 포커스를 두려고 ConfirmDialog(Reka, 포털) 대신 화면 안 대화상자를 토큰 클래스로 그린다 -->
    <div
      v-if="pendingDelete"
      class="fixed inset-0 z-40 flex items-center justify-center bg-black/40 p-4"
      @click.self="cancelDelete"
    >
      <div
        class="flex w-full max-w-md flex-col gap-3 rounded-md border border-border bg-surface p-6 text-text shadow-2 dark:bg-surface-raised"
        role="dialog"
        aria-modal="true"
        aria-labelledby="delete-dialog-title"
        aria-describedby="delete-dialog-desc"
        @keydown.esc="cancelDelete"
      >
        <h2 id="delete-dialog-title" class="m-0 text-lg font-bold">챌린지를 삭제할까요?</h2>
        <p class="m-0 font-bold">{{ pendingDelete.title }}</p>
        <p
          v-if="pendingDelete.participantCount > 0"
          id="delete-dialog-desc"
          class="m-0 text-text-muted"
        >
          참여자 {{ pendingDelete.participantCount }}명의 참여 기록도 함께 지워집니다. 되돌릴 수
          없습니다.
        </p>
        <p v-else id="delete-dialog-desc" class="m-0 text-text-muted">
          참여자가 없어 이 챌린지만 지워집니다. 되돌릴 수 없습니다.
        </p>
        <div class="mt-1 flex justify-end gap-2">
          <button
            ref="cancelButton"
            type="button"
            class="inline-flex h-10 cursor-pointer items-center justify-center rounded-sm border border-border bg-surface px-4 font-semibold text-text hover:bg-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-not-allowed disabled:opacity-50"
            data-action="cancel-delete"
            :disabled="deleting"
            @click="cancelDelete"
          >
            취소
          </button>
          <BaseButton
            variant="danger"
            data-action="confirm-delete"
            :disabled="deleting"
            @click="confirmDelete"
          >
            삭제
          </BaseButton>
        </div>
      </div>
    </div>
  </section>
</template>
