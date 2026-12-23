<script setup>
// SC-47 개발 뉴스 (FR-1f AC76, `/news`). GET /api/news: 내 분석 개념과 겹치는 글이 위, 그 안에서는 최신순.
// 제목·출처·발췌만 보이고 누르면 원문이 새 창으로 열린다 (Hacker News·기업 기술블로그 RSS, 언론 기사 없음).
// 글마다 이어지는 개념 칩이 있고, 내 코드에 나온 개념은 그 분석 방의 서랍 카드로 열린다.
import { computed, onMounted, ref } from 'vue'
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

// UX-18 AC18 (시안 news): 내 분석 개념과 이어지는 글을 따로 묶는다. 한쪽만 있으면 제목 없이 하나로 보인다
const groups = computed(() => {
  const mine = items.value.filter((item) => item.related)
  const rest = items.value.filter((item) => !item.related)
  if (!mine.length || !rest.length) return [{ key: 'all', title: '', items: items.value }]
  return [
    { key: 'related', title: '내 프로젝트와 이어지는 글', items: mine },
    { key: 'rest', title: '그 밖의 소식', items: rest },
  ]
})

onMounted(load)
</script>

<template>
  <section
    class="mx-auto flex w-full max-w-[52rem] min-w-0 flex-col gap-4 pt-6 pb-8 sm:gap-5 sm:pt-7"
    data-view="news"
  >
    <header>
      <h1 class="m-0 text-xl font-extrabold sm:text-[2rem]">개발 뉴스</h1>
      <p class="m-0 mt-1 text-text-muted">
        Hacker News와 기업 기술블로그의 새 글이에요. 내 프로젝트에 나온 개념과 이어지는 글을 위에
        모았어요. 제목을 누르면 원문이 새 창으로 열려요.
      </p>
    </header>
    <RowList
      v-if="loading || loadError || items.length === 0"
      :loading="loading"
      :error="loadError"
      :empty="items.length === 0"
      empty-message="아직 모은 글이 없어요. 새 글은 3시간마다 들어와요."
      @retry="load"
    />
    <template v-else>
      <section v-for="group in groups" :key="group.key" class="mt-2" :data-news-group="group.key">
        <h2 v-if="group.title" class="m-0 mb-2 text-lg font-bold">{{ group.title }}</h2>
        <ul class="m-0 list-none p-0">
          <NewsRow v-for="item in group.items" :key="item.id" :item="item" />
        </ul>
      </section>
    </template>
  </section>
</template>
