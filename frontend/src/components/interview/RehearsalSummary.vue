<script setup>
// 리허설 돌아보기 (NU-3 AC33). 질문마다 등급(모양+글자, answerState.js)·짚은 것·빠진 것 수·걸린 시간을 표로 보이고 총 걸린 시간을 적는다.
// 빠진 것이 있거나 답하지 않은(저장만 한·피드백 실패 포함) 질문은 "다시 답하기"로 그 질문에 돌아간다 (`retry`에 순번).
// 한도 때문에 저장만 한 답이 있으면 "피드백은 한도가 풀리면 받을 수 있어요". 열리면 제목으로 포커스를 옮긴다.
import StateIcon from '@/components/common/StateIcon.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { onMounted, ref } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { answerState } from '@/components/interview/answerState'
import { elapsedLabel } from '@/utils/interviewFormat'

defineProps({
  /** [{ id, number, question, state(answerState 키), covered, missed, elements(3요소 충족 수, AU-1 AC45), elapsedSeconds }] (수를 모르면 null) */
  rows: { type: Array, required: true },
  /** 답한 시간의 합 (초) */
  totalSeconds: { type: Number, default: 0 },
  /** 한도 때문에 저장만 한 답이 있는가 */
  limited: { type: Boolean, default: false },
})

const emit = defineEmits(['retry', 'close'])

const RETRY_STATES = ['NONE', 'SAVED', 'FAILED']

function canRetry(row) {
  return RETRY_STATES.includes(row.state) || (row.missed ?? 0) > 0
}

const count = (value) => (value == null ? '–' : String(value))

const heading = ref(null)
onMounted(() => heading.value?.focus())
</script>

<template>
  <section class="flex flex-col gap-5" data-section="rehearsal-summary">
    <div class="flex items-end gap-5">
      <WayBuddy :size="110" mood="happy" pose="ex" />
      <div class="flex flex-col gap-1 pb-3">
        <h3 ref="heading" tabindex="-1" class="m-0 text-xl font-black focus:outline-none">
          리허설 돌아보기
        </h3>
        <p class="m-0 font-num font-semibold" data-role="total-elapsed">
          총 걸린 시간 {{ totalSeconds > 0 ? elapsedLabel(totalSeconds) : '0초' }}
        </p>
      </div>
    </div>
    <p
      v-if="limited"
      class="rounded-sm bg-code-bg px-5 py-3 text-sm"
      role="status"
      data-message="feedback-limit"
    >
      피드백은 한도가 풀리면 받을 수 있어요
    </p>
    <div class="overflow-x-auto">
      <table class="w-full min-w-[36rem] border-collapse text-[15px]">
        <caption class="sr-only">
          질문마다 결과와 짚은 것·빠진 것 수, 걸린 시간
        </caption>
        <thead>
          <tr class="border-b border-border text-start text-text-muted">
            <th scope="col" class="py-3 pe-3 text-start font-semibold">질문</th>
            <th scope="col" class="py-3 pe-3 text-start font-semibold">결과</th>
            <th scope="col" class="py-3 pe-3 text-end font-semibold">짚은 것</th>
            <th scope="col" class="py-3 pe-3 text-end font-semibold">빠진 것</th>
            <th scope="col" class="py-3 pe-3 text-end font-semibold">3요소</th>
            <th scope="col" class="py-3 pe-3 text-end font-semibold">걸린 시간</th>
            <th scope="col" class="py-3 text-start font-semibold">다시</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="(row, index) in rows"
            :key="row.id"
            class="border-b border-border align-top"
            :data-row="row.id"
          >
            <th scope="row" class="py-3 pe-3 text-start font-normal wrap-anywhere">
              <span class="font-num font-semibold">Q{{ row.number }}.</span> {{ row.question }}
            </th>
            <td class="py-3 pe-3 whitespace-nowrap" :data-state="row.state">
              <StateIcon
                v-if="answerState(row.state).icon"
                :state="answerState(row.state).icon"
                class="me-1"
              /><span v-else aria-hidden="true" class="me-1 font-num">{{
                answerState(row.state).shape
              }}</span
              >{{ answerState(row.state).label }}
            </td>
            <td class="py-3 pe-3 text-end font-num">{{ count(row.covered) }}</td>
            <td class="py-3 pe-3 text-end font-num">{{ count(row.missed) }}</td>
            <td class="py-3 pe-3 text-end font-num" data-role="elements-met">
              {{ row.elements == null ? '–' : `${row.elements}/3` }}
            </td>
            <td class="py-3 pe-3 text-end whitespace-nowrap">
              {{ row.elapsedSeconds == null ? '–' : elapsedLabel(row.elapsedSeconds) }}
            </td>
            <td class="py-3">
              <BaseButton
                v-if="canRetry(row)"
                variant="ghost"
                size="sm"
                :aria-label="`Q${row.number} 다시 답하기`"
                :data-index="index"
                data-action="retry-question"
                @click="emit('retry', index)"
              >
                다시 답하기
              </BaseButton>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="close-rehearsal"
        @click="emit('close')"
      >
        면접 질문 목록으로
      </BaseButton>
    </div>
  </section>
</template>
