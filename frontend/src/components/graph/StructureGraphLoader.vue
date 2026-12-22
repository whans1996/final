<script setup>
// 구조 그래프 진입점 (U-1b AC14·AC15). StructureGraph(Vue Flow) 청크는 이 컴포넌트가 그릴 때만 동적 import한다.
// 불러오기(청크 reject)나 그리기(setup throw)가 실패하면 이 아래의 오류만 잡아 안내와 다시 시도를 보인다.
// 다시 시도는 새 async 컴포넌트를 만들어 청크를 다시 부르고, 사라진 버튼 대신 그래프 자리로 포커스를 옮긴다.
import { defineAsyncComponent, h, nextTick, onErrorCaptured, ref, shallowRef } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  // F-21a `GET /api/analyses/{id}/structure` 응답
  structure: { type: Object, required: true },
  // 코드를 열 수 있는 fileId 목록 (랜딩 샘플, LP-1 AC9). null이면 패널이 파일 탭 링크를 보인다
  openableFileIds: { type: Array, default: null },
  // WP-5 AC6 흐름 겹치기 (utils/structureGraph.js flowOverlay). 그래프에 그대로 넘긴다
  overlay: { type: Object, default: null },
  // WP-5 AC17 코드 지도 확대 단계 (StructureGraph 그대로 넘김, enter·up 이벤트도 그대로 올린다)
  keepIsolated: { type: Boolean, default: false },
  zoomable: { type: Boolean, default: false },
  // StructureGraph 그대로 넘김 (샘플 체험의 좁은 모양)
  compact: { type: Boolean, default: false },
  // 테스트에서 청크 불러오기를 바꿔 끼운다
  loader: { type: Function, default: () => import('@/components/graph/StructureGraph.vue') },
})

const emit = defineEmits(['open-file', 'enter', 'up'])

const GraphPending = {
  inheritAttrs: false,
  render: () =>
    h(
      'p',
      { class: 'm-0 text-sm text-text-muted', role: 'status', 'data-message': 'graph-loading' },
      '그래프를 준비하는 중…',
    ),
}

function createGraph() {
  return defineAsyncComponent({ loader: props.loader, loadingComponent: GraphPending, delay: 0 })
}

const graphComponent = shallowRef(createGraph())
const failed = ref(false)
const root = ref(null)

onErrorCaptured((error) => {
  // 로그는 남기고 위(탭·앱 오류 처리기)로는 올리지 않는다
  console.error(error)
  failed.value = true
  return false
})

async function retry() {
  failed.value = false
  graphComponent.value = createGraph()
  await nextTick()
  root.value?.focus()
}
</script>

<template>
  <div ref="root" tabindex="-1" class="outline-none" data-role="graph-loader">
    <div
      v-if="failed"
      class="flex flex-col items-start gap-2 rounded-md border border-border bg-surface p-4"
      data-message="graph-failed"
    >
      <p class="m-0 text-sm text-text-muted">그래프를 그리지 못했어요.</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-graph" @click="retry">
        다시 시도
      </BaseButton>
    </div>
    <component
      :is="graphComponent"
      v-else
      :structure="structure"
      :openable-file-ids="openableFileIds"
      :overlay="overlay"
      :keep-isolated="keepIsolated"
      :zoomable="zoomable"
      :compact="compact"
      @open-file="emit('open-file', $event)"
      @enter="emit('enter', $event)"
      @up="emit('up')"
    >
      <!-- WP-5 AC29·AC31: 노드 패널 동작 슬롯을 그래프에 그대로 넘긴다 -->
      <template v-if="$slots['node-actions']" #node-actions="slotProps">
        <slot name="node-actions" v-bind="slotProps" />
      </template>
    </component>
  </div>
</template>
