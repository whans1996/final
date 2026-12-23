<script setup>
// 샘플 둘러보기 띠 (WP-4 AC16·AC17). 1 설명 → 2 개념 카드 → 3 퀴즈를 StepRail로 보이고, 단계를 고르면 그 탭으로 간다.
// 끝 버튼: 비회원은 가입, 회원은 분석 요청. "다른 샘플 보기"는 /samples
// AX-1 AC41: 개요 탭이 코드 지도 탭 "프로젝트 한눈에"로 들어가 1단계는 코드 지도 탭이다 (샘플이면 한눈에가 펼쳐진 채)
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import StepRail from '@/components/common/StepRail.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from '@/views/landing/links'

const SAMPLE_STEPS = [
  { key: 'structure', label: '1 설명' },
  { key: 'concepts', label: '2 개념 카드' },
  { key: 'quiz', label: '3 퀴즈' },
]

const props = defineProps({
  /** 지금 탭 이름 (structure·concepts·quiz, 그 밖의 탭이면 띠는 1단계로 보인다) */
  tab: { type: String, required: true },
  guest: { type: Boolean, default: true },
})
const emit = defineEmits(['select'])

const step = computed({
  get: () => (SAMPLE_STEPS.some((s) => s.key === props.tab) ? props.tab : 'structure'),
  set: (key) => emit('select', key),
})
</script>

<template>
  <div
    class="flex flex-col gap-3 border-y-2 border-border py-3 sm:flex-row sm:items-center sm:justify-between"
    data-section="sample-tour"
  >
    <!-- 옆에 버튼이 오는 넓은 화면에서 선로가 글자 폭으로 줄어 "2 개념…"으로 잘리지 않게 남는 폭을 다 쓴다 (화면 점검) -->
    <StepRail v-model="step" :steps="SAMPLE_STEPS" label="샘플 둘러보기 단계" class="sm:flex-1" />
    <div class="flex flex-wrap items-center gap-3">
      <RouterLink :to="{ name: 'samples' }" class="text-sm" data-action="other-samples">
        다른 샘플 보기
      </RouterLink>
      <BaseButton
        :to="guest ? SIGNUP_TO : { name: 'analysis-new' }"
        size="sm"
        data-action="sample-cta"
      >
        {{ guest ? '가입하고 내 코드로 분석하기' : '내 코드로 분석하기' }}
      </BaseButton>
    </div>
  </div>
</template>
