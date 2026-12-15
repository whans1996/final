<script setup>
// 사실 한 줄 (WP-12a AC6). `파일 4  SQL 1회  응답 201 Created  단계 3/6`처럼 고정폭 글꼴로 나열한다.
// 숫자 타일·상자·아이콘 대신 글자 한 줄 (확장 계획 2부 "피할 것"). 좁은 화면에서는 줄을 바꾼다
defineProps({
  items: { type: Array, required: true }, // [{ label, value, attrs? }] attrs는 그 항목 줄에 붙는다 (BaseTabs items와 같게)
})
</script>

<template>
  <dl class="m-0 flex flex-wrap gap-x-5 gap-y-1 font-mono text-sm">
    <div v-for="item in items" :key="item.label" class="flex gap-1.5" v-bind="item.attrs">
      <dt class="text-text-muted">{{ item.label }}</dt>
      <dd class="m-0 text-text">{{ item.value }}</dd>
    </div>
  </dl>
</template>
