<script setup>
// SC-10 "리뷰" 절 (F-11 AC13~AC18). 내 리뷰 상자/작성 폼/로그인 버튼 + 최신순 목록 + "더 보기".
// 평점·리뷰 수가 바뀌면 rating-change({ avgRating?, reviewCount })로 올린다. 목록을 처음 받을 때는 reviewCount만 담는다.
import { formatDate } from '@/utils/dateFormat'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import {
  createReview,
  deleteReview,
  fetchMyReview,
  fetchReviews,
  updateReview,
} from '@/api/concepts'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import ReviewForm from '@/components/concept/ReviewForm.vue'
import StarRating from '@/components/concept/StarRating.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { useAuthStore } from '@/stores/auth'
import { askConfirm } from '@/composables/useConfirmDialog'

const PAGE_SIZE = 10

const props = defineProps({
  conceptId: { type: Number, required: true },
})
const emit = defineEmits(['rating-change'])

const auth = useAuthStore()
const router = useRouter()

const items = ref([])
const total = ref(0)
// 서버가 한 쪽보다 적게 돌려주면 끝까지 받은 것이다. 그사이 맨 위에 새 리뷰가 생겨 total이 커져도 버튼을 숨긴다
const reachedEnd = ref(false)
const loadingList = ref(true)
// 처음 /me 조회 중. 목록·내 리뷰를 다 받기 전에는 쓰기를 막아, 늦게 온 쓰기 전 응답이 저장 결과를 덮지 않게 한다
const loadingMine = ref(false)
const loadingMore = ref(false)
const listError = ref('')
const moreError = ref('')

const myReview = ref(null)
const editing = ref(false)
const submitting = ref(false)
const formErrors = ref({})
const formError = ref('')
const boxError = ref('')
// 삭제 후 빈 폼을 새로 그리기 위한 키
const formKey = ref(0)

// 목록 읽기(처음·더 보기)와 쓰기를 한 번에 하나씩만 한다. 겹치면 늦게 온 읽기 응답이 쓰기 결과를 덮는다
const busy = computed(
  () => submitting.value || loadingList.value || loadingMine.value || loadingMore.value,
)
const hasMore = computed(() => !reachedEnd.value && items.value.length < total.value)

// :id가 빠르게 바뀔 때 늦게 도착한 이전 카드의 응답은 버린다
let generation = 0
// 서버 최신순 목록에서 받은 위치 수. 화면 항목 수와 따로 센다: 내가 쓰면 맨 위에 하나 붙어 +1, 불러온 내 리뷰를 지우면 -1.
// 다른 회원이 그사이 쓰면 같은 항목이 다시 오는데 id로 거른다
let offset = 0

function resetForm() {
  formErrors.value = {}
  formError.value = ''
  boxError.value = ''
}

async function load(conceptId) {
  const current = ++generation
  items.value = []
  total.value = 0
  reachedEnd.value = false
  offset = 0
  listError.value = ''
  moreError.value = ''
  myReview.value = null
  editing.value = false
  submitting.value = false
  resetForm()
  loadingMine.value = auth.isLoggedIn

  const list = loadList(conceptId, current)

  const mine = auth.isLoggedIn
    ? loadMine(conceptId, current).finally(() => {
        if (current === generation) loadingMine.value = false
      })
    : Promise.resolve()
  await Promise.all([list, mine])
}

// 첫 쪽. 실패하면 "다시 시도"가 목록만 다시 받는다 (쓰던 리뷰는 그대로)
function loadList(conceptId, current = generation) {
  loadingList.value = true
  listError.value = ''
  return fetchReviews(conceptId, { page: 1, size: PAGE_SIZE })
    .then((result) => {
      if (current !== generation) return
      items.value = result.items
      total.value = result.total
      reachedEnd.value = result.items.length < PAGE_SIZE
      offset = result.items.length
      emit('rating-change', { reviewCount: result.total })
    })
    .catch((error) => {
      if (current === generation) listError.value = errorMessage(error)
    })
    .finally(() => {
      if (current === generation) loadingList.value = false
    })
}

