<script setup>
// 시안(12-23) Alerts: 알림 전체
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchNotifications } from '@/api/notifications'
import { errorMessage } from '@/api/http'
import { useNotificationsStore } from '@/stores/notifications'
import { formatRelativeTime } from '@/utils/relativeTime'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'

const route = useRoute()
const router = useRouter()
const store = useNotificationsStore()
const unread = computed(() => route.query.filter === 'unread')

const items = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(true)
const failed = ref('')

async function load(next = 1) {
  failed.value = ''
  try {
    const result = await fetchNotifications({ page: next, unread: unread.value })
    items.value = next === 1 ? result.items : [...items.value, ...result.items]
    total.value = result.total
    page.value = next
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
watch(
  unread,
  () => {
    loading.value = true
    load()
  },
  { immediate: true },
)

function open(n) {
  if (!n.read) store.markRead(n.id).catch(() => {})
  router.push(n.link)
}
async function readAll() {
  try {
    await store.markAllRead()
    await load()
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <div class="r">
        <h1 class="g">알림</h1>
        <DcSeg
          label="보기 바꾸기"
          :options="[
            ['', '전체'],
            ['unread', '안 읽음'],
          ]"
          :model-value="unread ? 'unread' : ''"
          @update:model-value="(v) => router.replace({ query: v ? { filter: v } : {} })"
        />
        <button type="button" class="b wt" @click="readAll">모두 읽음</button>
        <RouterLink class="b wt" to="/me/settings">알림 설정</RouterLink>
      </div>
      <section class="w g">
        <p v-if="loading" role="status">불러오는 중</p>
        <p v-else-if="failed" class="er" role="alert">
          {{ failed }} <button type="button" class="lk" @click="load()">다시 시도</button>
        </p>
        <template v-else>
          <ul>
            <li v-for="n in items" :key="n.id">
              <button
                type="button"
                class="li"
                style="
                  border-left: 0;
                  border-right: 0;
                  border-bottom: 0;
                  background: none;
                  width: 100%;
                  text-align: left;
                  min-height: 84px;
                "
                @click="open(n)"
              >
                <span
                  aria-hidden="true"
                  :style="`flex:none;width:16px;height:16px;border-radius:8px;background:${n.read ? '#C0CDCF' : '#FF5C1A'}`"
                ></span>
                <span class="g" :style="`font-size:20px;font-weight:${n.read ? 500 : 800}`"
                  >{{ n.message }}<span class="sr">{{ n.read ? '' : ' 안 읽음' }}</span></span
                >
                <span class="s mu">{{ formatRelativeTime(n.createdAt) }}</span>
              </button>
            </li>
          </ul>
          <p v-if="!items.length" style="padding: 24px 0">
            {{ unread ? '안 읽은 알림이 없어요.' : '알림이 없어요.' }}
          </p>
          <button v-if="items.length < total" type="button" class="b" @click="load(page + 1)">
            더 보기
          </button>
        </template>
      </section>
    </div>
  </DcShell>
</template>
