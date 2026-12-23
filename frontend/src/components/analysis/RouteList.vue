<script setup>
// "모든 요청 경로" 목록 (AX-1 AC24·AC25). 찾은 API마다 코드로 이은 단계(FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML)와
// AI가 쓴 단계 문장을 보인다. 근거 줄을 누르면 파일 탭의 그 줄로 간다 (select-file). 이름을 코드에서 찾지 못한
// 단계·경로는 "추정"이다. 주인은 항목에서 "자세한 흐름 만들기"(F-07 LLM 흐름)로 이어 간다 (make-flow).
// 전체 실행이 아직 이 단계를 만드는 중이면 3초마다 다시 불러온다.
import { onMounted, ref } from 'vue'
import { fetchRoutes } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import { linesQuery, shortLines } from '@/utils/flowEvidence'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import TableNote from '@/components/analysis/TableNote.vue'
import MethodBadge from '@/components/analysis/MethodBadge.vue'

const POLL_INTERVAL_MS = 3000
const LAYER_LABELS = {
  vue: '화면',
  js: '화면',
  controller: 'API 입구',
  service: '서비스',
  mapper: '데이터',
  domain: '데이터 모양',
  server: '서버 함수',
}

const props = defineProps({
  analysisId: { type: Number, required: true },
  // 남의 공개 분석이면 흐름 만들기 버튼을 숨긴다
  readonly: { type: Boolean, default: false },
})

const emit = defineEmits(['select-file', 'make-flow'])

const data = ref(null)
const loadError = ref('')

const running = (status) => status === 'PENDING' || status === 'RUNNING'

function layerLabel(step) {
  if (step.layer === 'mapper' && step.path.toLowerCase().endsWith('.xml')) return 'SQL'
  return LAYER_LABELS[step.layer] ?? step.layer
}

async function poll(isCurrent) {
  const result = await fetchRoutes(props.analysisId)
  if (!isCurrent()) return false
  data.value = result
  loadError.value = ''
  return running(result.status)
}

const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  // 몇 번까지 다시 볼지는 usePolling이 정한다. 보일 것이 아직 없으면 첫 실패부터, 있으면 멈췄을 때만 알린다 (강사 리뷰 14)
  onError: (error, { stopped }) => {
    if (stopped || data.value === null) loadError.value = errorMessage(error)
  },
})

onMounted(() => polling.start())
</script>

<template>
  <div class="flex min-w-0 flex-col gap-3" data-section="routes">
    <p v-if="data === null && !loadError" class="text-text-muted">요청 경로를 불러오는 중…</p>

    <div v-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-routes" @click="polling.start()">
        다시 시도
      </BaseButton>
    </div>

    <template v-if="data">
      <p v-if="data.status === 'OFF'" class="text-text-muted" data-message="off">
        "모든 파일 해설"을 켠 분석에서 API 요청이 코드 속을 지나가는 길을 볼 수 있어요.
      </p>
      <p
        v-else-if="running(data.status) && data.routes.length === 0"
        class="text-text-muted"
        data-message="pending"
      >
        요청 경로를 찾는 중이에요. 끝나면 여기에 나타나요.
      </p>
      <p v-else-if="data.routes.length === 0" class="text-text-muted" data-message="no-routes">
        찾은 API 요청이 없어요. 화면만 있거나 라이브러리인 저장소는 요청 경로가 없어요.
      </p>

      <ul v-if="data.routes.length" class="flex list-none flex-col gap-4 ps-0">
        <li
          v-for="route in data.routes"
          :key="`${route.method} ${route.path}`"
          class="flex min-w-0 flex-col gap-2 border-t-2 border-border py-4 first:border-t-0"
          :data-route="`${route.method} ${route.path}`"
        >
          <div class="flex min-w-0 flex-wrap items-center gap-2">
            <MethodBadge :method="route.method" />
            <span class="min-w-0 text-sm font-semibold"><FilePath :path="route.path" /></span>
            <BaseBadge v-if="!route.grounded" data-badge="estimated">추정</BaseBadge>
            <BaseButton
              v-if="!readonly"
              variant="secondary"
              size="sm"
              class="ms-auto"
              data-action="make-flow"
              @click="emit('make-flow', { method: route.method, path: route.path })"
            >
              자세한 흐름 만들기
            </BaseButton>
          </div>
          <ol class="m-0 flex list-none flex-col gap-2 border-s-2 border-path-glow ps-3">
            <li
              v-for="step in route.steps"
              :key="step.order"
              class="flex min-w-0 flex-col gap-0.5"
              :data-route-step="step.order"
            >
              <p class="m-0 flex min-w-0 flex-wrap items-center gap-x-2 text-sm">
                <span class="text-sm font-semibold text-text-muted">
                  {{ step.order }}. {{ layerLabel(step) }}
                </span>
                <span class="min-w-0 font-mono">
                  <FilePath :path="step.path" /><template v-if="step.symbol">
                    · {{ step.symbol }}()</template
                  >
                </span>
                <button
                  v-if="step.startLine != null"
                  type="button"
                  class="cursor-pointer font-mono text-sm font-semibold text-primary underline-offset-2 hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                  data-action="open-lines"
                  data-role="lines"
                  :aria-label="`${step.path} ${shortLines(step.startLine, step.endLine)} 코드 보기`"
                  @click="
                    emit('select-file', step.fileId, linesQuery(step.startLine, step.endLine))
                  "
                >
                  {{ shortLines(step.startLine, step.endLine) }}
                </button>
                <BaseBadge v-if="!step.grounded">추정</BaseBadge>
              </p>
              <TableNote v-if="step.table" :table="step.table" />
              <p v-if="step.sentence" class="m-0 text-sm leading-relaxed wrap-anywhere">
                <InlineCode :text="step.sentence" />
              </p>
            </li>
          </ol>
        </li>
      </ul>
    </template>
  </div>
</template>