async function loadMine(conceptId, current = generation) {
  try {
    const result = await fetchMyReview(conceptId)
    if (current === generation) myReview.value = result
  } catch {
    // 내 리뷰를 못 불러와도 목록은 보인다. 작성하면 409로 다시 불러온다
  }
}

// 받은 위치(offset)가 든 쪽부터 받는다. 불러온 내 리뷰를 지워 offset이 쪽 경계에서 어긋나면 그 쪽에서 빈자리만 채워지므로,
// 한 쪽 분량이 안 되면 한 번 더 받는다.
async function loadMore() {
  if (busy.value) return
  const current = generation
  loadingMore.value = true
  moreError.value = ''
  try {
    let added = 0
    for (let request = 0; request < 2 && added < PAGE_SIZE && hasMore.value; request += 1) {
      const nextPage = Math.floor(offset / PAGE_SIZE) + 1
      const result = await fetchReviews(props.conceptId, { page: nextPage, size: PAGE_SIZE })
      if (current !== generation) return
      offset = (nextPage - 1) * PAGE_SIZE + result.items.length
      const seen = new Set(items.value.map((r) => r.id))
      const fresh = result.items.filter((r) => !seen.has(r.id))
      items.value = [...items.value, ...fresh]
      total.value = result.total
      reachedEnd.value = result.items.length < PAGE_SIZE
      added += fresh.length
    }
    // 그사이 다른 회원이 쓰거나 지웠으면 헤더의 "리뷰 N"도 맞춘다
    emit('rating-change', { reviewCount: total.value })
  } catch (error) {
    if (current === generation) moreError.value = errorMessage(error)
  } finally {
    if (current === generation) loadingMore.value = false
  }
}

function applySaved(saved) {
  myReview.value = saved.review
  total.value = saved.reviewCount
  emit('rating-change', { avgRating: saved.avgRating, reviewCount: saved.reviewCount })
}

async function onCreate(body) {
  const current = generation
  submitting.value = true
  resetForm()
  try {
    const saved = await createReview(props.conceptId, body)
    if (current !== generation) return
    items.value = [saved.review, ...items.value.filter((r) => r.id !== saved.review.id)]
    offset += 1
    applySaved(saved)
  } catch (error) {
    if (current !== generation) return
    const code = errorCode(error)
    if (code === 'COMMON_400') formErrors.value = errorDetails(error)
    else formError.value = errorMessage(error)
    if (code === 'CONCEPT_409') {
      // 다른 탭에서 이미 썼다: 내 리뷰 상자로 바뀌므로 메시지는 상자에도 남긴다
      boxError.value = formError.value
      await loadMine(props.conceptId, current)
    }
  } finally {
    if (current === generation) submitting.value = false
  }
}

async function onUpdate(body) {
  const current = generation
  submitting.value = true
  resetForm()
  try {
    const saved = await updateReview(props.conceptId, body)
    if (current !== generation) return
    items.value = items.value.map((r) => (r.id === saved.review.id ? saved.review : r))
    applySaved(saved)
    editing.value = false
  } catch (error) {
    if (current !== generation) return
    if (errorCode(error) === 'COMMON_400') formErrors.value = errorDetails(error)
    else formError.value = errorMessage(error)
  } finally {
    if (current === generation) submitting.value = false
  }
}

function startEdit() {
  resetForm()
  editing.value = true
}

function cancelEdit() {
  resetForm()
  editing.value = false
}

