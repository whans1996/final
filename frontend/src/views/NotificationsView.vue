<script setup>
// SC-37 알림 전체 목록 (WP-13b AC16). 종 드롭다운과 같은 알림 행(NotificationItem)을 20개씩 "더 보기"로 붙인다.
// 탭 "전체 / 안 읽음"은 쿼리 filter(unread)가 정본이다. 행을 누르면 읽음으로 바꾸고 링크로 간다. "모두 읽음"은 종 배지(store)도 0으로.
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import RowList from '@/components/common/RowList.vue'
import NotificationItem from '@/components/notification/NotificationItem.vue'
import { NOTIFICATION_PAGE_SIZE, fetchNotifications } from '@/api/notifications'
import { errorMessage } from '@/api/http'
import { useMoreList } from '@/composables/useMoreList'
import { useNotificationsStore } from '@/stores/notifications'

const route = useRoute()
const router = useRouter()
const store = useNotificationsStore()

const TABS = [
  { value: 'all', label: '전체' },
  { value: 'unread', label: '안 읽음' },
]
const EMPTY = { all: '아직 알림이 없어요', unread: '안 읽은 알림이 없어요' }

const filter = computed({
  get: () => (route.query.filter === 'unread' ? 'unread' : 'all'),
  set: (value) => {
    const query = { ...route.query }
    if (value === 'unread') query.filter = 'unread'
    else delete query.filter
    router.replace({ query })
  },
})

const list = useMoreList(
  (page) =>
    fetchNotifications({ page, size: NOTIFICATION_PAGE_SIZE, unread: filter.value === 'unread' }),
  NOTIFICATION_PAGE_SIZE,
)
const listError = computed(() => (list.error.value ? errorMessage(list.error.value) : ''))
const firstLoading = computed(() => list.loading.value && list.items.value.length === 0)

watch(filter, () => list.reset(), { immediate: true })

function select(notification) {
  if (!notification.read) {
    notification.read = true
    store.markRead(notification.id).catch(() => {})
  }
  router.push(notification.link)
}

const markingAll = ref(false)
const markAllError = ref('')
const hasUnread = computed(
  () => store.unreadCount > 0 || list.items.value.some((item) => !item.read),
)

async function markAll() {
  markingAll.value = true
  markAllError.value = ''
  try {
    await store.markAllRead()
    list.items.value.forEach((item) => {
      item.read = true
    })
    // 안 읽음 탭은 읽은 알림이 남지 않게 다시 받는다 (Codex 리뷰). 진행 중인 응답도 읽음 처리 전 상태라 버리고 다시 부른다
    if (filter.value === 'unread' || list.loading.value) list.reset()
  } catch (e) {
    markAllError.value = errorMessage(e)
  } finally {
    markingAll.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-[720px] py-8">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="m-0">알림</h1>
      <div class="flex items-center gap-2">
        <span v-if="markAllError" role="alert" class="text-sm text-danger">{{ markAllError }}</span>
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="mark-all-read"
          :disabled="!hasUnread"
          :loading="markingAll"
          @click="markAll"
        >
          모두 읽음
        </BaseButton>
      </div>
    </div>

    <BaseTabs v-model="filter" :items="TABS" label="알림 거르기" class="mt-4">
      <template v-for="tab in TABS" :key="tab.value" #[tab.value]>
        <RowList
          :loading="firstLoading"
          :error="list.items.value.length === 0 ? listError : ''"
          :empty="list.items.value.length === 0"
          :empty-message="EMPTY[tab.value]"
          @retry="list.reset()"
        >
          <li
            v-for="item in list.items.value"
            :key="item.id"
            class="border-b border-border py-0.5 last:border-b-0"
          >
            <NotificationItem :notification="item" @select="select" />
          </li>
        </RowList>
        <p v-if="listError && list.items.value.length > 0" role="alert" class="text-sm text-danger">
          {{ listError }}
        </p>
        <BaseButton
          v-if="list.hasMore.value"
          variant="secondary"
          class="mt-4 w-full"
          data-action="more-notifications"
          :loading="list.loading.value"
          loading-label="불러오는 중…"
          @click="list.more()"
        >
          더 보기
        </BaseButton>
      </template>
    </BaseTabs>
  </section>
</template>
