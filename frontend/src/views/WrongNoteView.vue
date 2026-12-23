<script setup>
// SC-27 오답 노트 (L-1b AC12). 지금 열 수 있는 분석에서 마지막 답이 틀린 문항을 개념별로 묶어 보여 준다.
// 개념 묶음은 서버 순서 그대로(문항 수가 많은 개념부터, 개념 없는 묶음은 맨 뒤). 항목마다 그 문항만 다시 풀 수 있다 (WP-7 AC16).
// 묶음은 GROUP_PAGE개씩 보이고 "더 보기"로 늘린다. 서버가 한 번에 주므로 화면에서 자른다 (WP-7 AC21).
// 틀린 문항이 없으면 learning-summary로 다음 행동을 고른다: 오늘 복습이 있으면 /review, 없으면 이어서 풀 퀴즈, 둘 다 없으면 내 분석 (AC21).
// NU-3 AC9: 복습 한 화면(ReviewHubView)의 "틀린 문항" 탭(/review?tab=wrong)으로 embedded일 때는 제목이 h2이고 바깥 폭·여백을 뺀다.
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchWrongNotes } from '@/api/quizzes'
import { fetchLearningSummary } from '@/api/learning'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import WrongNoteItem from '@/components/quiz/WrongNoteItem.vue'

const props = defineProps({
  /** 복습 한 화면의 탭 안 (NU-3 AC9): 제목 h2, 바깥 폭·여백 없음 */
  embedded: { type: Boolean, default: false },
})

const note = ref(null)
const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

const GROUP_PAGE = 20

const shownCount = computed(
  () => note.value?.groups.reduce((sum, group) => sum + group.items.length, 0) ?? 0,
)
const groupLimit = ref(GROUP_PAGE)
const visibleGroups = computed(() => note.value?.groups.slice(0, groupLimit.value) ?? [])
const hiddenGroups = computed(() => (note.value?.groups.length ?? 0) - visibleGroups.value.length)

/** 빈 상태 다음 행동 { to, label, action } (AC21) */
const emptyNext = ref({ to: '/analyses', label: '내 분석 보기', action: 'analyses' })
const emptyNextRequest = useLatestRequest()
async function loadEmptyNext() {
  const req = emptyNextRequest.begin()
  try {
    const summary = await fetchLearningSummary()
    if (!req.isCurrent()) return
    const quiz = summary?.continueQuizzes?.[0]
    if (summary?.todayReviewCount > 0) {
      emptyNext.value = {
        to: '/review',
        label: `오늘 복습 ${summary.todayReviewCount}개 시작`,
        action: 'review',
      }
    } else if (quiz) {
      emptyNext.value = {
        to: `/analyses/${quiz.analysisId}/quiz`,
        label: `다른 분석 퀴즈: ${quiz.analysisTitle}`,
        action: 'next-quiz',
      }
    }
  } catch {
    // 내 분석 보기 그대로
  }
}

async function load() {
  const req = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchWrongNotes()
    if (!req.isCurrent()) return
    note.value = result
    groupLimit.value = GROUP_PAGE
    if (result.totalCount === 0) loadEmptyNext()
  } catch (error) {
    if (!req.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section :class="['flex flex-col gap-4', props.embedded ? undefined : 'py-8']">
    <!-- AU-1 AC34: 제목은 한 겹 ("오답 노트" + 문항 수). AC38: 복습 한 화면 안에서는 탭 이름이 제목을 대신한다 -->
    <div class="flex flex-wrap items-baseline gap-2.5" data-role="wrong-title">
      <component :is="props.embedded ? 'h2' : 'h1'" :class="props.embedded ? 'sr-only' : 'm-0'"
        >오답 노트</component
      >
      <!-- UX-17 (시안 Wrong): 몇 문항인지 크게 -->
      <p v-if="note && note.totalCount > 0" class="m-0 text-2xl font-black">
        틀린 문항 <span class="font-num" data-message="total">{{ note.totalCount }}개</span>
      </p>
    </div>

    <AsyncState
      :loading="loading"
      :error="loadError"
      :empty="note?.totalCount === 0"
      empty-message="틀린 문항이 없어요."
      @retry="load"
    >
      <template #empty-action>
        <BaseButton
          :to="emptyNext.to"
          variant="secondary"
          size="sm"
          :data-action="emptyNext.action"
          >{{ emptyNext.label }}</BaseButton
        >
      </template>

      <template v-if="note">
        <p
          v-if="note.totalCount > shownCount"
          class="m-0 text-sm text-text-muted"
          data-message="truncated"
        >
          최근 {{ shownCount }}개를 보여 줘요.
        </p>

        <section
          v-for="group in visibleGroups"
          :key="group.concept?.id ?? 'none'"
          class="flex min-w-0 flex-col gap-3"
          :data-group="group.concept?.id ?? 'none'"
        >
          <h2 class="m-0 mt-2 flex flex-wrap items-center gap-x-2.5 text-base font-bold">
            <RouterLink
              v-if="group.concept"
              :to="`/concepts/${group.concept.id}`"
              class="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 py-1 text-sm wrap-anywhere text-primary no-underline transition-colors hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
              data-part="concept"
              >{{ group.concept.name }}</RouterLink
            >
            <span v-else data-part="concept">관련 카드 없음</span>
            <span class="text-sm font-normal text-text-muted" data-part="count"
              >{{ group.items.length }}문항</span
            >
          </h2>
          <ol class="m-0 flex list-none flex-col gap-3 p-0">
            <WrongNoteItem v-for="item in group.items" :key="item.questionId" :item="item" />
          </ol>
        </section>
        <BaseButton
          v-if="hiddenGroups > 0"
          variant="secondary"
          class="self-start"
          data-action="more-groups"
          @click="groupLimit += GROUP_PAGE"
          >개념 더 보기 ({{ hiddenGroups }}개 남음)</BaseButton
        >
      </template>
    </AsyncState>
  </section>
</template>
