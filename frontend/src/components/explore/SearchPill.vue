<script setup>
// UX-17 찾기 칸 (시안 `.in`): 큰 칸 하나에 글자 칸과 돋보기 버튼. 목록 화면(내 프로젝트·글·공개 분석·사람)이 같이 쓴다.
// 이름(label)은 화면에 보이지 않고 aria-label로 읽는다. 찾기 버튼은 폼 안에서 submit이다
// AC37: v-model은 한글을 조합하는 동안 값을 올리지 않아 마지막 글자가 검색에서 빠졌다("결제" → "결"). input 이벤트로 바로 올린다
import { Search } from 'lucide-vue-next'

defineOptions({ inheritAttrs: false }) // name·maxlength·data-*는 입력 칸에

defineProps({
  label: { type: String, required: true },
  placeholder: { type: String, default: '' },
})
const model = defineModel({ type: String, default: '' })
</script>

<template>
  <div class="relative min-w-0 flex-1 basis-64">
    <input
      :value="model"
      type="search"
      v-bind="$attrs"
      :aria-label="label"
      :placeholder="placeholder"
      class="block h-14 w-full min-w-0 rounded-sm border-2 border-border-input bg-bg ps-5 pe-15 text-base text-text placeholder:text-text-muted focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary"
      @input="model = $event.target.value"
    />
    <button
      type="submit"
      class="absolute top-1.5 right-1.5 grid size-11 cursor-pointer place-items-center rounded-sm border-0 bg-transparent text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
      data-action="search"
      aria-label="검색"
    >
      <Search class="size-5" aria-hidden="true" />
    </button>
  </div>
</template>
