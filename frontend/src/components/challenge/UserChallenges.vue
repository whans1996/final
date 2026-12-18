<script setup>
// SC-18 프로필의 "참여 챌린지 N" 절 (F-25 AC15). 누구나 볼 수 있다. 참여 시각 최신순 6개씩 불러와 "더 보기"로 아래에 붙인다.
// 조회가 실패해도 프로필은 그대로 두고 이 절에만 서버 message를 보여 준다 (UserWishes와 같은 방식).
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchUserChallenges } from '@/api/challenges'
import { errorMessage } from '@/api/http'
import MyChallengeList from '@/components/challenge/MyChallengeList.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { todayInSeoul } from '@/utils/seoulDate'

const PAGE_SIZE = 6

const props = defineProps({
  userId: { type: Number, required: true },
  isMe: { type: Boolean, default: false },
})

const items = ref([])
const total = ref(null)
const page = ref(0)
const loading = ref(false)
const error = ref('')
// 서버가 한 쪽보다 적게 주면 끝이다
const ended = ref(false)

// UX-1 (AU-1 AC55): 끝난 챌린지는 "지난 챌린지" 묶음으로 아래에 따로 둔다 (진행 중인 것과 섞이지 않게)
const today = todayInSeoul()
const current = computed(() => items.value.filter((c) => !(c.endDate && c.endDate < today)))
const past = computed(() => items.value.filter((c) => c.endDate && c.endDate < today))

const hasMore = computed(
  () => !ended.value && total.value !== null && items.value.length < total.value,
)

// userId를 빠르게 바꿀 때 늦게 도착한 이전 요청의 응답은 버린다
const latest = useLatestRequest()

async function load(nextPage) {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchUserChallenges(props.userId, { page: nextPage, size: PAGE_SIZE })
    if (!request.isCurrent()) return
    if (nextPage === 1) {
      items.value = result.items
    } else {
      // offset 페이지라 그사이 새로 참여하면 다음 쪽이 앞 쪽과 겹친다. 이미 보인 챌린지는 거른다
      const seen = new Set(items.value.map((c) => c.id))
      items.value = [...items.value, ...result.items.filter((c) => !seen.has(c.id))]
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
  <section class="min-w-0" data-section="challenges">
    <h2 class="mt-6 text-lg">참여 챌린지 {{ total ?? '' }}</h2>

    <MyChallengeList v-if="current.length" :items="current" class="mt-3" />
    <template v-if="past.length">
      <h3 class="mt-5 mb-0 text-base text-text-muted" data-role="past-challenges">
        지난 챌린지 {{ past.length }}
      </h3>
      <MyChallengeList :items="past" class="mt-2" data-list="past" />
    </template>

    <p v-if="loading" class="text-text-muted">참여 챌린지를 불러오는 중…</p>
    <p v-else-if="error" class="text-danger" role="alert">{{ error }}</p>
    <EmptyState v-else-if="total === 0" message="아직 참여한 챌린지가 없어요.">
      <template v-if="isMe" #action>
        <RouterLink to="/challenges" data-action="browse-challenges">챌린지 둘러보기</RouterLink>
      </template>
    </EmptyState>

    <!-- 가운데 블록 버튼이라 inline-flex인 BaseButton 대신 같은 프로필의 UserWishes "더 보기"와 같은 토큰 클래스로 둔다 -->
    <button
      v-if="hasMore && !loading"
      type="button"
      class="mx-auto mt-4 block h-10 cursor-pointer rounded-sm border border-border bg-surface px-6 text-text hover:bg-bg"
      data-action="more-challenges"
      @click="load(page + 1)"
    >
      더 보기
    </button>
  </section>
</template>
