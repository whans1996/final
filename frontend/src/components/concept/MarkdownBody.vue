<script setup>
// 개념 카드 본문 (F-10 AC9·AC14). renderMarkdown의 블록 배열을 텍스트 보간·h()로 그린다. v-html을 쓰지 않는다.
import { computed } from 'vue'
import { renderMarkdown } from './markdown'
import { renderInlineToken } from './InlineMarkdown'

const props = defineProps({
  /** Markdown 원문 */
  source: { type: String, default: '' },
})

const blocks = computed(() => renderMarkdown(props.source))

// 요소별 스타일은 렌더러가 붙이는 Tailwind 클래스로 둔다 (CD-1a, scoped 스타일 없음). 인라인 코드 클래스는 InlineMarkdown.js와 같이 쓴다

/** 인라인 토큰(text·code·strong) 묶음. 문자열 자식은 텍스트 노드가 되어 HTML로 해석되지 않는다. */
const Inline = (inlineProps) => inlineProps.tokens.map(renderInlineToken)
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
        class="my-3 overflow-x-auto rounded-sm bg-night p-4 text-sm text-night-text"
      ><code>{{ block.code }}</code></pre>
      <component
        :is="block.type"
        v-else-if="block.type === 'ul' || block.type === 'ol'"
        class="my-2 ps-6"
      >
        <li v-for="(item, itemIndex) in block.items" :key="itemIndex">
          <Inline :tokens="item.inline" />
          <ul v-if="item.children.length" class="my-2 ps-6">
            <li v-for="(child, childIndex) in item.children" :key="childIndex">
              <Inline :tokens="child.inline" />
            </li>
          </ul>
        </li>
      </component>
      <p v-else class="my-2 whitespace-pre-line"><Inline :tokens="block.inline" /></p>
    </template>
  </div>
</template>
