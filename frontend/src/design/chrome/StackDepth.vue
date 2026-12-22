<script setup>
// 스택마다 어디까지 읽었는지 (AS-1 AC1)
import { computed } from 'vue'

const DEPTHS = {
  FLOW: ['흐름까지', '#FFD9C7', (n) => `요청이 지나가는 파일 ${n}개를 이어서 따라갔어요`],
  ROUTE: ['라우트까지', '#DCE4FF', (n) => `파일 ${n}개에서 API 주소를 찾았어요`],
  STRUCTURE: ['구조만', '#EDF2F1', () => '파일은 읽었지만 요청 흐름은 잇지 못했어요'],
  NOT_READ: ['읽지 않음', '#DFE8E7', () => '아직 지원하지 않아요'],
}

const props = defineProps({
  /** [{ name, files, reached, depth }] */
  rows: { type: Array, default: () => [] },
})

const list = computed(() =>
  props.rows
    .filter((s) => DEPTHS[s.depth])
    .map((s) => {
      const [label, bg, note] = DEPTHS[s.depth]
      return { ...s, label, bg, note: note(s.reached) }
    }),
)
</script>

<template>
  <section v-if="list.length" class="w c" style="gap: 10px" data-testid="stack-depth">
    <h2>어디까지 읽었나요</h2>
    <ul>
      <li
        v-for="s in list"
        :key="s.name"
        class="li"
        style="flex-wrap: wrap; min-height: 56px; gap: 6px 12px"
        :data-stack-depth="s.depth"
      >
        <strong>{{ s.name }}</strong>
        <span class="s mu">파일 {{ s.files }}개</span>
        <span class="t" :style="`background:${s.bg}`">{{ s.label }}</span>
        <span class="s mu" style="flex: 1 1 100%">{{ s.note }}</span>
      </li>
    </ul>
  </section>
</template>
