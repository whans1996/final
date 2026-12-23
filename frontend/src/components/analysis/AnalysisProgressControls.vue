<script setup>
// 진행 화면의 알림·취소 (WP-4 AC10·AC11). 취소는 확인 한 번(되돌릴 수 없어 첫 포커스는 "계속 분석") 뒤 API를 부르고,
// 이미 끝났으면(409) 최신 상태를 다시 불러오라고 알린다. 알림 권한은 버튼을 누를 때만 묻는다.
import { RouterLink } from 'vue-router'
import { ref } from 'vue'
import { cancelAnalysis } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** useCompletionNotice의 permission ('default'|'granted'|'denied'|'unsupported') */
  notifyPermission: { type: String, required: true },
  notifyEnabled: { type: Boolean, default: false },
})
const emit = defineEmits(['enable-notify', 'cancelled', 'refresh'])

const confirmOpen = ref(false)
const cancelling = ref(false)
const cancelError = ref('')

async function confirmCancel() {
  cancelling.value = true
  cancelError.value = ''
  try {
    const result = await cancelAnalysis(props.analysisId)
    confirmOpen.value = false
    emit('cancelled', result)
  } catch (error) {
    confirmOpen.value = false
    if (errorCode(error) === 'ANALYSIS_020') emit('refresh')
    else cancelError.value = errorMessage(error)
  } finally {
    cancelling.value = false
  }
}
</script>

<template>
  <div class="flex flex-wrap items-center gap-3" data-section="progress-controls">
    <p
      v-if="notifyPermission === 'denied' || notifyPermission === 'unsupported'"
      class="m-0 text-sm text-text-muted"
      data-message="notify-off"
    >
      브라우저 알림이 꺼져 있어요
      <!-- AU-1 AC62: 켜는 방법 안내 -->
      <RouterLink
        v-if="notifyPermission === 'denied'"
        :to="{ path: '/help', hash: '#faq-notify-b' }"
        class="ms-1"
        data-action="notify-help"
        >켜는 방법</RouterLink
      >
    </p>
    <p v-else-if="notifyEnabled" class="m-0 text-sm text-text-muted" data-message="notify-on">
      끝나면 알려 드릴게요
    </p>
    <BaseButton
      v-else
      variant="secondary"
      size="sm"
      data-action="enable-notify"
      @click="emit('enable-notify')"
    >
      끝나면 알림 받기
    </BaseButton>
    <!-- AU-1 AC62: 되돌릴 수 없는 버튼은 빨간 외곽선 (확인 창의 꽉 찬 빨강과 구분) -->
    <BaseButton
      variant="danger-outline"
      size="sm"
      data-action="cancel-analysis"
      :disabled="cancelling"
      @click="confirmOpen = true"
    >
      분석 취소
    </BaseButton>
    <p v-if="cancelError" class="m-0 w-full text-sm text-danger" role="alert" data-error="cancel">
      {{ cancelError }}
    </p>
    <ConfirmDialog
      v-model:open="confirmOpen"
      title="분석을 취소할까요?"
      message="취소하면 되돌릴 수 없어요. 처음부터 다시 요청해야 해요."
      confirm-label="분석 취소"
      cancel-label="계속 분석"
      danger
      :loading="cancelling"
      @confirm="confirmCancel"
    />
  </div>
</template>
