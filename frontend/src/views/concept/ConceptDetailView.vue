<script setup>
// SC-10 개념 카드 상세 (F-10 AC9~AC13, F-11 리뷰 절 AC13~AC18, F-12 찜 버튼 AC12~AC14, F-17 AC18 글쓰기 버튼). 공개 화면. 로그인하면 응답의 appearances(내 코드 등장 위치)가 채워진다.
// WP-13a: 제목 옆 학습 상태 배지(AC4), 본문 뒤 확인 문항 절(AC14), 회원만 내 메모 절(AC9).
import { computed, onScopeDispose, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchConcept } from '@/api/concepts'
import { errorCode, errorMessage } from '@/api/http'
import CodeBlock from '@/components/concept/CodeBlock.vue'
import ConceptAppearances from '@/components/concept/ConceptAppearances.vue'
import ConceptCheckQuiz from '@/components/concept/ConceptCheckQuiz.vue'
import ConceptNoteSection from '@/components/concept/ConceptNoteSection.vue'
import MyQuestionsPanel from '@/components/concept/MyQuestionsPanel.vue'
import LearningStatusBadge from '@/components/concept/LearningStatusBadge.vue'
import ConceptFlowLine from '@/components/concept/ConceptFlowLine.vue'
import SelfExplainPanel from '@/components/concept/SelfExplainPanel.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import ConceptLevelTabs from '@/components/concept/ConceptLevelTabs.vue'
import ConceptNcsUnits from '@/components/concept/ConceptNcsUnits.vue'
import ConceptReviews from '@/components/concept/ConceptReviews.vue'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import WishButton from '@/components/concept/WishButton.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ReviewPlanAddButton from '@/components/reviewplan/ReviewPlanAddButton.vue'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'
import { availableLevels } from '@/utils/conceptLevels'
import { planDateLabel } from '@/utils/quizFormat'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useHotkeys } from '@/composables/useHotkeys'
import { usePageTitle } from '@/composables/usePageTitle'
import InlineMarkdown from '@/components/concept/InlineMarkdown'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const concept = ref(null)
usePageTitle(() => concept.value?.name) // WP-12b AC14 탭 제목
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')
// 리뷰 목록 total (F-11 AC13). 리뷰 절이 rating-change로 알려 준다
const reviewCount = ref(null)

