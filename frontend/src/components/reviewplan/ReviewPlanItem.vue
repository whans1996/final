<script setup>
// SC-11 복습 계획 항목 하나 (F-15 AC9·AC10): 완료 체크박스 · 카드 요약 · 이유 배지 · 삭제 · 항목 에러.
// 체크 상태는 부모가 정한다 (요청 중에는 누른 값, 끝나면 서버 상태라 실패하면 되돌아간다).
// 완료한 항목은 학습 상태를 보인다 (L-1c AC13): 퀴즈로 학습함 / 읽음(문항이 있는데 체크만 함) / 학습함.
// 방금 체크해 DONE이 되면 부모가 pop 키를 주고, 체크 표시와 학습 상태 줄이 한 번 튄다 (U-1c AC7).
// WP-7 AC31: 오늘·밀린 TODO는 체크가 "알았음" 평가라 체크 이름이 바뀌고 옆에 "평가하기" 링크(gradeLink)가 있다.
// 지우기 직전(deleted)이면 그 자리에 "삭제했어요 · 되돌리기"만 보인다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import RewardPop from '@/components/reward/RewardPop.vue'

// INTERVIEW: 면접 답 피드백이 빠졌다·틀렸다고 짚은 개념 (I-1b AC15)
const REASON_LABELS = {
  WRONG: '오답',
  WISH: '찜',
  MANUAL: '직접',
  INTERVIEW: '면접',
  NCS: '능력단위',
}

/** 사유별 배지 색. 사유마다 다른 색이다 */
const REASON_TONES = {
  WRONG: 'danger',
  WISH: 'warning',
  MANUAL: 'primary',
  INTERVIEW: 'info',
  NCS: 'success',
}

const props = defineProps({
  /** ReviewPlanItemResponse */
  item: { type: Object, required: true },
  checked: { type: Boolean, required: true },
  busy: { type: Boolean, default: false },
  error: { type: String, default: '' },
  /** 방금 DONE이 된 체크의 튀기 키 (U-1c AC7). null이면 튀지 않는다 */
  pop: { type: [Number, String], default: null },
  /** 삭제를 되돌릴 수 있는 동안 (WP-7 AC31) */
  deleted: { type: Boolean, default: false },
  /** 오늘·밀린 TODO의 평가 화면 주소 (WP-7 AC31). null이면 링크 없음 */
  gradeLink: { type: String, default: null },
})

const emit = defineEmits(['toggle', 'remove', 'undo-remove'])

/** 'QUIZ' | 'READ' | 'LEARNED' | null (TODO) */
const learnState = computed(() => {
  if (props.item.status !== 'DONE') return null
  if (props.item.doneVia === 'QUIZ') return 'QUIZ'
  return props.item.quizRequired ? 'READ' : 'LEARNED'
})
</script>

<template>
  <li v-if="deleted" class="list-none" :data-plan-id="item.id" data-deleted>
    <p class="m-0 flex flex-wrap items-center gap-x-2 text-sm" role="status">
      {{ item.concept.name }} 삭제했어요 ·
      <BaseButton variant="ghost" size="sm" data-action="undo-remove" @click="emit('undo-remove')">
        되돌리기
      </BaseButton>
    </p>
  </li>
  <li v-else class="list-none" :data-plan-id="item.id" :data-status="item.status">
    <!-- 640 미만에서는 카드가 체크박스 옆 한 줄을 다 쓰고 사유·삭제가 아랫줄로 간다 -->
    <!-- 이전 전 배치를 지키려고 480px 기준을 그대로 둔다 (sm·lg와 다름, CD-1b와 같은 예외) -->
    <div class="flex flex-wrap items-center gap-3 min-[481px]:flex-nowrap">
      <RewardPop class="flex-none leading-none" :play="pop">
        <input
          type="checkbox"
          class="size-5 flex-none"
          :checked="checked"
          :disabled="busy"
          :aria-label="
            gradeLink ? `${item.concept.name} 알았음으로 평가` : `${item.concept.name} 복습 완료`
          "
          @change="emit('toggle', $event.target.checked)"
        />
      </RewardPop>
      <div
        class="min-w-0 grow basis-[calc(100%-2rem)] min-[481px]:basis-0"
        :class="{ 'opacity-55': item.status === 'DONE' }"
        data-role="plan-card"
      >
        <ConceptCard :concept="item.concept" />
      </div>
      <div
        class="ms-8 flex flex-none items-center gap-2 min-[481px]:ms-0 min-[481px]:flex-col min-[481px]:items-end"
      >
        <BaseBadge :tone="REASON_TONES[item.reason] ?? 'neutral'" :data-reason="item.reason">
          {{ REASON_LABELS[item.reason] ?? item.reason }}
        </BaseBadge>
        <RouterLink v-if="gradeLink" :to="gradeLink" class="text-sm" data-action="grade-plan"
          >평가하기</RouterLink
        >
        <BaseButton
          variant="secondary"
          size="sm"
          :disabled="busy"
          data-action="remove"
          @click="emit('remove')"
        >
          삭제
        </BaseButton>
      </div>
    </div>
    <RewardPop
      v-if="learnState"
      as="p"
      class="mt-1 ms-8 origin-left text-sm"
      :class="learnState === 'READ' ? 'text-text-muted' : 'text-success'"
      :data-learn-state="learnState"
      :play="pop"
    >
      <template v-if="learnState === 'QUIZ'">퀴즈로 학습함</template>
      <template v-else-if="learnState === 'LEARNED'">학습함</template>
      <template v-else>
        읽음 · 퀴즈를 맞히면 학습함 ·
        <RouterLink to="/wrong-notes" data-action="item-wrong-notes">오답 노트</RouterLink>
      </template>
    </RewardPop>
    <p v-if="error" class="mt-1 ms-8 text-sm text-danger" role="alert" data-message="item-error">
      {{ error }}
    </p>
  </li>
</template>
