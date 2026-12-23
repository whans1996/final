<script setup>
// 설정 화면 "움직임 줄이기" 절 (FR-1d AC43). 켜면 localStorage `vn.motion`=off로 저장하고 모든 방의 움직임이 멈춘다
// (useReducedMotion이 OS 동작 줄이기·이 설정·?motion=off 셋을 본다. CSS 움직임은 <html class="vn-motion-off">)
import { computed } from 'vue'
import { motionPreference, setMotionPreference } from '@/composables/useReducedMotion'
import { SWITCH_CLASS } from '@/utils/switchClass'

const off = computed({
  get: () => motionPreference() === 'off',
  set: (value) => setMotionPreference(value ? 'off' : null),
})
</script>

<template>
  <section
    class="flex min-w-0 scroll-mt-20 flex-col gap-4 rounded-md bg-surface p-5 sm:p-7"
    data-section="motion"
    aria-labelledby="settings-motion-title"
  >
    <h2 id="settings-motion-title" class="m-0 text-lg font-bold">움직임 줄이기</h2>
    <label class="flex cursor-pointer items-start gap-4">
      <input
        v-model="off"
        type="checkbox"
        role="switch"
        :class="SWITCH_CLASS"
        data-setting="motion-off"
        aria-describedby="settings-motion-hint"
      />
      <span class="order-first flex flex-1 flex-col gap-1">
        <span class="font-semibold">화면의 움직임을 모두 끄기</span>
        <span id="settings-motion-hint" class="text-sm text-text-muted">
          코드 줄 칠하기·카드 움직임·축하 연출이 멈추고 끝난 모습만 보여요. 이 기기에만 저장돼요.
          기기에서 동작 줄이기를 켜 두었으면 이미 줄어 있어요.
        </span>
      </span>
    </label>
  </section>
</template>
