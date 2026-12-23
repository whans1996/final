<script setup>
// 게시글 본문 (WP-13b J1 AC13·AC14 미리보기). ``` 울타리만 코드 상자로, 나머지는 줄바꿈을 살린 평문으로 그린다.
// 모두 텍스트 보간이라 HTML로 해석하지 않는다 (v-html 금지).
import { computed } from 'vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import { fenceLang, splitPostBlocks } from '@/components/community/postBlocks'

const props = defineProps({
  content: { type: String, required: true },
})

const blocks = computed(() => splitPostBlocks(props.content))
</script>

<template>
  <div class="flex flex-col gap-4">
    <template v-for="(block, i) in blocks" :key="i">
      <p v-if="block.type === 'text'" class="m-0 whitespace-pre-wrap" data-block="text">
        {{ block.text }}
      </p>
      <CodeBlock
        v-else
        :code="block.code"
        :lang="fenceLang(block.lang)"
        :label="block.lang ?? ''"
        data-block="code"
      />
    </template>
  </div>
</template>
