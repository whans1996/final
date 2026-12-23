<script setup>
// SC-18 프로필 "공개 분석" 절 (WP-13a U8 AC18). 누구나 본다. 최신 5개를 행으로 보이고, 더 있으면 쇼케이스로 "모두 보기".
// 조회가 실패해도 프로필은 그대로 두고 이 절에만 오류와 다시 시도를 보인다.
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchPublicAnalyses } from '@/api/showcase'
import { errorMessage } from '@/api/http'
import RowList from '@/components/common/RowList.vue'
import PublicAnalysisRow from '@/components/showcase/PublicAnalysisRow.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'

const LIMIT = 5

const props = defineProps({
  userId: { type: Number, required: true },
  isMe: { type: Boolean, default: false },
})

const items = ref([])
const total = ref(0)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchPublicAnalyses({ userId: props.userId, size: LIMIT })
    if (!request.isCurrent()) return
    items.value = result.items
    total.value = result.total
  } catch (e) {
    if (!request.isCurrent()) return
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(() => props.userId, load, { immediate: true })
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    data-section="public-analyses"
  >
    <h2 class="m-0 text-lg font-bold">공개 분석</h2>
    <RowList :loading="loading" :error="error" @retry="load">
      <PublicAnalysisRow
        v-for="item in items"
        :key="item.id"
        :item="item"
        :show-owner="false"
        copyable
      />
    </RowList>
    <div
      v-if="!loading && !error && items.length === 0"
      class="flex flex-col items-start gap-3"
      data-empty
    >
      <p class="m-0">공개한 분석이 없어요</p>
      <RouterLink
        v-if="isMe"
        to="/analyses"
        class="inline-flex min-h-11 items-center font-semibold"
        data-action="my-analyses"
      >
        내 분석에서 공개로 바꿀 수 있어요
      </RouterLink>
    </div>
    <RouterLink
      v-if="!loading && !error && total > LIMIT"
      :to="{ path: '/showcase', query: { userId: String(userId) } }"
      class="inline-flex min-h-11 items-center self-start font-semibold"
      data-action="see-all"
    >
      모두 보기 ({{ total }})
    </RouterLink>
  </section>
</template>
