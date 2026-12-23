<script setup>
// 구조 그래프에서 고른 파일의 상세 패널 (U-1b AC6·AC13). 내용이 바뀌면 aria-live로 읽힌다.
// openableFileIds가 null이면(SC-07 구조 탭) 파일 탭 링크, 배열이면(랜딩 샘플, LP-1 AC9) 그 안의 파일만
// "이 파일 코드 보기" 버튼(open-file 이벤트)이고 나머지는 코드가 없다는 안내만 보인다.
// WP-5 AC7: 설명 요약(앞 3문장, 없으면 "설명 없음")과 "■ 코드로 확인" 목록(이 파일과 이어진 간선: 상대 파일·종류·근거 줄)을 보인다.
// SC-07에서는 근거 줄을 누르면 파일 탭의 그 줄로 간다(?tab=files&file=&lines=, AC10).
// WP-5 AC17: 선별 밖 파일은 "설명 없음"과 "이 파일 설명 받기"(파일 탭의 F-28b 요청)를, 확대 단계가 있으면 "메서드 보기"(enter)를 보인다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import { firstSentences } from '@/utils/structureGraph'
import InlineCode from '@/components/common/InlineCode.vue'
import { keepRoomQuery } from '@/utils/codeLink'

const route = useRoute()

const props = defineProps({
  // 노드 data { fileId, name, path, layerLabel, role } 또는 null(선택 없음)
  node: { type: Object, default: null },
  // 보이는 간선 기준: 이 파일이 쓰는 파일 수 / 이 파일을 쓰는 파일 수
  outgoing: { type: Number, default: 0 },
  incoming: { type: Number, default: 0 },
  // 고른 파일과 이어진 간선 [{ id, direction, otherName, typeLabel, fileId, line }] (WP-5 AC7)
  evidence: { type: Array, default: () => [] },
  // 이 화면에서 코드를 열 수 있는 fileId 목록. null이면 파일 탭 링크 (LP-1 AC9)
  openableFileIds: { type: Array, default: null },
  // 코드 지도 확대 단계가 있는 화면 (WP-5 AC17)
  zoomable: { type: Boolean, default: false },
})

const emit = defineEmits(['clear', 'open-file', 'enter'])

const summary = computed(() => firstSentences(props.node?.summary, 3))

function fileLink(fileId) {
  return { query: { ...keepRoomQuery(route?.query), tab: 'files', file: String(fileId) } }
}
function lineLink(item) {
  return {
    query: {
      ...keepRoomQuery(route?.query),
      tab: 'files',
      file: String(item.fileId),
      lines: String(item.line),
    },
  }
}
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
      <p v-if="!node.unselected" class="m-0" data-field="role">
        {{ node.role ?? '역할 설명이 없어요.' }}
      </p>
      <p class="m-0 text-text-muted" data-field="counts">
        이 파일이 쓰는 파일 {{ outgoing }}개 · 이 파일을 쓰는 파일 {{ incoming }}개
      </p>
      <p class="m-0" data-field="summary">
        <template v-if="summary"><InlineCode :text="summary" /></template>
        <span v-else class="text-text-muted">설명 없음</span>
      </p>
      <div v-if="evidence.length > 0" class="flex flex-col gap-1" data-section="code-evidence">
        <EvidenceMark kind="code" />
        <ul class="m-0 flex list-none flex-col gap-1 ps-0">
          <li v-for="item in evidence" :key="item.id" class="wrap-anywhere" data-evidence-item>
            {{ item.direction === 'out' ? '→' : '←' }} {{ item.otherName }} · {{ item.typeLabel
            }}<template v-if="item.line != null">
              ·
              <RouterLink
                v-if="!openableFileIds && item.fileId != null"
                :to="lineLink(item)"
                class="font-mono"
                data-action="open-line"
                >L{{ item.line }}</RouterLink
              >
              <span v-else class="font-mono">L{{ item.line }}</span>
            </template>
          </li>
        </ul>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <RouterLink v-if="!openableFileIds" :to="fileLink(node.fileId)" data-action="open-file">
          코드 보기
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
        <RouterLink
          v-if="!openableFileIds && node.unselected"
          :to="fileLink(node.fileId)"
          data-action="request-explain"
        >
          이 파일 설명 받기
        </RouterLink>
        <BaseButton
          v-if="zoomable"
          variant="secondary"
          size="sm"
          data-action="open-methods"
          @click="emit('enter', node)"
        >
          메서드 보기
        </BaseButton>
        <BaseButton variant="ghost" size="sm" data-action="clear-selection" @click="emit('clear')">
          선택 해제
        </BaseButton>
      </div>
      <!-- WP-5 AC29·AC31: 화면이 고른 파일의 동작(여기서 시작·분석에 넣기)을 덧붙인다 -->
      <slot name="actions" :node="node" />
    </template>
    <p v-else class="m-0 text-text-muted" data-message="pick-node">
      파일을 고르면 직접 이어진 파일만 밝게 보여 줘요.
    </p>
  </section>
</template>
