<script setup>
// 랜딩 학습 흐름 (LP-1 AC12, NU-1d 시안 Q-Landing "학습 흐름"). 한 줄의 길 위에 4단계(수준별 설명 → 개념 카드 → 퀴즈·복습 → 면접에서 말하기)를
// 놓고, 단계마다 작은 예시를 붙인다. 위쪽 길 선은 스크롤 펴짐 --p(LandingView가 [data-unfold]에 넣는다)만큼 왼→오로 칠해진다.
// 640px 미만은 한 줄, 640~1023은 2열, 1024 이상 4열. 퀴즈 예시는 색만이 아니라 ○·／ 모양과 (정답)·(오답) 글자로 구분한다.
const steps = [
  {
    title: '수준별 설명',
    text: '같은 파일을 입문·주니어·숙련 세 수준으로 다시 설명해요. 모르는 말이 나오면 한 단계 내려 보세요.',
  },
  {
    title: '개념 카드',
    text: '코드에 나온 개념을 카드로 모아요. 카드마다 그 개념이 나온 코드 줄이 이어져 있어요.',
  },
  {
    title: '퀴즈·복습',
    text: '내 코드로 만든 퀴즈를 풀고, 틀린 개념은 복습 일정에 넣어 다시 만나요.',
  },
  {
    title: '면접에서 말하기',
    text: '면접 준비 탭에서 예상 질문에 내 코드 줄을 근거로 답하는 연습을 해요.',
  },
]
const pill =
  'inline-flex min-h-7 items-center rounded-full border-[1.5px] px-3 text-sm font-bold whitespace-nowrap'
</script>

<template>
  <section class="flex flex-col gap-11" aria-labelledby="landing-steps-title">
    <div class="flex max-w-[820px] flex-col gap-3">
      <p class="m-0 font-num text-sm font-bold tracking-wide text-evidence">학습 흐름</p>
      <h2 id="landing-steps-title" class="m-0 text-2xl font-black tracking-[-0.02em] break-keep">
        한 줄의 길로, 읽고 → 정리하고 → 풀고 → 말해요
      </h2>
      <p class="m-0 max-w-[40em] text-lg break-keep text-text-muted">
        ZIP 파일이나 공개 GitHub 주소를 넣으면 주요 파일을 골라 분석해요. 그다음은 이 네 단계를
        따라가면 돼요.
      </p>
    </div>
    <div data-unfold class="relative lg:pt-16">
      <div
        aria-hidden="true"
        class="absolute top-5 right-5 left-5 hidden h-[3px] overflow-hidden rounded-full bg-border-input lg:block"
      >
        <i
          class="absolute inset-0 origin-left bg-evidence"
          :style="{ transform: 'scaleX(var(--p, 1))' }"
        />
      </div>
      <ol data-role="steps" class="m-0 grid list-none gap-5 p-0 sm:grid-cols-2 lg:grid-cols-4">
        <li
          v-for="(step, index) in steps"
          :key="step.title"
          class="relative flex flex-col gap-3 rounded-md border-[1.5px] border-border bg-surface p-5 sm:p-6"
        >
          <span
            aria-hidden="true"
            class="flex size-11 items-center justify-center rounded-full border-[3px] border-evidence bg-bg font-num text-lg font-bold text-evidence lg:absolute lg:-top-16 lg:left-0"
            >{{ index + 1 }}</span
          >
          <h3 class="m-0 text-lg font-bold tracking-[-0.01em]">
            <span class="sr-only">{{ index + 1 }}단계 </span>{{ step.title }}
          </h3>
          <p class="m-0 leading-relaxed break-keep text-text-muted">{{ step.text }}</p>
          <div
            class="mt-auto flex flex-col gap-2 rounded-sm bg-surface-2 p-3.5 text-sm leading-relaxed"
          >
            <template v-if="index === 0">
              <div class="flex flex-wrap items-center gap-1.5">
                <span :class="[pill, 'border-border-input bg-surface text-text-muted']">입문</span>
                <span
                  :class="[
                    pill,
                    'border-evidence bg-surface text-text shadow-[inset_0_-3px_0_var(--color-evidence)]',
                  ]"
                  >주니어</span
                >
                <span :class="[pill, 'border-border-input bg-surface text-text-muted']">숙련</span>
              </div>
              <span>“모집자는 참여 신청을 할 수 없게 막아요.”</span>
            </template>
            <template v-else-if="index === 1">
              <b class="font-bold">#{}와 ${}의 차이</b>
              <div class="flex flex-wrap items-center gap-1.5">
                <span :class="[pill, 'border-evidence bg-surface text-xs text-evidence']"
                  >■ 코드로 확인</span
                >
                <span class="font-mono text-xs">CityMapper.xml L24</span>
              </div>
            </template>
            <template v-else-if="index === 2">
              <span>#{id}를 쓰는 이유는?</span>
              <span class="flex items-center gap-2">
                <span aria-hidden="true" class="font-bold text-ok">○</span>값을 파라미터로 묶어서
                <span class="sr-only">(정답)</span>
              </span>
              <span class="flex items-center gap-2">
                <span aria-hidden="true" class="font-bold text-pen">／</span>쿼리가 더 빨라서
                <span class="sr-only">(오답)</span>
              </span>
            </template>
            <p v-else class="m-0">
              “중복 신청은
              <mark class="rounded-[4px] bg-highlight px-1 text-on-highlight"
                >StudyService 64번째 줄</mark
              >에서 저장소를 먼저 확인해서 막았어요.”
            </p>
          </div>
        </li>
      </ol>
    </div>
  </section>
</template>
