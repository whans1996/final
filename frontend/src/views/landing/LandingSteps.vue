<script setup>
// 랜딩 학습 흐름 (LP-1 AC12, NU-1d 시안 Q-Landing "학습 흐름", UX-8 AC47). 한 줄의 길 위에 5단계
// (분석 → 흐름 따라 읽기 → 확인 → 내 말로 설명 → 면접)를 놓고, 단계마다 한 줄 설명과 작은 예시를 붙인다.
// 위쪽 길 선은 스크롤 펴짐 --p(LandingView가 [data-unfold]에 넣는다)만큼 왼→오로 칠해진다.
// 640px 미만은 한 줄, 640~1023은 2열, 1024 이상 5열. 확인 예시는 색만이 아니라 ○·／ 모양과 (정답)·(오답) 글자로 구분한다.
const steps = [
  { title: '분석', text: 'GitHub 주소나 ZIP을 넣으면 핵심 기능 흐름 3~5개를 골라요.' },
  { title: '흐름 따라 읽기', text: '요청이 지나가는 코드를 순서대로, 내 수준에 맞게 읽어요.' },
  { title: '확인', text: '확인 문제 3개를 풀고, 틀리면 그 단계로 돌아가요.' },
  { title: '내 말로 설명', text: '흐름을 내 말로 쓰면 코드 근거로 고쳐 줘요.' },
  { title: '면접', text: '그 흐름의 면접 질문에 코드 줄을 근거로 답해요.' },
]
const pill =
  'inline-flex min-h-7 items-center rounded-full border-[1.5px] px-3 text-sm font-bold whitespace-nowrap'
</script>

<template>
  <section class="flex flex-col gap-11" aria-labelledby="landing-steps-title">
    <div class="flex max-w-[820px] flex-col gap-3">
      <p class="m-0 font-num text-sm font-bold tracking-wide text-evidence">학습 흐름</p>
      <h2 id="landing-steps-title" class="m-0 text-2xl font-black tracking-[-0.02em] break-keep">
        흐름 하나씩, 읽고 → 확인하고 → 내 말로 → 면접까지
      </h2>
      <p class="m-0 max-w-[40em] text-lg break-keep text-text-muted">
        ZIP 파일이나 공개 GitHub 주소 하나로 시작해요.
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
      <ol data-role="steps" class="m-0 grid list-none gap-5 p-0 sm:grid-cols-2 lg:grid-cols-5">
        <li
          v-for="(step, index) in steps"
          :key="step.title"
          class="relative flex flex-col gap-3 rounded-md border-[1.5px] border-border bg-surface p-5"
        >
          <span
            aria-hidden="true"
            class="flex size-11 items-center justify-center rounded-full border-[3px] border-evidence bg-bg font-num text-lg font-bold text-evidence lg:absolute lg:-top-16 lg:left-0"
            >{{ index + 1 }}</span
          >
          <h3 class="m-0 text-lg font-bold tracking-[-0.01em]">
            <span class="sr-only">{{ index + 1 }}단계 </span>{{ step.title }}
          </h3>
          <p data-role="step-text" class="m-0 leading-relaxed break-keep text-text-muted">
            {{ step.text }}
          </p>
          <div
            class="mt-auto flex flex-col gap-2 rounded-sm bg-surface-2 p-3.5 text-sm leading-relaxed"
          >
            <template v-if="index === 0">
              <span class="font-mono text-xs">POST /api/studies/{id}/join</span>
              <span>“스터디 참여 신청” 흐름</span>
            </template>
            <template v-else-if="index === 1">
              <div class="flex flex-wrap items-center gap-1.5">
                <span :class="[pill, 'border-border-input bg-surface text-text-muted']">입문</span>
                <span :class="[pill, 'border-evidence border-b-[3px] bg-surface text-text']"
                  >주니어</span
                >
              </div>
              <span>“모집자는 참여 신청을 할 수 없게 막아요.”</span>
            </template>
            <template v-else-if="index === 2">
              <span>다음에 실행되는 곳은?</span>
              <span class="flex items-center gap-2">
                <span aria-hidden="true" class="font-bold text-ok">○</span>StudyService.join
                <span class="sr-only">(정답)</span>
              </span>
              <span class="flex items-center gap-2">
                <span aria-hidden="true" class="font-bold text-pen">／</span>StudyMapper.xml
                <span class="sr-only">(오답)</span>
              </span>
            </template>
            <template v-else-if="index === 3">
              <span>“서비스가 저장소에서 먼저 신청 기록을 찾아요.”</span>
              <span class="flex flex-wrap items-center gap-1.5">
                <span :class="[pill, 'border-evidence bg-surface text-xs text-evidence']"
                  >■ 코드로 확인</span
                >
                <span class="font-mono text-xs">StudyService L64</span>
              </span>
            </template>
            <p v-else class="m-0">
              “중복 신청은
              <mark class="rounded-sm bg-highlight px-1 text-on-highlight"
                >StudyService 64번째 줄</mark
              >에서 막았어요.”
            </p>
          </div>
        </li>
      </ol>
    </div>
  </section>
</template>
