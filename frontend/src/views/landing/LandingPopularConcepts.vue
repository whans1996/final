<script setup>
// 랜딩 공개 카드 절 (LP-1 AC13). 랜딩에서 서버를 부르는 유일한 곳이다: 인기순 4장(F-09 GET /api/concepts).
// 로딩·실패는 이 절 안에서만 보이고(다시 시도), 0장이면 절 전체를 숨긴다. 다른 절에는 영향이 없다.
// 조회가 끝나 DOM이 갱신되면(성공·실패·0장) settled를 낸다: 절 높이가 바뀌어 랜딩 연출 위치를 다시 잰다 (U-1d AC6).
import { nextTick, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import { fetchConcepts } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import AsyncState from '@/components/common/AsyncState.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'

const emit = defineEmits(['settled'])
const latest = useLatestRequest()
const items = ref([])
const loading = ref(true)
const error = ref('')

async function load() {
  const req = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchConcepts({ sort: 'POPULAR', size: 4 }, { signal: req.signal })
    if (!req.isCurrent()) return
    items.value = result.items
  } catch (e) {
    if (!req.isCurrent()) return
    error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) {
      loading.value = false
      // 결과가 DOM에 그려진 뒤에 알려야 받는 쪽이 바뀐 절 높이를 잴 수 있다
      await nextTick()
      if (req.isCurrent()) emit('settled')
    }
  }
}

onMounted(load)
</script>

<template>
  <section
    v-if="loading || error || items.length"
    class="flex flex-col gap-4"
    aria-labelledby="landing-popular-title"
    data-role="popular-concepts"
  >
    <div class="flex flex-wrap items-end justify-between gap-2">
      <div class="flex flex-col gap-1">
        <h2 id="landing-popular-title" class="m-0">많이 찾는 개념 카드</h2>
        <p class="m-0 text-text-muted">다른 사람들이 프로젝트에서 자주 만난 개념이에요.</p>
      </div>
      <RouterLink
        to="/concepts"
        class="inline-flex items-center gap-1 text-sm font-semibold"
        data-action="all-concepts"
      >
        전체 보기
        <ArrowRight class="size-4" aria-hidden="true" />
      </RouterLink>
    </div>
    <AsyncState :loading="loading" :error="error" @retry="load">
      <ul class="m-0 grid list-none gap-3 p-0 sm:grid-cols-2 lg:grid-cols-4">
        <li v-for="concept in items" :key="concept.id">
          <ConceptCard :concept="concept" />
        </li>
      </ul>
    </AsyncState>
  </section>
</template>
