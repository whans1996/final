<script setup>
// 실행 흐름의 웹 바깥 층 단계 한 줄 (W-1 AC11). 글은 고정 템플릿(utils/webLayerTemplates)에서 지금 수준으로 고르고,
// 서버가 준 코드 근거(경로:줄)와 개념 카드 칩을 붙인다. 근거 fileId가 있으면 눌러 파일 탭으로 간다(select-file).
// 번호 대신 아이콘·흐린 바탕으로 내 코드 단계와 구별한다. 모르는 key면 그리지 않는다.
// WP-5 AC2·AC8: 웹 단계는 코드에서 찾은 근거로 만든 고정 글이라 언제나 "■ 코드로 확인"이고, 근거 경로:줄은 그 줄로 간다(AC10).
// 근거는 flex 줄의 항목이라 min-w-0 없이는 `/` 없는 긴 파일 이름이 375px에서 넘친다 (reviewer, AC13).
import { computed } from 'vue'
import { Globe } from 'lucide-vue-next'
import FilePath from '@/components/analysis/FilePath.vue'
import GradeMark from '@/components/analysis/GradeMark.vue'
import { webStepText } from '@/utils/webLayerTemplates'

const props = defineProps({
  step: { type: Object, required: true },
  level: { type: String, default: 'JUNIOR' },
})

defineEmits(['select-file'])

const text = computed(() => webStepText(props.step.key, props.level))
</script>

<template>
  <li v-if="text" class="flex gap-3 border-t-2 border-border py-3" :data-web-step="step.key">
    <span
      class="flex size-[1.8em] flex-none items-center justify-center rounded-[0.6rem] bg-surface-2 text-text-muted"
      aria-hidden="true"
    >
      <Globe class="size-4" />
    </span>
    <div class="flex min-w-0 flex-col gap-1">
      <p class="flex flex-wrap items-baseline gap-2">
        <span class="text-sm text-text-muted">웹 바깥 층</span>
        <strong>{{ text.title }}</strong>
        <GradeMark grade="CODE" reason="웹 바깥 층은 코드에서 찾은 근거로 만들었어요" />
      </p>
      <p class="text-sm wrap-anywhere" data-web-text>{{ text.description }}</p>
      <p class="flex flex-wrap items-baseline gap-x-2 text-sm text-text-muted">
        <span>근거</span>
        <template v-for="(e, i) in step.evidence" :key="`${e.path}:${e.line}:${i}`">
          <!-- 근거 경로 링크라 BaseButton(버튼 모양) 대신 링크 모양 버튼으로 둔다 -->
          <button
            v-if="e.fileId != null"
            type="button"
            class="min-w-0 cursor-pointer text-left text-primary underline wrap-anywhere"
            data-action="open-evidence"
            @click="$emit('select-file', e.fileId, e.line != null ? String(e.line) : null)"
          >
            <FilePath :path="e.path" />:{{ e.line }}
          </button>
          <span v-else class="min-w-0 wrap-anywhere" data-evidence-outside
            ><FilePath :path="e.path" />:{{ e.line }}</span
          >
        </template>
        <span v-if="step.moreEvidence > 0" data-more-evidence>외 {{ step.moreEvidence }}곳</span>
      </p>
      <ul
        v-if="step.concepts?.length"
        class="flex list-none flex-wrap gap-2 ps-0"
        aria-label="개념 카드"
      >
        <li v-for="c in step.concepts" :key="c.id">
          <RouterLink
            :to="`/concepts/${c.id}`"
            class="inline-flex min-h-9 items-center rounded-sm bg-primary-soft px-3 text-sm font-semibold text-primary no-underline hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            :data-concept="c.id"
          >
            {{ c.name }}
          </RouterLink>
        </li>
      </ul>
    </div>
  </li>
</template>
