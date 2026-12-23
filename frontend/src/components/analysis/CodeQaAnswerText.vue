<script setup>
// 코드 Q&A 답 본문 (UX-17 AC36). 줄바꿈은 문단으로, `이름`은 코드 글씨로, ``` 울타리는 밤 색 코드 창으로 그린다. 다른 마크다운은 풀지 않는다.
// 본문의 [n]은 n번째 CODE 출처라 누르면 그 줄을 연다. 어떤 [n]이 출처 표시인지는 서버(QaAnswer.MARK)와 같은 규칙으로 본다:
// 식별자·]·) 바로 뒤의 [0]은 코드 인덱스라 글자 그대로 두고, 짝이 되는 출처가 없는 번호도 글자로 둔다
import { computed } from 'vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import { fenceLang, splitPostBlocks } from '@/components/community/postBlocks'
import { lineLabel } from '@/utils/interviewFormat'

const props = defineProps({
  text: { type: String, default: '' },
  /** CODE 출처 (답 본문 [1]이 첫째) */
  sources: { type: Array, default: () => [] },
})
const emit = defineEmits(['open-code'])

/** 백틱 밖의 글을 글자·출처 표시로 나눈다 */
function marks(text) {
  const parts = []
  let last = 0
  // 붙어 있는 [1][3]은 한 묶음으로 보고, 묶음 앞 글자로 출처 표시인지 정한다 (board[1][3]은 인덱스)
  for (const run of text.matchAll(/(?:\[\d{1,2}\])+/g)) {
    if (/[\w\])]/.test(text[run.index - 1] ?? '')) continue
    for (const mark of run[0].matchAll(/\[(\d+)\]/g)) {
      const source = props.sources[Number(mark[1]) - 1]
      if (!source) continue
      const at = run.index + mark.index
      parts.push({ type: 'text', text: text.slice(last, at) })
      parts.push({ type: 'source', text: mark[0], source })
      last = at + mark[0].length
    }
  }
  parts.push({ type: 'text', text: text.slice(last) })
  return parts.filter((part) => part.text)
}

function inline(paragraph) {
  return paragraph
    .split(/`([^`\n]+)`/)
    .flatMap((part, i) => (i % 2 ? [{ type: 'code', text: part }] : marks(part)))
}

const blocks = computed(() =>
  splitPostBlocks(props.text).flatMap((block) =>
    block.type === 'code'
      ? [block]
      : block.text
          .split(/\n\s*\n/)
          .filter((paragraph) => paragraph.trim())
          .map((paragraph) => ({ type: 'text', parts: inline(paragraph.trim()) })),
  ),
)

function sourceName(source) {
  return `근거 ${source.path}:${lineLabel(source)} 열기`
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4 text-base leading-[1.8]">
    <template v-for="(block, i) in blocks" :key="i">
      <CodeBlock
        v-if="block.type === 'code'"
        :code="block.code"
        :lang="fenceLang(block.lang)"
        :label="block.lang ?? ''"
      />
      <p v-else class="m-0 wrap-anywhere whitespace-pre-line">
        <template v-for="(part, k) in block.parts" :key="k"
          ><code v-if="part.type === 'code'" class="bg-surface-2 px-1 text-[0.92em]">{{
            part.text
          }}</code
          ><button
            v-else-if="part.type === 'source'"
            type="button"
            class="rounded-[0.4rem] px-0.5 font-num text-sm font-bold text-primary underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-primary"
            :aria-label="sourceName(part.source)"
            :title="`${part.source.path}:${lineLabel(part.source)}`"
            data-action="open-inline-citation"
            @click="emit('open-code', part.source)"
          >
            {{ part.text }}</button
          ><template v-else>{{ part.text }}</template></template
        >
      </p>
    </template>
  </div>
</template>
