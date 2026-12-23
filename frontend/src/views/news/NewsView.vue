<script setup>
// SC-47 개발 뉴스 (FR-1f AC76, `/news`). GET /api/news: 내 분석 개념과 겹치는 글이 위, 그 안에서는 최신순.
// 제목·출처·발췌만 보이고 누르면 원문이 새 창으로 열린다 (Hacker News·기업 기술블로그 RSS, 언론 기사 없음).
// 글마다 이어지는 개념 칩이 있고, 내 코드에 나온 개념은 그 분석 방의 서랍 카드로 열린다.
import { onMounted, ref } from 'vue'
import { errorMessage } from '@/api/http'
import { fetchNews } from '@/api/news'
import RowList from '@/components/common/RowList.vue'
import NewsRow from '@/components/news/NewsRow.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'

const LIMIT = 30

const items = ref([])
const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchNews({ limit: LIMIT, signal: request.signal })
    if (!request.isCurrent()) return
    items.value = result ?? []
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4 pt-6 pb-8 sm:gap-5 sm:pt-7" data-view="news">
    <header>
      <h1 class="m-0 text-xl font-black sm:text-2xl">개발 뉴스</h1>
      <p class="m-0 mt-1 max-w-[52em]">
        Hacker News와 기업 기술블로그의 새 글이에요. 내 프로젝트에 나온 개념과 이어지는 글을 위에
        모았어요. 제목을 누르면 원문이 새 창으로 열려요.
      </p>
    </header>
    <div class="rounded-md bg-surface px-5 py-2 sm:px-7">
      <RowList
        :loading="loading"
        :error="loadError"
        :empty="items.length === 0"
        empty-message="아직 모은 글이 없어요. 새 글은 3시간마다 들어와요."
        class="[&>li:first-child]:border-t-0"
        @retry="load"
      >
        <NewsRow v-for="item in items" :key="item.id" :item="item" />
      </RowList>
    </div>
  </section>
</template>
