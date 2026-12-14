<script setup>
// askConfirm()이 여는 앱 공통 확인창 (UC-9 U3). App.vue가 셸 밖에 한 번 둔다
import { onBeforeUnmount } from 'vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { confirmState, registerConfirmHost, settleConfirm } from '@/composables/useConfirmDialog'

const unregister = registerConfirmHost()
onBeforeUnmount(unregister)

function onOpenChange(open) {
  if (!open) settleConfirm(false)
}
</script>

<template>
  <ConfirmDialog
    :open="confirmState.open"
    :title="confirmState.title"
    :message="confirmState.message"
    :confirm-label="confirmState.confirmLabel"
    :danger="confirmState.danger"
    data-dialog="app-confirm"
    @update:open="onOpenChange"
    @confirm="settleConfirm(true)"
    @cancel="settleConfirm(false)"
  />
</template>
