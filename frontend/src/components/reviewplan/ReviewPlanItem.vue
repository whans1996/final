<script setup>
// SC-11 복습 계획 항목 하나 (F-15 AC9·AC10): 완료 체크박스 · 카드 요약 · 이유 배지 · 삭제 · 항목 에러.
// 체크 상태는 부모가 정한다 (요청 중에는 누른 값, 끝나면 서버 상태라 실패하면 되돌아간다).
// 완료한 항목은 학습 상태를 보인다 (L-1c AC13): 퀴즈로 학습함 / 읽음(문항이 있는데 체크만 함) / 학습함.
// NU-1f AC-F3 (시안 Q-Learn 복습 계획 q-pi): 체크하면 체크칸 둘레에 ○(초록 펜, RedPen)가 한 번 그려지고, DONE 줄은 카드 이름에
// 초록 가운뎃줄이 그어지며 줄 아래 선이 왼→오로 한 번 자란다. 동작 줄이기면 끝 상태로 바로 보인다 (U-1c 튀기를 대신한다).
// ○는 누른 순간(요청 중, 낙관적 체크)부터 한 번 그리고, 응답으로 pop 키가 와도 다시 마운트하지 않아 이어서 그린다.
// 처음 불러올 때(또는 기간을 옮겨 다시 불러올 때) 이미 DONE인 항목(pop 없음)은 ○·아래 선 모두 움직이지 않고 끝 상태다
// (U-1c AC7, 물음길 AC-G5 "읽는 동안 조용히"). 아래 선은 pop이 있을 때(방금 체크해 DONE)만 자란다.
// WP-7 AC31: 오늘·밀린 TODO는 체크가 "알았음" 평가라 체크 이름이 바뀌고 옆에 "평가하기" 링크(gradeLink)가 있다.
// 지우기 직전(deleted)이면 그 자리에 "삭제했어요 · 되돌리기"만 보인다.
// NU-3 AC26 (시안 q-pi): 계획 한 건은 한 줄 행이다 — 카드 이름 링크(/concepts/:id, 640 이상은 길면 말줄임) · 사유 배지 · "평가하기" · 삭제 · 체크.
// 요약·평점·찜이 든 ConceptCard 전체는 넣지 않는다 (1280×900에 행 8개 이상).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import RedPen from '@/components/motion/RedPen.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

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
  /** 방금 DONE이 된 체크의 키 (U-1c AC7). null이면 원래 DONE이라 ○·아래 선을 끝 상태로 바로 보인다 */
  pop: { type: [Number, String], default: null },
  /** 삭제를 되돌릴 수 있는 동안 (WP-7 AC31) */
  deleted: { type: Boolean, default: false },
  /** 오늘·밀린 TODO의 평가 화면 주소 (WP-7 AC31). null이면 링크 없음 */
  gradeLink: { type: String, default: null },
  /** 연주황 날짜 칸(오늘·밀린 복습) 안이면 흰 줄, 아니면 바탕색 줄 (UX-17) */
  soft: { type: Boolean, default: false },
})

const emit = defineEmits(['toggle', 'remove', 'undo-remove'])

const reduced = useReducedMotion()
/** 처음부터 DONE이던 항목 (방금 체크한 것이 아님). ○를 그리지 않고 끝 상태로 둔다 */
const settled = computed(() => props.pop === null && props.item.status === 'DONE')
/** DONE 줄 아래 선: 방금 체크했을 때만 한 번 자란다. 동작 줄이기·처음부터 DONE이면 다 자란 채 */
const doneLineStyle = computed(() =>
  reduced.value || props.pop === null
    ? null
    : { animation: 'vn-rail-fill var(--vn-dur-draw) var(--vn-ease) both' },
)

/** 'QUIZ' | 'READ' | 'LEARNED' | null (TODO) */
const learnState = computed(() => {
  if (props.item.status !== 'DONE') return null
  if (props.item.doneVia === 'QUIZ') return 'QUIZ'
  return props.item.quizRequired ? 'READ' : 'LEARNED'
})
</script>

