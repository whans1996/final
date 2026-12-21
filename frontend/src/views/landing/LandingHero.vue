<script setup>
// 랜딩 히어로 (LP-1 AC3, WP-12b AC1, NU-1d AC-D1·AC-D3 시안 Q-Landing). 1024px 이상은 왼쪽 글 + 오른쪽 무대(LandingHeroStage:
// "?"가 길이 되어 층 지도를 지난다), 그 아래는 글 → 무대 한 칸. 샘플 코드 지도 투어는 히어로 아래 절(#sample)로 옮겼다 (spec 1.1절 4).
// 글: 눈썹 한 줄·한 줄 가치 제안(h1)·보조 문구·주 버튼(가입 → 분석 요청)·보조 버튼(샘플 절로 이동).
// NU-3 AC22: 학습 흐름 점 목록 한 줄은 뺐다(흐름은 LandingSteps 정거장 4개 한 번만, A6). 로그인 안내도 뺐다(윗막대 로그인만, C9).
// 1366×768에서 제목과 가입 버튼이 스크롤 없이 보여야 한다 (AC-D3): 윗막대 72px + 위 여백이 작고, 글 칸이 무대 높이에 맞춰 가운데다.
// 보조 버튼의 스크롤·포커스는 샘플 절을 가진 LandingView가 한다 (show-sample 이벤트).
// 제목 핵심 구절은 처음부터 형광펜이 칠해져 있다. box-decoration-clone으로 줄마다 칠해진다.
// UX-8 AC46: 제목은 서비스 한 줄 문구(utils/tagline.js)라 탭 제목·OG·README·도움말과 같다.
import { ref } from 'vue'
import { ArrowDown } from 'lucide-vue-next'
import { fetchSignupOptions } from '@/api/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import { TAGLINE_LEAD, TAGLINE_MARK_LINES } from '@/utils/tagline'
import LandingHeroStage from './LandingHeroStage.vue'
import { INVITE_NOTE, SIGNUP_TO } from './links'

defineProps({
  // ?motion=off (ui-check·PR 스크린샷): 무대를 끝 상태로 멈춘다
  still: { type: Boolean, default: false },
})
const emit = defineEmits(['show-sample'])

// AU-1 AC64: 서버가 초대 코드를 요구할 때만 "무료로 시작하기" 아래에 초대제 안내를 보인다 (불러오지 못하면 숨김)
const inviteRequired = ref(false)
Promise.resolve()
  .then(() => fetchSignupOptions())
  .then((options) => (inviteRequired.value = options?.inviteRequired !== false))
  .catch(() => (inviteRequired.value = false))
</script>

<template>
  <section class="flex flex-col gap-4 pt-6 pb-4 lg:pt-4" aria-labelledby="landing-title">
    <div
      data-role="hero-grid"
      class="grid items-center gap-8 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)] lg:gap-6"
    >
      <div data-role="hero-copy" class="relative z-10 flex min-w-0 flex-col items-start gap-6">
        <p
          data-role="hero-eye"
          class="m-0 inline-flex items-center gap-2.5 font-bold text-evidence"
        >
          <span
            aria-hidden="true"
            class="inline-flex size-7 items-center justify-center rounded-full border-2 border-evidence font-num text-base leading-none"
            >?</span
          >
          “왜 이 코드?”에 근거로 답해요
        </p>
        <h1
          id="landing-title"
          class="m-0 text-hero leading-[1.2] font-black tracking-[-0.03em] break-keep"
        >
          <!-- NU-2 AC8·UX-8 AC46: 1024 이상은 "AI가 만든 내 프로젝트, / 면접에서 설명할 / 수 있게" 세 줄 (좁으면 자연 줄바꿈).
               형광펜 띠는 줄 높이 전체가 아니라 글자 아래쪽(58% 위치, 1.04em)만 칠해 윗줄 글자를 가리지 않는다 (J3) -->
          {{ TAGLINE_LEAD }} <br class="hidden lg:block" />
          <span
            data-highlight
            class="box-decoration-clone bg-linear-to-r from-highlight to-highlight bg-size-[100%_1.04em] bg-position-[0_58%] bg-no-repeat px-1 text-on-highlight"
            >{{ TAGLINE_MARK_LINES[0] }} <br class="hidden lg:block" />{{
              TAGLINE_MARK_LINES[1]
            }}</span
          >
        </h1>
        <p class="m-0 max-w-[30em] text-lg leading-relaxed break-keep text-text-muted">
          <b class="font-bold text-text">핵심 흐름을 따라 읽고 → 확인하고 → 내 말로 설명</b>해서 내
          프로젝트를 근거를 들어 말할 수 있게 돼요.
        </p>
        <div class="flex w-full flex-col gap-3 sm:w-auto sm:flex-row">
          <BaseButton :to="SIGNUP_TO" data-action="hero-signup">무료로 시작하기</BaseButton>
          <BaseButton variant="secondary" data-action="show-sample" @click="emit('show-sample')">
            샘플 분석 보기
            <ArrowDown class="size-4" aria-hidden="true" />
          </BaseButton>
        </div>
        <p
          v-if="inviteRequired"
          class="m-0 -mt-3 text-sm break-keep text-text-muted"
          data-role="invite-note"
        >
          {{ INVITE_NOTE }}
        </p>
      </div>
      <LandingHeroStage :still="still" />
    </div>
    <p
      data-role="hero-cue"
      class="m-0 flex items-center justify-center gap-2 text-sm text-text-muted"
    >
      <ArrowDown class="size-4 text-evidence" aria-hidden="true" />
      아래에서 샘플 분석을 파일 순서대로 따라가 봐요
    </p>
  </section>
</template>
