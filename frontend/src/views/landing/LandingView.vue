<script setup>
// SC-01 랜딩 (LP-1, NU-1d 시안 Q-Landing). 로그아웃 상태 전용(guestOnly, 로그인 상태면 가드가 대시보드로 보낸다), 셸 없이(bare) 전체 폭.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (AC1).
// 절 순서 (UX-9 왜이코드 길, UX-16 레트로 시안 landing-mockup-final): 히어로(장면 4개·기울어진 앱 화면) → 숫자 띠·이름(Why→Way→Code)
// → 네 정거장 노선 → 도구 → 공개 카드 → 다른 길 터널 → 입자 마무리. 샘플 두 절은 샘플 체험 화면(/samples, LandingSampleWay)에 있다.
// 화면 오른쪽에 직선 길과 정거장 이름표(LandingWayPath)가 스크롤을 따라 칠해진다.
// 서버를 부르는 공개 카드 절이 실패해도 다른 절은 그대로다.
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import SkipLink from '@/layouts/SkipLink.vue'
import LandingFooter from './LandingFooter.vue'
import LandingPopularConcepts from './LandingPopularConcepts.vue'
import LandingTopBar from './LandingTopBar.vue'
import LandingWayFinale from './LandingWayFinale.vue'
import LandingWayHero from './LandingWayHero.vue'
import LandingWayPath from './LandingWayPath.vue'
import LandingWayStations from './LandingWayStations.vue'
import LandingWayStory from './LandingWayStory.vue'
import LandingWayTools from './LandingWayTools.vue'
import LandingWayTunnel from './LandingWayTunnel.vue'

const route = useRoute()
const router = useRouter()
const still = computed(() => route.query.motion === 'off')
const root = ref(null)

// "샘플 분석 보기" (LP-1 AC3, UX-16): 샘플 절이 있는 샘플 체험 화면으로 간다. ?motion=off는 이어 간다
function showSample() {
  const query = still.value ? { motion: 'off' } : {}
  router.push({ path: '/samples', query, hash: '#sample' })
}

const container = 'mx-auto w-full max-w-[1280px] px-4 sm:px-8'
</script>

<template>
  <div
    ref="root"
    class="relative flex min-h-screen flex-col overflow-x-clip bg-bg text-text"
    data-view="landing"
  >
    <SkipLink />
    <LandingTopBar />
    <main id="main" tabindex="-1" class="relative flex flex-1 flex-col outline-none">
      <LandingWayHero :still="still" @show-sample="showSample" />
      <div data-way-stop><LandingWayStory :still="still" /></div>
      <div data-way-stop><LandingWayStations :still="still" /></div>

      <div data-way-stop><LandingWayTools :still="still" /></div>

      <div :class="[container, 'py-24']">
        <LandingPopularConcepts />
      </div>

      <div data-way-stop><LandingWayTunnel :still="still" /></div>
      <div data-way-stop><LandingWayFinale :still="still" @show-sample="showSample" /></div>
      <LandingWayPath :container="root" :still="still" />
    </main>
    <LandingFooter />
  </div>
</template>
