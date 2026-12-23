<script setup>
// SC-04 대시보드 시작 안내 (FR-1b AC18·AC19, docs/specs/FR-1-ui.md 10절: UX-7 AC84·AC85의 3단계 안내를 가입 직후 3질문으로 대체).
// 3질문(/welcome)에 아직 답하지 않았고 목표 직무도 없는 회원에게만 3질문으로 가는 카드 하나를 맨 위에 보인다
// (가입하고 3질문 전에 창을 닫은 회원, FR-1b 전에 가입한 회원). 질문은 /welcome 한 곳에만 있다.
// "건너뛰기"는 BE에 마친 것으로 남겨 PC를 바꿔도 다시 묻지 않고, 그때부터 말풍선 도움말이 시작된다 (AC19·AC21).
import { ref } from 'vue'
import { fetchCareerGoal } from '@/api/career'
import BaseButton from '@/components/common/BaseButton.vue'
import { useCoachMarks } from '@/components/onboarding/useCoachMarks'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const coach = useCoachMarks()
const visible = ref(false)

/** 예전 시작 안내(UX-7)에서 "건너뛰기"를 누른 회원을 기억하던 localStorage 키. 그 회원에게도 다시 묻지 않는다 */
const legacySkipKey = (userId) => `vibenote.startGuide.skipped.${userId}`

function skippedBefore() {
  const id = auth.user?.id
  if (id == null) return false
  try {
    return localStorage.getItem(legacySkipKey(id)) === '1'
  } catch {
    return false
  }
}

async function init() {
  if (skippedBefore()) return
  // 기록을 못 받았으면(null) 묻지 않는다: 안내는 덤이다
  const onboarding = await coach.load()
  if (!onboarding || onboarding.welcomeDoneAt) return
  try {
    const goal = await fetchCareerGoal()
    visible.value = !!goal && goal.set === false
  } catch {
    visible.value = false
  }
}
init()

async function skip() {
  visible.value = false
  try {
    await coach.save({ welcomeDone: true })
  } catch {
    // BE에 못 남기면 이 브라우저에라도 남겨 다시 묻지 않는다
    const id = auth.user?.id
    if (id == null) return
    try {
      localStorage.setItem(legacySkipKey(id), '1')
    } catch {
      // 저장소도 못 쓰면 이번만 닫는다
    }
  }
}
</script>

<template>
  <section
    v-if="visible"
    class="flex flex-wrap items-center justify-between gap-4 rounded-md bg-surface-2 px-5 py-4 sm:px-7"
    data-section="start-guide"
    aria-labelledby="start-guide-title"
  >
    <div class="flex min-w-0 flex-col gap-1">
      <h2 id="start-guide-title" class="m-0 text-lg">시작 안내</h2>
      <p class="m-0 text-sm text-text-muted">
        목표 직무, 내 프로젝트, 코드 읽기 수준. 세 가지만 답하면 설명과 준비도가 나에게 맞춰져요.
        1분이면 돼요.
      </p>
    </div>
    <div class="flex flex-wrap items-center gap-2">
      <BaseButton
        variant="secondary"
        size="sm"
        :to="{ name: 'welcome' }"
        data-action="start-guide-go"
      >
        세 가지 답하기
      </BaseButton>
      <BaseButton variant="ghost" size="sm" data-action="skip-start-guide" @click="skip">
        건너뛰기
      </BaseButton>
    </div>
  </section>
</template>
