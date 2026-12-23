<script setup>
// UX-17 AC31 받아쓴 코드 이름 바로 고치기: 받아쓰기는 코드 이름을 소리 나는 대로 적기 쉽다("어스 서비스").
// 글에서 틀린 말을 고르고 이름을 누르면 그 자리가 바뀌고, 고른 말이 없으면 커서 자리에 넣는다. 이미 글에 있는 이름은 보이지 않는다.
import { computed, nextTick } from 'vue'

const props = defineProps({
  names: { type: Array, required: true },
  /** 글을 쓰는 textarea */
  input: { type: Object, default: null },
})
const text = defineModel({ type: String, required: true })

const left = computed(() => props.names.filter((name) => !text.value.includes(name)))

function put(name) {
  const el = props.input
  const start = el?.selectionStart ?? text.value.length
  const end = el?.selectionEnd ?? start
  text.value = text.value.slice(0, start) + name + text.value.slice(end)
  nextTick(() => {
    el?.focus()
    el?.setSelectionRange(start + name.length, start + name.length)
  })
}
</script>

<template>
  <div v-if="left.length" class="flex flex-col gap-2" data-section="code-names">
    <p class="m-0 text-sm text-text-muted">
      코드 이름이 틀렸나요? 글에서 틀린 말을 골라 놓고 맞는 이름을 누르면 바뀌어요.
    </p>
    <ul class="m-0 flex list-none flex-wrap gap-2 p-0">
      <li v-for="name in left" :key="name">
        <button
          type="button"
          class="inline-flex min-h-11 cursor-pointer items-center rounded-full bg-primary-soft px-4 font-mono text-sm font-semibold text-primary hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :data-code-name="name"
          @mousedown.prevent
          @click="put(name)"
        >
          {{ name }}
        </button>
      </li>
    </ul>
  </div>
</template>
