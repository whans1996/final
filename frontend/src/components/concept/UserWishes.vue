<script setup>
// SC-18 프로필의 "찜한 카드 N" 절 (F-12 AC15). 누구나 볼 수 있다. 12개씩 불러와 "더 보기"로 아래에 붙인다.
// 조회가 실패해도 프로필은 그대로 두고 이 절에만 서버 message를 보여 준다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import { fetchUserWishes } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import { categoryLabel } from '@/utils/conceptCategories'
import { LEVELS } from '@/utils/authValidation'
import { useLatestRequest } from '@/composables/useLatestRequest'

const PAGE_SIZE = 12
const difficultyLabel = (value) => LEVELS.find((l) => l.value === value)?.label ?? value

const props = defineProps({
  userId: { type: Number, required: true },
  isMe: { type: Boolean, default: false },
})

const items = ref([])
const total = ref(null)
const page = ref(0)
const loading = ref(false)
const error = ref('')
// 서버가 한 쪽보다 적게 주면 끝이다. 그사이 찜이 바뀌어 화면 개수가 total에 못 미쳐도 버튼이 남지 않게 한다
const ended = ref(false)

const hasMore = computed(
  () => !ended.value && total.value !== null && items.value.length < total.value,
)

// userId를 빠르게 바꾸거나 컴포넌트가 사라지면 늦게 도착한 이전 요청의 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(nextPage) {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchUserWishes(props.userId, { page: nextPage, size: PAGE_SIZE })
    if (!request.isCurrent()) return
    if (nextPage === 1) {
      items.value = result.items
    } else {
      // offset 페이지라 그사이 새 찜이 생기면 다음 쪽이 앞 쪽과 겹친다. 이미 보인 카드는 거른다
      const seen = new Set(items.value.map((card) => card.id))
      items.value = [...items.value, ...result.items.filter((card) => !seen.has(card.id))]
    }
    ended.value = result.items.length < PAGE_SIZE
    total.value = result.total
    page.value = nextPage
  } catch (e) {
    if (!request.isCurrent()) return
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  () => props.userId,
  () => {
    items.value = []
    total.value = null
    page.value = 0
    ended.value = false
    load(1)
  },
  { immediate: true },
)
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    data-section="wishes"
  >
    <h2 class="m-0 text-lg font-bold">찜한 카드 {{ total ?? '' }}</h2>

    <ul v-if="items.length" class="m-0 list-none p-0">
      <li v-for="card in items" :key="card.id" class="border-b-2 border-border last:border-b-0">
        <RouterLink
          :to="`/concepts/${card.id}`"
          class="flex min-h-15 items-center gap-3 rounded-[18px] px-2 py-2 text-text no-underline transition-colors hover:bg-field"
          :data-concept-id="card.id"
        >
          <span class="min-w-0 flex-1">
            <b class="block wrap-anywhere">{{ card.name }}</b>
            <span class="text-sm text-text-muted"
              >{{ categoryLabel(card.category) }} · {{ difficultyLabel(card.difficulty) }}</span
            >
          </span>
          <ArrowRight class="size-5 flex-none" stroke-width="3" aria-hidden="true" />
        </RouterLink>
      </li>
    </ul>

    <p v-if="loading" class="m-0 text-text-muted">찜한 카드를 불러오는 중…</p>
    <p v-else-if="error" class="m-0 text-danger" role="alert">{{ error }}</p>
    <div v-else-if="total === 0" class="flex flex-col items-start gap-3" data-empty>
      <p class="m-0">아직 찜한 카드가 없어요.</p>
      <BaseButton v-if="isMe" variant="secondary" to="/concepts" data-action="browse-concepts"
        >개념 카드 둘러보기</BaseButton
      >
    </div>

    <button
      v-if="hasMore && !loading"
      type="button"
      class="min-h-11 cursor-pointer self-start rounded-full border-0 bg-field px-5 py-2 font-semibold text-text hover:bg-primary-soft"
      data-action="more-wishes"
      @click="load(page + 1)"
    >
      더 보기
    </button>
  </section>
</template>
