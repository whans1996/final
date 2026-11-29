<script setup>
// 개념 카드 본문 (F-10 AC9·AC14). renderMarkdown의 블록 배열을 텍스트 보간·h()로 그린다. v-html을 쓰지 않는다.
import { computed, h } from 'vue'
import { renderMarkdown } from './markdown'

const props = defineProps({
  /** Markdown 원문 */
  source: { type: String, default: '' },
})

const blocks = computed(() => renderMarkdown(props.source))

// 요소별 스타일은 렌더러가 붙이는 Tailwind 클래스로 둔다 (CD-1a, scoped 스타일 없음)
const INLINE_CODE = 'rounded-sm bg-code-bg px-1 text-sm text-code-text'

function renderToken(token) {
  if (token.type === 'code') return h('code', { class: INLINE_CODE }, token.text)
  if (token.type === 'strong') return h('strong', token.children.map(renderToken))
  return token.text
}

/** 인라인 토큰(text·code·strong) 묶음. 문자열 자식은 텍스트 노드가 되어 HTML로 해석되지 않는다. */
const Inline = (inlineProps) => inlineProps.tokens.map(renderToken)
Inline.props = ['tokens']
</script>

<template>
  <div class="leading-relaxed [overflow-wrap:anywhere] *:first:mt-0">
    <template v-for="(block, index) in blocks" :key="index">
      <h3 v-if="block.type === 'h3'" class="mt-6 mb-2 text-lg">
        <Inline :tokens="block.inline" />
      </h3>
      <h4 v-else-if="block.type === 'h4'" class="mt-4 mb-2 text-base">
        <Inline :tokens="block.inline" />
      </h4>
      <pre
        v-else-if="block.type === 'pre'"
        class="my-3 overflow-x-auto rounded-sm border border-border bg-code-bg p-3 text-sm text-code-text"
      ><code>{{ block.code }}</code></pre>
      <ul v-else-if="block.type === 'ul'" class="my-2 ps-6">
        <li v-for="(item, itemIndex) in block.items" :key="itemIndex">
          <Inline :tokens="item.inline" />
          <ul v-if="item.children.length" class="my-2 ps-6">
            <li v-for="(child, childIndex) in item.children" :key="childIndex">
              <Inline :tokens="child.inline" />
            </li>
          </ul>
        </li>
      </ul>
      <p v-else class="my-2 whitespace-pre-line"><Inline :tokens="block.inline" /></p>
    </template>
  </div>
</template>
