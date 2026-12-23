<script setup>
// SC-10 카드 상세 "확인 문항" 절 (WP-13a G6 AC14). 카드 요약으로 만든 4지선다를 화면에서 채점하고 저장하지 않는다.
// 보기가 2개 이상일 때만 절을 보인다. 답하기 전에는 보기 카드 이름을 숨기고(보기 글의 이름은 BE가 ○○로 가림),
// 답하면 정답·오답을 알리고 보기마다 카드 이름과 링크를, 정답 보기에는 가리지 않은 요약(summary)을 보인다.
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchConceptCheck } from '@/api/concepts'
import { addReviewPlan } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { useAuthStore } from '@/stores/auth'
import { planDateLabel } from '@/utils/quizFormat'
import InlineMarkdown from '@/components/concept/InlineMarkdown'

const props = defineProps({
  conceptId: { type: Number, required: true },
  /** 이 카드의 가리지 않은 요약 (답한 뒤 정답 보기에 보인다) */
  summary: { type: String, default: '' },
})

/** 문항을 보일 수 있는지 (보기가 2개 미만이면 false) */
const emit = defineEmits(['ready'])
const auth = useAuthStore()
const check = ref(null)
const loading = ref(true)
const loadError = ref('')
const picked = ref(null) // 고른 보기의 conceptId
const planDate = ref('')
const planError = ref('')
const adding = ref(false)

const answered = computed(() => picked.value !== null)
const correct = computed(() => picked.value === props.conceptId)
const buddy = ref(null)
watch(answered, (on) => {
  if (!on) return
  if (correct.value) buddy.value?.right()
  else buddy.value?.wrong()
})
const visible = computed(() => loadError.value || (check.value?.choices.length ?? 0) >= 2)
const answerName = computed(
  () => check.value?.choices.find((c) => c.conceptId === props.conceptId)?.name ?? '',
)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    check.value = await fetchConceptCheck(props.conceptId)
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
    emit('ready', !!visible.value)
  }
}
onMounted(load)

function reset() {
  picked.value = null
  planDate.value = ''
  planError.value = ''
}

async function addToReview() {
  adding.value = true
  planError.value = ''
  try {
    const plan = await addReviewPlan({ conceptId: props.conceptId })
    planDate.value = plan.planDate
  } catch (error) {
    // 이미 담긴 카드 등은 서버 문구를 그대로 보인다
    planError.value = errorMessage(error)
  } finally {
    adding.value = false
  }
}
</script>

<template>
  <section v-if="!loading && visible" class="mt-8 min-w-0" data-section="check">
    <h2 class="mt-0 mb-3 text-lg font-bold">확인 문제</h2>

    <div v-if="loadError" class="grid justify-items-start gap-2">
      <p class="m-0 text-sm text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-check" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else>
      <fieldset class="m-0 min-w-0 border-0 p-0">
        <legend
          class="mb-4 p-0 text-xl leading-snug font-bold [overflow-wrap:anywhere]"
          data-field="question"
        >
          {{ check.question }}
        </legend>
        <!-- UX-7 AC23: ○○가 빈칸 채우기처럼 보여 헷갈렸다 → 뜻을 한 줄로 -->
        <p
          v-if="!answered && check.choices.some((c) => c.text?.includes('○○'))"
          class="mt-0 mb-2 text-base text-text-muted"
          data-role="mask-hint"
        >
          보기 속 ○○는 그 보기 카드의 이름을 가린 자리예요.
        </p>
        <ul class="m-0 grid list-none gap-3 p-0">
          <li
            v-for="choice in check.choices"
            :key="choice.conceptId"
            class="press rounded-sm bg-bg [--line:var(--vn-edge)] has-checked:bg-primary-soft has-checked:[--edge:var(--vn-primary)] has-checked:[--line:var(--vn-primary)] data-[result=answer]:bg-success-soft data-[result=answer]:[--edge:var(--vn-success)] data-[result=answer]:[--line:var(--vn-success)] data-[result=picked]:bg-danger-soft data-[result=picked]:[--edge:var(--vn-danger)] data-[result=picked]:[--line:var(--vn-danger)]"
            :data-choice="choice.conceptId"
            :data-result="
              answered
                ? choice.conceptId === conceptId
                  ? 'answer'
                  : choice.conceptId === picked
                    ? 'picked'
                    : 'other'
                : undefined
            "
          >
            <label
              class="flex min-h-13 cursor-pointer items-start gap-3 rounded-sm px-4 py-3 has-disabled:cursor-default"
            >
              <input
                v-model="picked"
                type="radio"
                name="concept-check"
                class="mt-1 size-5 shrink-0 accent-primary"
                :value="choice.conceptId"
                :disabled="answered"
              />
              <span class="grid min-w-0 gap-1 [overflow-wrap:anywhere]">
                <span data-field="choice-text">
                  <InlineMarkdown
                    :source="
                      answered && choice.conceptId === conceptId && summary ? summary : choice.text
                    "
                  />
                </span>
                <span v-if="answered" class="text-sm text-text-muted" data-field="choice-name">
                  <span v-if="choice.conceptId === conceptId" class="font-semibold text-text"
                    >정답 ·
                  </span>
                  <span v-else-if="choice.conceptId === picked" class="font-semibold text-text"
                    >고른 답 ·
                  </span>
                  <RouterLink :to="`/concepts/${choice.conceptId}`">{{ choice.name }}</RouterLink>
                </span>
              </span>
            </label>
          </li>
        </ul>
      </fieldset>

      <!-- UX-18: 맞으면 캐릭터가 뛰고, 틀리면 고개를 숙였다 일어난다 -->
      <div class="mt-4 flex items-end gap-3">
        <WayBuddy ref="buddy" :size="84" :mood="answered ? 'smile' : 'curious'" />
        <p
          aria-live="polite"
          class="mt-0 mb-3 min-h-6 text-lg font-bold"
          data-message="check-result"
        >
          <template v-if="answered">
            {{ correct ? '정답이에요.' : `아쉬워요. 정답은 '${answerName}'예요.` }}
          </template>
        </p>
      </div>

      <div v-if="answered" class="mt-2 flex flex-wrap items-center gap-x-3 gap-y-2">
        <BaseButton variant="ghost" size="sm" data-action="retry-quiz" @click="reset">
          다시 풀기
        </BaseButton>
        <template v-if="!correct && auth.isLoggedIn">
          <BaseButton
            variant="secondary"
            size="sm"
            :loading="adding"
            :disabled="!!planDate"
            data-action="check-add-review"
            @click="addToReview"
          >
            복습에 담기
          </BaseButton>
          <p v-if="planDate" class="m-0 text-sm" data-message="check-review-added">
            {{ planDateLabel(planDate) }} 복습 계획에 담았어요.
          </p>
          <p v-else-if="planError" class="m-0 text-sm text-danger" role="alert">
            {{ planError }}
          </p>
        </template>
      </div>
    </template>
  </section>
</template>
