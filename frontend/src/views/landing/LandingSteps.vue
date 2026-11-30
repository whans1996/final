<script setup>
// 랜딩 학습 흐름 3단계 (LP-1 AC12). 375px에서는 세로로 쌓이고 640px 이상에서 세 칸이다.
import { BookOpenCheck, ListChecks, Upload } from 'lucide-vue-next'

const steps = [
  {
    icon: Upload,
    title: '코드 올리기',
    text: 'ZIP 파일이나 GitHub·GitLab 저장소 주소를 넣으면 주요 파일을 골라 분석해요.',
  },
  {
    icon: BookOpenCheck,
    title: '수준별 설명·개념 카드',
    text: '내 수준에 맞춘 설명과, 코드에 나온 개념을 카드로 정리해 줘요.',
  },
  {
    icon: ListChecks,
    title: '퀴즈·복습',
    text: '내 코드로 만든 퀴즈를 풀고, 틀린 개념은 복습 일정에 넣어요.',
  },
]
</script>

<template>
  <section class="flex flex-col gap-6" aria-labelledby="landing-steps-title">
    <h2 id="landing-steps-title" class="m-0">이렇게 내 지식으로 만들어요</h2>
    <ol class="m-0 grid list-none gap-4 p-0 sm:grid-cols-3" data-role="steps">
      <li
        v-for="(step, index) in steps"
        :key="step.title"
        data-reveal-item
        class="flex flex-col gap-3 rounded-md border border-border bg-surface p-5"
      >
        <span class="flex items-center gap-3">
          <span
            class="flex size-10 items-center justify-center rounded-md bg-primary-soft text-primary"
          >
            <component :is="step.icon" class="size-5" aria-hidden="true" />
          </span>
          <span class="text-sm font-semibold text-text-muted">{{ index + 1 }}단계</span>
        </span>
        <h3 class="m-0 text-lg">{{ step.title }}</h3>
        <p class="m-0 text-sm leading-relaxed text-text-muted">{{ step.text }}</p>
      </li>
    </ol>
  </section>
</template>
