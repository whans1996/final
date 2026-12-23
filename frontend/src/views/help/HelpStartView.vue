<script setup>
// UX-7 AC79 도움말 문서 "처음 시작하기". 공개 화면이고 API를 부르지 않는다.
// 문구는 코드와 대조해 쓴다: 학습 길 4단계는 utils/journeyNext.js JOURNEY_STEPS(읽기 → 정리하기 → 풀어 보기 → 말해 보기),
// 분석 요청은 /analyses/new(AnalysisRequestView), 다음 할 일은 대시보드 "이어서 하기" 카드(ContinueCard)와
// 분석 결과 여정 막대(components/analysis/room/JourneyRail.vue: 방 네 개 아래 "다음 할 일", 640px 이상 왼쪽·미만 위쪽) 한 곳에 있다
// (FR-1a AC4, #582. 예전 학습 길 4단계 막대 JourneyBar는 여정 막대로 바뀌어 지웠다).
import WayFeatureMap from '@/components/brand/WayFeatureMap.vue'
import HelpHead from './HelpHead.vue'
import MoreText from '@/components/common/MoreText.vue'
import { JOURNEY_STEPS } from '@/utils/journeyNext'
import { TAGLINE } from '@/utils/tagline'
import { useAuthStore } from '@/stores/auth'

// FR-1b (FR-1-ui 10절): 랜딩·첫 로그인 홈과 같은 기능 지도를 도움말에서도 다시 볼 수 있게 한다 (비회원은 샘플 체험으로)
const auth = useAuthStore()

// 단계 이름은 "다음 할 일"을 고르는 상수(JOURNEY_STEPS)를 쓰고 여기서는 설명만 붙인다
const STEP_BODY = {
  read: '코드 지도에서 파일이 어떻게 이어지는지 보고, 파일 해설을 내 수준에 맞춰 읽어요.',
  organize: '해설에 나온 개념을 개념 카드로 다시 보고, 내 말로 짧게 정리해요.',
  solve: '내 코드로 만든 퀴즈를 풀어요. 틀린 개념은 다음 날 복습 계획에 저절로 들어가요.',
  speak: '면접 질문에 내 프로젝트를 근거로 답해 보고 피드백을 받아요.',
}
const steps = JOURNEY_STEPS.map((step) => ({ ...step, body: STEP_BODY[step.key] }))

const WHAT_LEAD = `${TAGLINE}. AI가 써 준 코드를 "왜 이렇게 짰는지" 이해하도록 돕는 학습 도구예요.`
const WHAT_POINTS = [
  'ZIP이나 공개 GitHub 주소로 내 프로젝트를 분석해요',
  '해설·개념 카드·퀴즈로 읽고 확인해요',
  '면접 질문에 내 코드를 근거로 답해 봐요',
]

const SECTION = 'mb-5 flex break-inside-avoid flex-col gap-3 rounded-md bg-surface p-5 sm:p-8'
const TEXT = 'm-0 text-base leading-relaxed break-keep'
</script>

<template>
  <section class="flex flex-col pt-6 pb-8 sm:pt-7" data-help-doc="start">
    <HelpHead
      title="처음 시작하기"
      lead="왜이코드를 처음 쓰는 분을 위한 안내예요. 5분이면 다 읽어요."
    />

    <div class="mt-6">
      <WayFeatureMap :guest="!auth.isLoggedIn" />
      <!-- 넓으면 두 줄: 위에서 아래로 읽고 옆 줄로 넘어간다 -->
      <div class="mt-5 lg:columns-2 lg:gap-5">
        <section aria-labelledby="start-what" :class="SECTION">
          <h2 id="start-what" class="m-0 text-xl">왜이코드는 무엇인가요?</h2>
          <!-- UX-8 AC46: 첫 문장은 서비스 한 줄 문구(utils/tagline.js). AC45: 한 줄 + 점 3개, 나머지는 더 보기 -->
          <MoreText :lead="WHAT_LEAD" :points="WHAT_POINTS" class="text-base leading-relaxed">
            <p class="m-0">
              내 프로젝트를 분석하면 수준별 해설, 개념 카드, 퀴즈와 복습, 면접 연습으로 이어져서 내
              코드를 근거를 들어 설명할 수 있게 돼요.
            </p>
          </MoreText>
        </section>

        <section aria-labelledby="start-path" :class="SECTION">
          <h2 id="start-path" class="m-0 text-xl">학습 길 4단계</h2>
          <p :class="TEXT">
            분석 하나마다 아래 순서로 공부해요. 분석 결과 화면 여정 막대의 "다음 할 일"이 지금
            단계에서 할 일을 알려 줘요.
          </p>
          <ol class="m-0 flex list-none flex-col ps-0" data-role="journey-steps">
            <li
              v-for="(step, i) in steps"
              :key="step.key"
              :data-step="step.key"
              class="flex gap-4 border-t border-border py-3.5 first:border-t-0"
            >
              <span class="font-num text-lg font-bold text-primary" aria-hidden="true">{{
                i + 1
              }}</span>
              <span class="flex flex-col gap-1">
                <b class="text-base font-semibold">{{ step.label }}</b>
                <span class="text-base leading-relaxed text-text-muted">{{ step.body }}</span>
              </span>
            </li>
          </ol>
        </section>

        <section aria-labelledby="start-request" :class="SECTION">
          <h2 id="start-request" class="m-0 text-xl">분석을 요청하는 법</h2>
          <ol class="m-0 flex flex-col gap-2 text-base leading-relaxed">
            <li>
              <RouterLink to="/analyses/new" data-action="go-request">분석 요청</RouterLink> 화면을
              열어요 (로그인이 필요해요).
            </li>
            <li>공개 저장소 주소를 붙여 넣거나 ZIP 파일을 올려요.</li>
            <li>설명 수준(입문·주니어·숙련)을 고르고 분석을 시작해요.</li>
            <li>
              보통 몇 분이면 끝나요. 화면을 떠나도 분석은 계속되고 내 프로젝트 목록에서 열어요.
            </li>
          </ol>
          <p :class="TEXT">
            먼저 둘러보고 싶다면 <RouterLink to="/samples">샘플 분석</RouterLink>을 열어 보세요.
          </p>
        </section>

        <section aria-labelledby="start-now" :class="SECTION" data-role="where-now">
          <h2 id="start-now" class="m-0 text-xl">"지금 할 일"은 어디 있나요?</h2>
          <ul class="m-0 flex flex-col gap-2 text-base leading-relaxed">
            <li>
              <RouterLink to="/dashboard">대시보드</RouterLink>의 "이어서 하기" 카드 주 버튼이 지금
              할 일이에요.
            </li>
            <li>
              분석 결과 화면에서는 여정 막대(한눈에 → 지도 → 배우기 → 말하기, 넓은 화면은 왼쪽·좁은
              화면은 위)의 "다음 할 일" 하나만 누르면 돼요.
            </li>
          </ul>
          <p :class="TEXT">
            코드 지도가 낯설면 <RouterLink to="/help/map">코드 지도 읽는 법</RouterLink>을, 모르는
            말이 나오면 <RouterLink to="/help/glossary">용어 사전</RouterLink>을 보세요.
          </p>
        </section>
      </div>
    </div>
  </section>
</template>
