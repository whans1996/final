<script setup>
// 비밀 링크 열기 (WP-1 AC19, P11·R3). 링크는 {origin}/shared#{토큰}이다. 조각(#)은 서버로 가지 않으므로 Caddy·BE 접근
// 로그와 Referer에 토큰이 남지 않는다. 조각에서 토큰을 읽어 이 탭의 sessionStorage에 두고 주소에서 조각을 지운 뒤,
// 토큰이 가리키는 분석 id를 받아 분석 화면으로 옮긴다. 그 분석의 GET에는 http 인터셉터가 X-Share-Token을 붙인다.
// UX-18 시안 shared: 여는 동안 캐릭터가 두리번거리고, 닫힌 링크면 고개를 숙인다. 그림은 장식이고 읽을 글은 문장이다.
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
import WayBuddy from '@/components/way/WayBuddy.vue'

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
  <section
    class="mx-auto flex min-h-[60dvh] max-w-lg flex-col items-center justify-center gap-5 py-14 text-center"
    aria-live="polite"
  >
    <template v-if="error">
      <WayBuddy :size="190" pose="droop" mood="sad" data-role="shared-broken" />
      <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.03em]">
        {{ error === EXPIRED_MESSAGE ? '이 길은 닫혔어요' : '링크를 열지 못했어요' }}
      </h1>
      <p class="m-0 text-base break-keep">
        <span data-field="shared-reason">{{ error }}</span><br />
        <span data-message="shared-error">링크를 보낸 사람에게 새 링크를 받아 주세요.</span>
      </p>
      <BaseButton to="/" class="min-h-14 px-7 text-lg">처음으로</BaseButton>
    </template>
    <template v-else>
      <WayBuddy :size="190" mood="curious" data-role="shared-opening" />
      <p class="m-0 text-xl font-black" role="status">공유된 분석을 여는 중…</p>
    </template>
  </section>
</template>
