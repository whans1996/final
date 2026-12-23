<script setup>
// K-2a AC17 관리자 카드 화면의 "NCS 동기화": 공공데이터 API에서 능력단위를 다시 받아 upsert한다 (AC10).
// 누르는 동안 버튼을 막고, 결과 수나 서버 에러 메시지(NCS_001 키 없음·NCS_002 API 오류)를 한 줄로 보인다.
import { ref } from 'vue'
import { syncNcsUnits } from '@/api/adminConcepts'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'

const syncing = ref(false)
const result = ref(null)
const error = ref('')

async function sync() {
  if (syncing.value) return
  syncing.value = true
  result.value = null
  error.value = ''
  try {
    result.value = await syncNcsUnits()
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    syncing.value = false
  }
}
</script>

<template>
  <div class="flex flex-col items-end gap-1">
    <BaseButton variant="secondary" data-action="ncs-sync" :loading="syncing" @click="sync">
      NCS 동기화
    </BaseButton>
    <p v-if="syncing" class="m-0 text-sm text-text-muted" data-role="ncs-sync-status" role="status">
      동기화하는 중…
    </p>
    <p v-else-if="error" class="m-0 text-sm text-danger" data-role="ncs-sync-status" role="alert">
      {{ error }}
    </p>
    <p
      v-else-if="result"
      class="m-0 text-sm text-text-muted"
      data-role="ncs-sync-status"
      role="status"
    >
      받은 {{ result.fetched }} · 새로 {{ result.created }} · 바뀜 {{ result.updated }} · 그대로
      {{ result.unchanged }}
    </p>
  </div>
</template>