const difficultyLabel = computed(
  () =>
    LEVELS.find((l) => l.value === concept.value?.difficulty)?.label ?? concept.value?.difficulty,
)
// 수준 글이 하나라도 있으면 탭, 없으면 공통 본문 (CD-1a AC1·AC2)
const hasLevels = computed(() => availableLevels(concept.value?.levels).length > 0)
const rating = computed(() => Number(concept.value?.avgRating ?? 0).toFixed(1))
const rated = computed(() => Number(concept.value?.avgRating ?? 0) > 0) // UC-9 U18
// javascript: 같은 URL이 링크가 되지 않게 http(s)만 <a>로 그린다
const referenceIsLink = computed(() => /^https?:\/\//i.test(concept.value?.referenceUrl ?? ''))

// 관련 카드로 :id를 빠르게 바꾸거나 화면을 떠나면 늦게 도착한 이전 요청의 응답은 버린다 (V-4)
const latest = useLatestRequest()

// 절 공통 모양 (CD-1a: scoped 스타일 대신 Tailwind 클래스)
const SECTION = 'mt-8 min-w-0'
const SECTION_TITLE = 'mt-0 mb-3 text-lg'

async function load(id) {
  const request = latest.begin()
  loading.value = true
  notFound.value = false
  loadError.value = ''
  reviewCount.value = null
  window.scrollTo(0, 0)
  try {
    const result = await fetchConcept(id)
    if (!request.isCurrent()) return
    concept.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    concept.value = null
    if (errorCode(error) === 'CONCEPT_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

// 관련 카드를 눌러 :id만 바뀌어도 다시 조회한다. 다른 화면으로 떠나는 순간에는 조회하지 않는다
watch(
  () => route.params.id,
  (id) => {
    if (route.name === 'concept-detail') load(Number(id))
  },
  { immediate: true },
)

/** 리뷰를 쓰거나 고치거나 지우면 헤더 평점·리뷰 수를 바꾼다 (카드 상세를 다시 부르지 않는다) */
function onRatingChange({ avgRating, reviewCount: count }) {
  if (avgRating !== undefined && concept.value) concept.value.avgRating = avgRating
  reviewCount.value = count
}

/** 찜·해제 결과로 헤더 찜 상태를 맞춘다 (F-12 AC13·AC14, 카드 상세를 다시 부르지 않는다) */
function onWishChange({ wished, wishCount }) {
  if (!concept.value) return
  concept.value.wished = wished
  concept.value.wishCount = wishCount
}

/** 이 카드를 첨부해 커뮤니티 글쓰기로 (F-17 AC18). 비로그인은 로그인 후 돌아온다 */
function writePost() {
  const target = `/community/write?conceptId=${concept.value.id}`
  if (auth.isLoggedIn) router.push(target)
  else router.push({ path: '/login', query: { redirect: target } })
}

// 앱 안 다른 화면에서 왔는지 (WP-12b AC18 U5). 웹 히스토리의 state.back은 앱 안 이동에만 채워진다.
// history.state는 반응형이 아니라 route가 바뀔 때 다시 읽는다 (관련 카드로 이동하면 직전 카드가 back)
const cameFromApp = computed(() => {
  void route.fullPath
  return typeof router.options.history.state?.back === 'string'
})

/** 앱 안에서 왔으면 직전 화면으로(검색 조건·스크롤 복원, F-10 AC12 목록 쿼리 포함), 직접 열었으면 목록 첫 화면으로 */
function goBack() {
  if (cameFromApp.value) router.back()
  else router.push('/concepts')
}

// Esc는 앱 안에서 왔을 때만 등록한다 (직접 연 화면의 단축키 도움말에 하는 일 없는 Esc가 보이지 않게, PR 리뷰).
// 대화상자·팝오버 안의 Esc는 useHotkeys가 그쪽에 넘기고, 리뷰 입력창 안의 Esc는 쓰던 글을 잃지 않게 무시한다
const TYPING = 'input, textarea, select, [contenteditable=""], [contenteditable="true"]'
let disposeEsc = null
watch(
  cameFromApp,
  (on) => {
    disposeEsc?.()
    disposeEsc = on
      ? useHotkeys(
          {
            Escape: (event) => {
              if (event.target instanceof Element && event.target.closest(TYPING)) return
              router.back()
            },
          },
          { label: '직전 화면으로 돌아가기' },
        )
      : null
  },
  { immediate: true },
)
onScopeDispose(() => disposeEsc?.())
</script>

<template>
  <article class="mx-auto min-w-0 max-w-[760px] py-8">
    <BaseButton variant="ghost" size="sm" data-action="back-to-list" @click="goBack">
      {{ cameFromApp ? '← 돌아가기' : '← 개념 카드 목록' }}
    </BaseButton>

    <p v-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>

    <div v-else-if="notFound" class="mt-6 grid justify-items-start gap-3">
      <p>개념 카드를 찾을 수 없어요.</p>
      <BaseButton
        variant="secondary"
        data-action="not-found-to-list"
        @click="router.push('/concepts')"
      >
        목록으로
      </BaseButton>
    </div>

    <p v-else-if="loadError" class="mt-6 text-danger" role="alert">{{ loadError }}</p>

    <template v-else-if="concept">
      <header class="mt-4 grid gap-2">
        <div class="flex flex-wrap items-baseline gap-x-4 gap-y-1">
          <h1 class="m-0 [overflow-wrap:anywhere]">{{ concept.name }}</h1>
          <LearningStatusBadge :status="concept.learningStatus ?? null" />
          <span
            v-if="concept.myLearning?.learnedAt"
            class="text-sm text-text-muted"
            data-field="learned-at"
            >{{ planDateLabel(concept.myLearning.learnedAt) }} 학습함</span
          >
          <span class="flex flex-wrap items-center gap-x-4 gap-y-1">
            <WishButton
              :concept-id="concept.id"
              :wished="concept.wished"
              :wish-count="concept.wishCount"
              @change="onWishChange"
            />
            <span
              v-if="rated"
              class="text-warning"
              data-field="rating"
              :aria-label="`평점 ${rating}`"
              >★ {{ rating }}</span
            >
            <span v-else class="text-text-muted" data-field="rating">아직 평가 없음</span>
            <span v-if="reviewCount !== null" class="text-text-muted" data-role="review-count"
              >· 리뷰 {{ reviewCount }}</span
            >
          </span>
        </div>
        <span class="flex flex-wrap gap-2">
          <BaseBadge>{{ categoryLabel(concept.category) }}</BaseBadge>
          <BaseBadge>{{ difficultyLabel }}</BaseBadge>
        </span>
        <p class="m-0 text-text-muted [overflow-wrap:anywhere]">
          <InlineMarkdown :source="concept.summary" />
        </p>
        <!-- UC-8 L4: 선수 → 이 개념 → 다음 (오늘 복습 카드는 PrerequisiteLine 그대로) -->
        <ConceptFlowLine
          :name="concept.name"
          :prerequisites="concept.prerequisites ?? []"
          :next-concepts="concept.nextConcepts ?? []"
        />
        <ReviewPlanAddButton :concept-id="concept.id" :my-learning="concept.myLearning ?? null" />
        <BaseButton variant="secondary" class="mt-3" data-action="write-post" @click="writePost">
          이 카드로 글쓰기
        </BaseButton>
      </header>

      <section v-if="hasLevels" :class="SECTION" data-section="body">
        <h2 :class="SECTION_TITLE">수준별 설명</h2>
        <ConceptLevelTabs
          :levels="concept.levels"
          :viewer-level="concept.viewerLevel ?? null"
          :body="concept.body ?? null"
        />
      </section>
      <section v-else-if="concept.body" :class="SECTION" data-section="body">
        <h2 :class="SECTION_TITLE">쉬운 설명</h2>
        <MarkdownBody :source="concept.body" />
      </section>

      <section v-if="concept.exampleCode" :class="SECTION" data-section="example">
        <h2 :class="SECTION_TITLE">예제 코드</h2>
        <CodeBlock :code="concept.exampleCode" />
      </section>

      <section v-if="concept.referenceUrl" :class="SECTION" data-section="reference">
        <h2 :class="SECTION_TITLE">출처</h2>
        <a
          v-if="referenceIsLink"
          :href="concept.referenceUrl"
          target="_blank"
          rel="noopener noreferrer"
          class="[overflow-wrap:anywhere]"
        >
          {{ concept.referenceUrl }}
        </a>
        <span v-else class="[overflow-wrap:anywhere]">{{ concept.referenceUrl }}</span>
        <p class="mt-2 mb-0 text-sm text-text-muted">
          카드가 참고한 문서 전체와 라이선스는
          <RouterLink to="/licenses">참고 문서와 라이선스</RouterLink>에 있어요.
        </p>
      </section>

      <!-- 본문 뒤 확인 문항 (WP-13a AC14). 카드가 바뀌면 처음 상태로 다시 부른다 -->
      <ConceptCheckQuiz
        :key="`check-${concept.id}`"
        :concept-id="concept.id"
        :summary="concept.summary"
      />
      <ConceptNoteSection
        v-if="auth.isLoggedIn"
        :key="`note-${concept.id}`"
        :concept-id="concept.id"
      />
      <SelfExplainPanel
        v-if="auth.isLoggedIn"
        :key="`self-explain-${concept.id}`"
        :concept-id="concept.id"
      />
      <MyQuestionsPanel
        v-if="auth.isLoggedIn"
        :key="`my-questions-${concept.id}`"
        :concept-id="concept.id"
      />

      <section v-if="concept.ncsUnits?.length" :class="SECTION" data-section="ncs">
        <h2 :class="SECTION_TITLE">NCS 능력단위</h2>
        <ConceptNcsUnits :units="concept.ncsUnits" />
      </section>

      <section v-if="concept.appearances?.length" :class="SECTION" data-section="appearances">
        <h2 :class="SECTION_TITLE">내 코드에서 등장한 위치</h2>
        <ConceptAppearances :items="concept.appearances" />
      </section>

      <section v-if="concept.related?.length" :class="SECTION" data-section="related">
        <h2 :class="SECTION_TITLE">관련 카드</h2>
        <ul
          class="m-0 grid list-none grid-cols-[repeat(auto-fill,minmax(min(220px,100%),1fr))] gap-4 p-0"
        >
          <li v-for="card in concept.related" :key="card.id">
            <ConceptCard :concept="card" />
          </li>
        </ul>
      </section>

      <section :class="SECTION" data-section="reviews">
        <h2 :class="SECTION_TITLE">리뷰</h2>
        <ConceptReviews :concept-id="concept.id" @rating-change="onRatingChange" />
      </section>
    </template>
  </article>
</template>