<template>
  <li v-if="deleted" class="list-none" :data-plan-id="item.id" data-deleted>
    <p
      class="m-0 flex min-h-15 flex-wrap items-center gap-x-2 rounded-sm px-4 text-sm sm:px-6"
      :class="soft ? 'bg-surface' : 'bg-bg'"
      role="status"
    >
      {{ item.concept.name }} 삭제했어요 ·
      <BaseButton variant="ghost" size="sm" data-action="undo-remove" @click="emit('undo-remove')">
        되돌리기
      </BaseButton>
    </p>
  </li>
  <li v-else class="relative list-none" :data-plan-id="item.id" :data-status="item.status">
    <!-- 한 줄 행 (AC26, 640 이상). 좁으면 이름이 한 줄을 다 쓰고(잘리지 않는다) 단추가 다음 줄로 간다 (UX-17) -->
    <div
      class="flex flex-wrap items-center gap-x-2 gap-y-1 rounded-sm px-4 py-2 sm:flex-nowrap sm:gap-3 sm:ps-6 sm:pe-2"
      :class="soft ? 'bg-surface' : 'bg-bg'"
      data-role="plan-row"
    >
      <div
        class="min-w-0 basis-full sm:flex-1 sm:basis-0"
        :class="{
          'opacity-75 [&_[data-field=name]]:line-through [&_[data-field=name]]:decoration-ok [&_[data-field=name]]:decoration-2':
            item.status === 'DONE',
        }"
        data-role="plan-card"
      >
        <RouterLink
          :to="`/concepts/${item.concept.id}`"
          class="block py-2.5 font-bold wrap-anywhere text-text no-underline hover:underline sm:truncate"
          :title="item.concept.name"
          :data-concept-id="item.concept.id"
          data-field="name"
          >{{ item.concept.name }}</RouterLink
        >
      </div>
      <BaseBadge
        class="me-auto flex-none sm:me-0"
        :tone="REASON_TONES[item.reason] ?? 'neutral'"
        :data-reason="item.reason"
      >
        {{ REASON_LABELS[item.reason] ?? item.reason }}
      </BaseBadge>
      <RouterLink
        v-if="gradeLink"
        :to="gradeLink"
        class="inline-flex min-h-11 flex-none items-center rounded-full px-3 text-sm font-semibold whitespace-nowrap text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
        data-action="grade-plan"
        >평가하기</RouterLink
      >
      <BaseButton
        class="flex-none px-3!"
        variant="ghost"
        size="sm"
        :disabled="busy"
        data-action="remove"
        @click="emit('remove')"
      >
        삭제
      </BaseButton>
      <!-- 44px 누름 칸. 체크하면 체크칸 둘레에 ○를 한 번 그린다 (상태는 체크박스 자체가 말한다) -->
      <label
        class="flex min-h-11 flex-none cursor-pointer items-center gap-2 rounded-full ps-2 pe-4 text-sm font-semibold transition-colors has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
        :class="checked ? 'bg-success-soft text-success' : 'bg-ink text-bg hover:opacity-85'"
        data-role="check"
      >
        <RedPen variant="circle" tone="ok" :play="checked" :instant="settled">
          <span class="grid size-7 place-items-center">
            <input
              type="checkbox"
              class="size-4 accent-ok"
              :checked="checked"
              :disabled="busy"
              :aria-label="
                gradeLink
                  ? `${item.concept.name} 알았음으로 평가`
                  : `${item.concept.name} 복습 완료`
              "
              @change="emit('toggle', $event.target.checked)"
            />
          </span>
        </RedPen>
        <span aria-hidden="true">{{ gradeLink ? '알았음' : '완료' }}</span>
      </label>
    </div>
    <p
      v-if="learnState"
      class="mt-1 ms-4 text-sm sm:ms-6"
      :class="learnState === 'READ' ? 'text-text-muted' : 'text-success'"
      :data-learn-state="learnState"
    >
      <template v-if="learnState === 'QUIZ'">퀴즈로 학습함</template>
      <template v-else-if="learnState === 'LEARNED'">학습함</template>
      <template v-else>
        읽음 · 퀴즈를 맞히면 학습함 ·
        <RouterLink to="/review?tab=wrong" data-action="item-wrong-notes">오답 노트</RouterLink>
      </template>
    </p>
    <p
      v-if="error"
      class="mt-1 ms-4 text-sm sm:ms-6 text-danger"
      role="alert"
      data-message="item-error"
    >
      {{ error }}
    </p>
    <!-- DONE 줄 아래 선 (시안 q-pi[data-status=DONE]::after) -->
    <span
      v-if="item.status === 'DONE'"
      class="pointer-events-none absolute inset-x-0 -bottom-1.5 h-[3px] origin-left rounded-full bg-ok"
      :style="doneLineStyle"
      aria-hidden="true"
      data-role="done-line"
    />
  </li>
</template>
