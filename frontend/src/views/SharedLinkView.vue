<script setup>
// 비밀 링크 열기 (WP-1 AC19, P11·R3). 링크는 {origin}/shared#{토큰}이다. 조각(#)은 서버로 가지 않으므로 Caddy·BE 접근
// 로그와 Referer에 토큰이 남지 않는다. 조각에서 토큰을 읽어 이 탭의 sessionStorage에 두고 주소에서 조각을 지운 뒤,
// 토큰이 가리키는 분석 id를 받아 분석 화면으로 옮긴다. 그 분석의 GET에는 http 인터셉터가 X-Share-Token을 붙인다.
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { resolveShareLink } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import {
  clearPendingShareToken,
  pendingShareToken,
  savePendingShareToken,
  saveShareToken,
} from '@/api/shareToken'
import BaseButton from '@/components/common/BaseButton.vue'

const EXPIRED_MESSAGE = '링크가 만료되었거나 취소되었어요'
// BE ShareTokens 형식: 32바이트를 base64url(패딩 없음)로 쓴 43자. 형식이 아니면 부르지 않는다
const TOKEN_FORMAT = /^[A-Za-z0-9_-]{43}$/

const route = useRoute()
const router = useRouter()

const error = ref('')
// 응답 전에 화면을 떠나면 늦은 응답으로 분석 화면에 끌고 가지 않는다 (PR② Codex 리뷰)
const latest = useLatestRequest()

onMounted(async () => {
  // vue-router가 조각을 이미 디코딩해 준다. base64url 토큰에는 인코딩할 글자가 없어 다시 디코딩하지 않는다
  const fromHash = route.hash ? route.hash.slice(1) : ''
  if (route.hash) {
    if (TOKEN_FORMAT.test(fromHash)) savePendingShareToken(fromHash)
    // 주소창·방문 기록뿐 아니라 router 상태(fullPath·다음 기록의 state.back)에서도 토큰을 지운다.
    // 같은 route라 이 화면은 다시 마운트되지 않는다
    await router.replace({ path: route.path, hash: '' })
  }
  const token = fromHash || pendingShareToken()
  if (!token || !TOKEN_FORMAT.test(token)) {
    clearPendingShareToken()
    error.value = EXPIRED_MESSAGE
    return
  }
  const req = latest.begin()
  try {
    const { analysisId } = await resolveShareLink(token)
    if (!req.isCurrent()) return
    saveShareToken(analysisId, token)
    clearPendingShareToken()
    await router.replace(`/analyses/${analysisId}`)
  } catch (e) {
    if (!req.isCurrent()) return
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
