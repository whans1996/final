<script setup>
// mermaid 원본을 그림으로 그리고 원본 보기·복사를 붙인다 (F-21a AC16·AC17, F-21b에서 재사용).
// mermaid는 이 컴포넌트가 처음 그릴 때만 동적 import한다. strict라 라벨의 HTML·클릭 이벤트를 쓰지 않는다.
// 렌더링이 실패하면 그림 자리에만 실패 문구를 두고 원본 보기는 그대로 둔다.
import { onMounted, ref, watch } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  code: { type: String, required: true },
  label: { type: String, default: '다이어그램' },
})

const COPIED = '복사했습니다.'
const COPY_FAILED = '복사하지 못했습니다. 코드를 직접 선택해 복사해 주세요.'

let mermaidLoader = null
let renderCount = 0

function loadMermaid() {
  if (!mermaidLoader) {
    mermaidLoader = import('mermaid').then(({ default: mermaid }) => {
      // 그림이 커지면 상자 안에서 가로로 스크롤한다 (줄여 맞추면 좁은 화면에서 글자를 읽을 수 없다).
      // 기본 줄바꿈 폭(200px)은 긴 파일 이름을 글자 중간에서 자르므로 넓힌다
      mermaid.initialize({
        startOnLoad: false,
        securityLevel: 'strict',
        flowchart: { useMaxWidth: false, wrappingWidth: 400 },
      })
      return mermaid
    })
    // 불러오기가 실패하면 다음에 다시 시도한다
    mermaidLoader.catch(() => {
      mermaidLoader = null
    })
  }
  return mermaidLoader
}

const diagramEl = ref(null)
const rendering = ref(true)
const failed = ref(false)
const copyResult = ref('')

let request = 0

async function draw() {
  const current = ++request
  rendering.value = true
  failed.value = false
  try {
    const mermaid = await loadMermaid()
    const { svg } = await mermaid.render(`mermaid-diagram-${++renderCount}`, props.code)
    if (current !== request) return
    // strict 모드의 mermaid가 DOMPurify로 정리한 SVG다
    if (diagramEl.value) diagramEl.value.innerHTML = svg
  } catch {
    if (current !== request) return
    if (diagramEl.value) diagramEl.value.innerHTML = ''
    failed.value = true
  } finally {
    if (current === request) rendering.value = false
  }
}

async function copySource() {
  try {
    if (!navigator.clipboard?.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(props.code)
    copyResult.value = COPIED
  } catch {
    copyResult.value = COPY_FAILED
  }
}

onMounted(draw)
watch(
  () => props.code,
  () => {
    copyResult.value = ''
    draw()
  },
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3">
    <!-- BaseCard 대신 토큰 클래스: 그림이 넓으면 이 상자 안에서만 가로로 스크롤해야 한다 -->
    <div class="min-w-0 overflow-x-auto rounded-sm border border-border bg-surface p-3">
      <p v-if="rendering" class="text-text-muted">그림을 그리는 중…</p>
      <p v-else-if="failed" class="text-danger" role="alert" data-message="render-failed">
        다이어그램을 그리지 못했습니다.
      </p>
      <div
        v-show="!rendering && !failed"
        ref="diagramEl"
        class="[&_svg]:mx-auto [&_svg]:block"
        role="img"
        :aria-label="label"
        data-role="diagram"
      ></div>
    </div>

    <details data-section="source">
      <summary class="cursor-pointer font-semibold">mermaid 코드 보기</summary>
      <div class="mt-2 flex flex-col items-start gap-2">
        <BaseButton variant="secondary" size="sm" data-action="copy-source" @click="copySource">
          복사
        </BaseButton>
        <p v-if="copyResult" class="text-sm text-text-muted" role="status" data-role="copy-result">
          {{ copyResult }}
        </p>
        <pre
          class="max-h-80 self-stretch overflow-auto rounded-sm bg-code-bg p-3 text-sm text-code-text"
          data-role="source"
          >{{ code }}</pre>
      </div>
    </details>
  </div>
</template>
