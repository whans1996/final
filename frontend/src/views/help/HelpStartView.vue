<script setup>
// UX-7 AC79 도움말 문서 "처음 시작하기". 공개 화면이고 API를 부르지 않는다.
// 문구는 코드와 대조해 쓴다: 흐름 하나의 4단계는 화면 탭과 같은 이름(flowStages.js FLOW_STAGES),
// 분석 요청은 /analyses/new(AnalysisRequestView), 다음 할 일은 대시보드 "이어서 하기" 카드(ContinueCard)와
// 분석 결과 화면 위쪽의 주황 버튼(components/analysis/room/JourneyRail.vue)에 있다 (UX-17).
import WayFeatureMap from '@/components/brand/WayFeatureMap.vue'
import HelpHead from './HelpHead.vue'
import MoreText from '@/components/common/MoreText.vue'
import { FLOW_STAGES } from '@/components/analysis/flow/flowStages'
import { TAGLINE } from '@/utils/tagline'
import { useAuthStore } from '@/stores/auth'

// FR-1b (FR-1-ui 10절): 랜딩·첫 로그인 홈과 같은 기능 지도를 도움말에서도 다시 볼 수 있게 한다 (비회원은 샘플 체험으로)
const auth = useAuthStore()

// 단계 이름은 흐름 화면 탭과 같은 상수를 쓰고 여기서는 설명만 붙인다
const STEP_BODY = {
  read: '요청이 화면에서 DB까지 지나는 코드를 한 줄씩 따라가요. "왜?"를 누르면 이렇게 짠 까닭이 나와요.',
  check: '방금 읽은 코드로 만든 문제를 풀어요. 틀린 문제는 복습에 다시 나와요.',
  explain: '흐름을 내 말로 쓰거나 말하면 AI가 맞은 곳과 빠진 곳을 짚어 줘요.',
  interview: '내 코드로 만든 면접 질문에 글이나 음성으로 답하고 피드백을 받아요.',
}
const steps = FLOW_STAGES.map((step) => ({ ...step, body: STEP_BODY[step.key] }))

const WHAT_LEAD = `${TAGLINE}. AI가 써 준 코드를 "왜 이렇게 짰는지" 이해하도록 돕는 학습 도구예요.`
const WHAT_POINTS = [
  'ZIP이나 공개 GitHub 주소로 내 프로젝트를 분석해요',
  '해설·개념 카드·퀴즈로 읽고 확인해요',
  '면접 질문에 내 코드를 근거로 답해 봐요',
]

const SECTION = 'flex flex-col gap-3 border-t-2 border-border py-7'
const TEXT = 'm-0 text-base leading-relaxed break-keep'
</script>

<template>
  <section
    class="mx-auto flex w-full max-w-[52rem] flex-col gap-6 pt-6 pb-10 sm:pt-8"
    data-help-doc="start"
  >
    <HelpHead
      title="처음 시작하기"
      lead="왜이코드를 처음 쓰는 분을 위한 안내예요. 5분이면 다 읽어요."
    />

    <div>
      <WayFeatureMap :guest="!auth.isLoggedIn" title="왜?에 답할 때마다 길이 이어져요" />
      <div class="mt-8">
        <section aria-labelledby="start-what" :class="SECTION">
          <h2 id="start-what" class="m-0 text-lg font-bold">왜이코드는 무엇인가요?</h2>
          <!-- UX-8 AC46: 첫 문장은 서비스 한 줄 문구(utils/tagline.js). AC45: 한 줄 + 점 3개, 나머지는 더 보기 -->
          <MoreText :lead="WHAT_LEAD" :points="WHAT_POINTS" class="text-base leading-relaxed">
            <p class="m-0">
              내 프로젝트를 분석하면 수준별 해설, 개념 카드, 퀴즈와 복습, 면접 연습으로 이어져서 내
              코드를 근거를 들어 설명할 수 있게 돼요.
            </p>
          </MoreText>
        </section>

        <section aria-labelledby="start-path" :class="SECTION">
          <h2 id="start-path" class="m-0 text-lg font-bold">흐름 하나를 배우는 4단계</h2>
          <p :class="TEXT">
            로그인, 글 등록처럼 기능 하나가 흐름 하나예요. 흐름마다 아래 순서로 배우고, 지금 단계는
            화면 위쪽 탭에 진하게 보여요.
          </p>
          <ol class="m-0 flex list-none flex-col ps-0" data-role="journey-steps">
            <li
              v-for="(step, i) in steps"
              :key="step.key"
              :data-step="step.key"
              class="flex gap-4 border-t border-border py-4 first:border-t-0"
            >
              <span class="font-num text-xl font-bold text-primary" aria-hidden="true">{{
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
          <h2 id="start-request" class="m-0 text-lg font-bold">분석을 요청하는 법</h2>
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
          <h2 id="start-now" class="m-0 text-lg font-bold">"지금 할 일"은 어디 있나요?</h2>
          <ul class="m-0 flex flex-col gap-2 text-base leading-relaxed">
            <li>
              <RouterLink to="/dashboard">내 길</RouterLink>의 "이어서 하기" 카드 주 버튼이 지금 할
              일이에요.
            </li>
            <li>
              분석 결과 화면에서는 위쪽의 주황 버튼이 다음 할 일이에요. 그 옆 탭(한눈에 · 지도 ·
              배우기 · 말하기)으로 자유롭게 옮겨 다닐 수도 있어요.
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
