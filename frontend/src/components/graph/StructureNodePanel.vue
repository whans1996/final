<script setup>
// 구조 그래프에서 고른 파일의 상세 패널 (U-1b AC6·AC13). 내용이 바뀌면 aria-live로 읽힌다.
// openableFileIds가 null이면(SC-07 구조 탭) 파일 탭 링크, 배열이면(랜딩 샘플, LP-1 AC9) 그 안의 파일만
// "이 파일 코드 보기" 버튼(open-file 이벤트)이고 나머지는 코드가 없다는 안내만 보인다.
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'

defineProps({
  // 노드 data { fileId, name, path, layerLabel, role } 또는 null(선택 없음)
  node: { type: Object, default: null },
  // 보이는 간선 기준: 이 파일이 쓰는 파일 수 / 이 파일을 쓰는 파일 수
  outgoing: { type: Number, default: 0 },
  incoming: { type: Number, default: 0 },
  // 이 화면에서 코드를 열 수 있는 fileId 목록. null이면 파일 탭 링크 (LP-1 AC9)
  openableFileIds: { type: Array, default: null },
})

const emit = defineEmits(['clear', 'open-file'])
</script>

<template>
  <section
    class="flex flex-col gap-2 rounded-md border border-border bg-surface p-3 text-sm"
    aria-live="polite"
    data-role="node-panel"
  >
    <template v-if="node">
      <h3 class="break-all text-base">{{ node.name }}</h3>
      <p class="m-0 break-all font-mono text-xs text-text-muted" data-field="path">
        {{ node.path }}
      </p>
      <p class="m-0" data-field="layer">{{ node.layerLabel }}</p>
      <p class="m-0" data-field="role">{{ node.role ?? '역할 설명이 없어요.' }}</p>
      <p class="m-0 text-text-muted" data-field="counts">
        이 파일이 쓰는 파일 {{ outgoing }}개 · 이 파일을 쓰는 파일 {{ incoming }}개
      </p>
      <div class="flex flex-wrap items-center gap-2">
        <RouterLink
          v-if="!openableFileIds"
          :to="{ query: { tab: 'files', file: String(node.fileId) } }"
          data-action="open-file"
        >
          파일 탭에서 열기
        </RouterLink>
        <BaseButton
          v-else-if="openableFileIds.includes(node.fileId)"
          variant="secondary"
          size="sm"
          data-action="open-code"
          @click="emit('open-file', node.fileId)"
        >
          이 파일 코드 보기
        </BaseButton>
        <p v-else class="m-0 text-text-muted" data-message="no-sample-code">
          샘플에는 이 파일 코드가 없어요
        </p>
        <BaseButton variant="ghost" size="sm" data-action="clear-selection" @click="emit('clear')">
          선택 해제
        </BaseButton>
      </div>
    </template>
    <p v-else class="m-0 text-text-muted" data-message="pick-node">
      파일을 고르면 직접 이어진 파일만 밝게 보여 줘요.
    </p>
  </section>
</template>
