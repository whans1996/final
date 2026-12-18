<script setup>
// 내 코드 근거 링크 (NU-3 AC4·AC5·AC6). "내 코드에서 확인 · 파일이름:a–b"를 누르면 분석 결과 파일 탭의 그 줄(형광펜)로 간다.
// 주소 규칙은 개념 등장 위치(ConceptAppearances)와 같다 (utils/codeLink). 전체 경로는 title로 둔다.
// evidence는 퀴즈 근거 { path, quote, fileId, startLine, endLine } 또는 개념·내 코드 위치 { fileId, filePath, startLine, endLine }이다.
// note를 주면(예: "개념이 나온 줄") 링크 앞에 어디서 온 줄인지 글로 적는다. 인용(quote)은 링크 아래 코드 글꼴로 5줄까지 보인다.
// 파일이 없거나 분석 ID가 없으면 링크를 그리지 않는다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { fileLinesLabel, fileLinesTarget } from '@/utils/codeLink'

/** 인용 최대 줄 수 (spec 3절: 원문 1~5줄) */
const MAX_QUOTE_LINES = 5

const props = defineProps({
  analysisId: { type: Number, default: null },
  evidence: { type: Object, required: true },
  /** 링크 앞 출처 글 (대체 위치일 때 "개념이 나온 줄") */
  note: { type: String, default: '' },
  label: { type: String, default: '내 코드에서 확인' },
  /** 링크의 data-action (오늘 복습 뒷면은 open-my-code) */
  action: { type: String, default: 'open-evidence' },
})

const path = computed(() => props.evidence.path ?? props.evidence.filePath ?? '')
const to = computed(() => fileLinesTarget(props.analysisId, props.evidence))
const where = computed(() =>
  fileLinesLabel(path.value, props.evidence.startLine, props.evidence.endLine),
)
const quote = computed(() => {
  const text = props.evidence.quote
  return text ? text.split('\n').slice(0, MAX_QUOTE_LINES).join('\n') : ''
})
</script>

<template>
  <div v-if="to" class="flex max-w-full min-w-0 flex-col gap-1">
    <p class="m-0 flex min-w-0 flex-wrap items-baseline gap-x-2 text-sm">
      <span v-if="note" class="text-text-muted" data-role="evidence-note">{{ note }}</span>
      <RouterLink
        :to="to"
        :title="path || undefined"
        class="inline-flex min-h-8 min-w-0 items-center font-semibold [overflow-wrap:anywhere]"
        :data-action="action"
        >{{ label }} ·&nbsp;<span class="font-mono">{{ where }}</span></RouterLink
      >
    </p>
    <pre
      v-if="quote"
      class="m-0 overflow-x-auto rounded-sm bg-code-bg px-3 py-2 font-mono text-sm whitespace-pre text-code-text"
      data-part="evidence-quote"
      >{{ quote }}</pre>
  </div>
</template>
