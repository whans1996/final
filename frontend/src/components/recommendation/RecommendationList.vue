<script setup>
// 맞춤 추천 목록 (F-16 AC8·AC10). 대시보드(SC-04)와 복습 계획 빈 상태(SC-11)가 함께 쓴다.
// 마운트할 때 한 번 부른다. hideOnEmptyOrError면 결과가 있을 때만 절 전체(제목 포함)를 보인다.
// 응답이 aiPending이면(서버가 마감까지 AI 이유를 못 만들어 규칙 이유를 먼저 줌) 20초 뒤 한 번만 조용히 다시 불러 이유를 바꾼다.
// 그래도 aiPending이거나 실패하면 더 부르지 않고 지금 목록을 둔다. 화면을 떠나면 예약을 취소한다 (WP-4 AC5).
import { computed, onBeforeUnmount, ref } from 'vue'
import { fetchRecommendations } from '@/api/recommendations'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import RecommendationCard from '@/components/recommendation/RecommendationCard.vue'

const props = defineProps({
  title: { type: String, required: true },
  size: { type: Number, default: 5 },
  hideOnEmptyOrError: { type: Boolean, default: false },
})

const items = ref([])
const loading = ref(true)
const loadError = ref('')
const aiPending = ref(false)

const REFRESH_DELAY_MS = 20_000
let refreshTimer = null
let refreshed = false
let disposed = false

const visible = computed(() => !props.hideOnEmptyOrError || items.value.length > 0)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await fetchRecommendations({ size: props.size })
    if (disposed) return
    items.value = data?.items ?? []
    aiPending.value = data?.aiPending === true
    scheduleRefresh()
  } catch (error) {
    items.value = []
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

function scheduleRefresh() {
  if (!aiPending.value || refreshed || disposed) return
  refreshed = true
  refreshTimer = setTimeout(refresh, REFRESH_DELAY_MS)
}

async function refresh() {
  refreshTimer = null
  try {
    const data = await fetchRecommendations({ size: props.size })
    if (disposed) return
    items.value = data?.items ?? items.value
    aiPending.value = data?.aiPending === true
  } catch {
    // 규칙 이유로 이미 보이고 있으니 그대로 둔다
  }
}

onBeforeUnmount(() => {
  disposed = true
  clearTimeout(refreshTimer)
})

load()
</script>

<template>
  <div v-if="visible" class="recommendations">
    <h2 class="mb-3 text-lg">{{ title }}</h2>
    <p v-if="loading" class="text-text-muted">추천을 만드는 중…</p>
    <div v-else-if="loadError">
      <p class="mb-2 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-recommendations" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="items.length === 0" class="text-text-muted">추천할 카드가 없습니다.</p>
    <template v-else>
      <p v-if="aiPending" class="mb-2 text-sm text-text-muted" data-message="ai-pending">
        AI 이유를 만드는 중이에요
      </p>
      <div class="grid grid-cols-[repeat(auto-fill,minmax(min(260px,100%),1fr))] gap-4">
        <RecommendationCard v-for="item in items" :key="item.concept.id" :item="item" />
      </div>
    </template>
  </div>
</template>
