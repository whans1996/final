<script setup>
// UC-8 L2 개념 탭 맨 위 "학습 경로". 이 분석의 개념과 그 선수 개념을 선수 관계 순서로 보인다.
// 다음에 배울 단계(첫 비학습)에만 형광펜과 "이 개념부터 보기". 상태는 글자로(✓ 학습함·읽음·아직).
// AU-1 AC35: 번호는 하나(경로 순서 order)만 보인다. 선수 깊이(stage)는 따로 적지 않는다. "n개 학습함"은 퀴즈를 맞히거나 복습을 끝낸 개념만 센다(BE).
// 앞 5단계(UX-7 AC14)를 보이고 나머지는 "나머지 n단계 보기"로 연다. 빈 경로·읽기 실패면 구획을 그리지 않는다 (개념 목록은 그대로, spec AC6)
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchLearningPath } from '@/api/analyses'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import { linesQuery } from '@/utils/flowEvidence'

const props = defineProps({
  analysisId: { type: Number, required: true },
})

// loaded: 개념 목록의 표지판(배움·아직)이 같은 단계 상태를 쓴다 (UX-18)
const emit = defineEmits(['select-file', 'loaded'])

/** 처음 보이는 단계 수 */
// UX-7 AC14: 입문자가 한눈에 볼 만큼 앞 5단계만 펼친다
const VISIBLE = 5

const path = ref(null)

onMounted(async () => {
  try {
    path.value = (await fetchLearningPath(props.analysisId)) ?? null
    emit('loaded', path.value?.steps ?? [])
  } catch {
    path.value = null // 경로는 보조 정보라 실패해도 개념 목록만 보인다
  }
})

const showAll = ref(false)
const steps = computed(() => path.value?.steps ?? [])
const shown = computed(() => (showAll.value ? steps.value : steps.value.slice(0, VISIBLE)))
const hiddenCount = computed(() => steps.value.length - shown.value.length)

// UX-7 AC15 (B2): "n개 학습함"은 아래 단계 표시와 같은 기준(단계 status LEARNED)으로 센다.
// BE learned는 경로 밖 개념까지 세어 "1개 학습함인데 모두 아직"이 나왔다
const learnedCount = computed(() => steps.value.filter((s) => s.status === 'LEARNED').length)

const STATUS = { LEARNED: '✓ 학습함', READ: '읽음', TODO: '아직' }

function isNext(step) {
  return step.concept.id === path.value?.nextConceptId
}
</script>

<template>
  <section v-if="steps.length" class="flex flex-col gap-2" data-section="learning-path">
    <header class="flex flex-wrap items-baseline gap-x-3">
      <h3 class="m-0 text-lg font-bold">학습 경로</h3>
      <p class="m-0 text-sm text-text-muted" data-role="path-progress">
        {{ steps.length }}단계 중 {{ learnedCount }}개 학습함
      </p>
    </header>
    <p class="m-0 text-sm text-text-muted">선수 개념부터 순서대로 보면 이 코드가 쉬워져요.</p>

    <ol class="m-0 flex list-none flex-col p-0">
      <li
        v-for="step in shown"
        :key="step.concept.id"
        class="flex flex-wrap items-center gap-x-3 border-t-2 border-border py-1.5 first:border-t-0"
        data-path-step
        :data-next="isNext(step) || undefined"
        :aria-current="isNext(step) ? 'step' : undefined"
      >
        <span class="w-6 font-num text-sm font-bold text-text-muted">{{ step.order }}</span>
        <RouterLink
          :to="`/concepts/${step.concept.id}`"
          class="inline-flex min-h-11 items-center font-bold text-text no-underline wrap-anywhere hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="isNext(step) ? 'rounded-sm bg-way-soft px-3' : ''"
          data-role="path-concept"
        >
          {{ step.concept.name }}
        </RouterLink>
        <p class="m-0 flex min-w-0 flex-1 basis-24 flex-wrap gap-x-2 text-xs text-text-muted">
          <span data-role="path-origin">{{
            step.origin === 'CODE' ? '내 코드' : '선수 개념'
          }}</span>
          <button
            v-if="step.fileId"
            type="button"
            class="cursor-pointer text-left text-primary wrap-anywhere hover:underline"
            data-action="path-open-file"
            @click="emit('select-file', step.fileId, linesQuery(step.startLine, step.endLine))"
          >
            <FilePath v-if="step.filePath" :path="step.filePath" /><span v-if="step.lineHint">
              · {{ step.lineHint }}</span
            >
          </button>
        </p>
        <RouterLink
          v-if="isNext(step)"
          :to="`/concepts/${step.concept.id}`"
          class="inline-flex min-h-11 items-center text-sm font-bold no-underline hover:underline"
          data-action="path-start"
        >
          이 개념부터 보기
        </RouterLink>
        <span class="text-sm text-text-muted" data-role="path-status">{{
          STATUS[step.status] ?? '아직'
        }}</span>
      </li>
    </ol>
    <BaseButton
      v-if="hiddenCount > 0"
      variant="ghost"
      size="sm"
      class="self-start"
      data-action="path-more"
      @click="showAll = true"
    >
      나머지 {{ hiddenCount }}단계 보기
    </BaseButton>
  </section>
</template>
