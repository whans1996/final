<script setup>
// 면접 답 하나의 피드백 (시안: 등급·점수·막대·짚은 것·빠진 것)
import { computed } from 'vue'
import { gradeLabel } from '@/utils/interviewFormat'

const props = defineProps({
  answer: { type: Object, required: true },
  /** 이 답의 핵심 포인트. 피드백의 coveredPoints·missedPoints는 여기의 번호(1부터)다 */
  points: { type: Array, default: () => [] },
})
const pointText = (n) => props.points?.[n - 1] ?? `${n}번`
const clean = (value) => (value ?? '').replaceAll('`', '')
const feedback = computed(() => props.answer.feedback ?? {})
const rubric = computed(() => props.answer.rubric ?? null)
const VERDICTS = {
  SUPPORTED: ['근거 있음', '#FFD9C7'],
  NOT_FOUND: ['코드에서 못 찾음', '#EDF2F1'],
  CONTRADICTED: ['코드와 다를 수 있음', '#DCE4FF'],
}
const claims = computed(() =>
  (props.answer.claims ?? []).map((c) => {
    const [label, bg] = VERDICTS[c.verdict] ?? VERDICTS.NOT_FOUND
    const e = [c.evidence ?? []].flat()[0]
    const where = e?.path ? `${e.path.split('/').pop()}:${e.startLine}` : ''
    return { text: clean(c.claim ?? c.text), label, bg, note: where || clean(c.reason) }
  }),
)
const scores = computed(() =>
  [
    ['왜', rubric.value?.why],
    ['근거', rubric.value?.evidence],
    ['트레이드오프', rubric.value?.tradeoff],
    ['전달력', rubric.value?.delivery],
  ]
    .filter(([, n]) => n != null)
    .map(([t, n]) => ({ t, a: `5점 중 ${n}점`, n: Math.round(n) })),
)
</script>

<template>
  <div class="drop c" style="gap: 16px">
    <div class="r" style="gap: 10px; align-items: center">
      <strong
        class="g"
        style="font-size: clamp(26px, 2.4vw, 34px); font-weight: 900; letter-spacing: -0.04em"
        >{{ gradeLabel(feedback.grade) }}</strong
      >
      <strong v-if="rubric" style="font-size: 40px; line-height: 1; font-weight: 900"
        >{{ rubric.total }}점</strong
      >
    </div>
    <div class="c" style="gap: 10px">
      <div v-for="k in scores" :key="k.t" class="r" style="flex-wrap: nowrap">
        <strong style="width: 108px">{{ k.t }}</strong>
        <span class="g" style="display: flex; gap: 6px" role="img" :aria-label="k.a">
          <span
            v-for="n in 5"
            :key="n"
            :style="`flex:1;height:14px;border-radius:7px;background:${n <= k.n ? '#FF5C1A' : '#E4EBEA'}`"
          ></span>
        </span>
      </div>
    </div>
    <div>
      <h3>잘 말한 점 {{ feedback.coveredPoints?.length ?? 0 }}</h3>
      <ul v-if="feedback.coveredPoints?.length">
        <li v-for="n in feedback.coveredPoints" :key="n" class="s">{{ clean(pointText(n)) }}</li>
      </ul>
      <p v-else class="s">아직 없어요</p>
    </div>
    <div>
      <h3>빠진 점 {{ feedback.missedPoints?.length ?? 0 }}</h3>
      <ul v-if="feedback.missedPoints?.length">
        <li v-for="n in feedback.missedPoints" :key="n" class="s">{{ clean(pointText(n)) }}</li>
      </ul>
      <p v-else class="s">없어요</p>
    </div>
    <div v-if="claims.length" class="c" style="gap: 8px">
      <h3>말한 것과 코드</h3>
      <ul class="c" style="gap: 8px">
        <li v-for="(c, i) in claims" :key="i" class="r" style="gap: 8px">
          <span class="t" :style="`background:${c.bg}`">{{ c.label }}</span>
          <span class="g s" style="flex: 1 1 200px">{{ c.text }}</span>
          <span class="mono s mu">{{ c.note }}</span>
        </li>
      </ul>
    </div>
    <p class="s mu">AI 피드백은 틀릴 수 있어요. 근거 코드로 확인하세요.</p>
  </div>
</template>