async function onDelete() {
  if (!(await askConfirm('내 리뷰를 삭제할까요?'))) return
  const current = generation
  const id = myReview.value.id
  submitting.value = true
  resetForm()
  try {
    const rating = await deleteReview(props.conceptId)
    if (current !== generation) return
    if (items.value.some((r) => r.id === id)) offset -= 1
    items.value = items.value.filter((r) => r.id !== id)
    total.value = rating.reviewCount
    myReview.value = null
    formKey.value += 1
    emit('rating-change', { avgRating: rating.avgRating, reviewCount: rating.reviewCount })
  } catch (error) {
    if (current === generation) boxError.value = errorMessage(error)
  } finally {
    if (current === generation) submitting.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: `/concepts/${props.conceptId}` } })
}

const date = (createdAt) => formatDate(createdAt)

watch(() => props.conceptId, load, { immediate: true })
</script>

<template>
  <div class="grid min-w-0 gap-4">
    <div>
      <BaseButton
        v-if="!auth.isLoggedIn"
        variant="secondary"
        data-action="login-to-review"
        @click="goLogin"
      >
        로그인하고 리뷰 남기기
      </BaseButton>

      <ReviewForm
        v-else-if="myReview && editing"
        :initial="myReview"
        submit-label="저장"
        cancellable
        :submitting="busy"
        :errors="formErrors"
        :error="formError"
        data-role="edit-form"
        @submit="onUpdate"
        @cancel="cancelEdit"
      />

      <div
        v-else-if="myReview"
        class="grid gap-2 rounded-[22px] bg-field p-5"
        data-role="my-review"
      >
        <div class="flex flex-wrap items-center gap-2">
          <strong>내 리뷰</strong>
          <StarRating :model-value="myReview.rating" readonly />
        </div>
        <p class="m-0 [overflow-wrap:anywhere] whitespace-pre-wrap" data-field="content">
          {{ myReview.content }}
        </p>
        <div class="flex gap-2">
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="edit"
            :disabled="busy"
            @click="startEdit"
            >수정</BaseButton
          >
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="delete"
            :disabled="busy"
            @click="onDelete"
          >
            삭제
          </BaseButton>
        </div>
        <p v-if="boxError" class="m-0 text-danger" role="alert">{{ boxError }}</p>
      </div>

      <ReviewForm
        v-else
        :key="formKey"
        submit-label="등록"
        :submitting="busy"
        :errors="formErrors"
        :error="formError"
        data-role="create-form"
        @submit="onCreate"
      />
    </div>

    <p v-if="loadingList" class="m-0 text-text-muted">리뷰를 불러오는 중…</p>
    <div v-else-if="listError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert" data-role="list-error">{{ listError }}</p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="retry-reviews"
        @click="loadList(conceptId)"
      >
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="items.length === 0" class="m-0 text-text-muted" data-role="empty">
      아직 리뷰가 없어요. 첫 리뷰를 남겨 주세요
    </p>
    <template v-else>
      <ul class="m-0 grid list-none gap-3 p-0">
        <li
          v-for="review in items"
          :key="review.id"
          class="grid min-w-0 gap-1 border-b border-border pb-3"
          data-role="review"
          :data-id="review.id"
        >
          <div class="flex flex-wrap items-center gap-2">
            <StarRating :model-value="review.rating" readonly />
            <RouterLink
              v-if="review.authorId !== null"
              :to="`/users/${review.authorId}`"
              class="[overflow-wrap:anywhere]"
              >{{ review.authorNickname }}</RouterLink
            >
            <span v-else class="text-text-muted [overflow-wrap:anywhere]">{{
              review.authorNickname
            }}</span>
            <time :datetime="review.createdAt" class="text-sm text-text-muted">{{
              date(review.createdAt)
            }}</time>
          </div>
          <p class="m-0 [overflow-wrap:anywhere] whitespace-pre-wrap" data-field="content">
            {{ review.content }}
          </p>
        </li>
      </ul>
      <p v-if="moreError" class="m-0 text-danger" role="alert">{{ moreError }}</p>
      <BaseButton
        v-if="hasMore"
        variant="secondary"
        class="justify-self-center"
        data-action="more"
        :disabled="busy"
        @click="loadMore"
      >
        더 보기
      </BaseButton>
    </template>
  </div>
</template>
