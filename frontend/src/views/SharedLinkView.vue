<script setup>
// 비밀 링크 열기 (WP-1 AC19, P11·R3). 링크는 {origin}/shared#{토큰}이다. 조각(#)은 서버로 가지 않으므로 Caddy·BE 접근
// 로그와 Referer에 토큰이 남지 않는다. 조각에서 토큰을 읽어 이 탭의 sessionStorage에 두고 주소에서 조각을 지운 뒤,
// 토큰이 가리키는 분석 id를 받아 분석 화면으로 옮긴다. 그 분석의 GET에는 http 인터셉터가 X-Share-Token을 붙인다.
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { resolveShareLink } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import {
  clearPendingShareToken,
  pendingShareToken,
  savePendingShareToken,
  saveShareToken,
} from '@/api/shareToken'
import BaseButton from '@/components/common/BaseButton.vue'

const EXPIRED_MESSAGE = '링크가 만료되었거나 취소되었어요'

const route = useRoute()
const router = useRouter()

const error = ref('')

onMounted(async () => {
  const fromHash = route.hash ? decodeURIComponent(route.hash.slice(1)) : ''
  if (fromHash) {
    savePendingShareToken(fromHash)
    // 주소창·방문 기록에서 토큰을 지운다
    window.history.replaceState(window.history.state, '', route.path)
  }
  const token = fromHash || pendingShareToken()
  if (!token) {
    error.value = EXPIRED_MESSAGE
    return
  }
  try {
    const { analysisId } = await resolveShareLink(token)
    saveShareToken(analysisId, token)
    clearPendingShareToken()
    await router.replace(`/analyses/${analysisId}`)
  } catch (e) {
    clearPendingShareToken()
    error.value = errorCode(e) === 'ANALYSIS_404' ? EXPIRED_MESSAGE : errorMessage(e)
  }
})
</script>

<template>
  <section class="mx-auto grid max-w-md gap-4 py-12 text-center" aria-live="polite">
    <template v-if="error">
      <h1 class="text-xl font-bold">{{ error }}</h1>
      <p class="m-0 text-text-muted" data-message="shared-error">
        링크를 보낸 사람에게 새 링크를 받아 주세요.
      </p>
      <div>
        <BaseButton to="/" variant="secondary">홈으로</BaseButton>
      </div>
    </template>
    <p v-else class="m-0 text-text-muted" role="status">공유된 분석을 여는 중…</p>
  </section>
</template>
