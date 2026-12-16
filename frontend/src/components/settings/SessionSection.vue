<script setup>
// 설정 화면 "로그인 기기" 절 (WP-13b AC4, API는 WP-3 AC18). 서버가 이 기기를 포함한 모든 Refresh 토큰을 폐기하므로
// 성공하면 이 기기의 세션만 비우고 로그인 화면으로 간다. 실패하면 확인창 안에 오류를 보이고 로그인을 유지한다.
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { logoutAll } from '@/api/auth'
import { errorMessage } from '@/api/http'

const auth = useAuthStore()
const router = useRouter()

const open = ref(false)
const pending = ref(false)
const error = ref('')

function openDialog() {
  error.value = ''
  open.value = true
}

async function onConfirm() {
  if (pending.value) return
  error.value = ''
  pending.value = true
  try {
    await logoutAll()
  } catch (e) {
    error.value = errorMessage(e)
    pending.value = false
    return
  }
  pending.value = false
  open.value = false
  auth.clear()
  await router.push({ name: 'login' })
}
</script>

<template>
  <section
    class="flex scroll-mt-20 flex-col gap-[18px] rounded-md border border-border bg-surface px-5 py-6 shadow-1 sm:px-8 sm:py-7"
    data-section="sessions"
    aria-labelledby="settings-sessions-title"
  >
    <h2 id="settings-sessions-title" class="m-0 text-lg">로그인 기기</h2>
    <p class="m-0 text-sm text-text-muted">
      다른 곳에서 로그인한 채로 두었거나 비밀번호가 새었을까 걱정되면 모든 기기에서 로그아웃하세요.
      이 기기도 함께 로그아웃돼요.
    </p>
    <BaseButton variant="secondary" class="self-start" data-action="logout-all" @click="openDialog">
      모든 기기에서 로그아웃
    </BaseButton>

    <ConfirmDialog
      v-model:open="open"
      title="모든 기기에서 로그아웃할까요?"
      message="이 기기를 포함해 모든 기기에서 로그아웃해요. 다시 쓰려면 로그인해야 해요."
      confirm-label="모두 로그아웃"
      danger
      :loading="pending"
      @confirm="onConfirm"
    >
      <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="logout-all">
        {{ error }}
      </p>
    </ConfirmDialog>
  </section>
</template>
