<script setup>
// 코드 지도 노드 패널 아래의 주인 동작 (WP-5 AC29). StructureNodePanel의 actions 슬롯으로 들어간다.
// "여기서 시작": 이 파일에서 시작하는 API(부모가 utils/flowStart로 찾음) 하나와 시나리오(정상·실패 경로)를 고르면
// start({ method, path, scenario })를 낸다. 이미 있는 흐름이면 겹치고 없으면 만드는 일은 부모(코드 지도 탭)가 한다.
import { computed, ref, useId, watch } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import MethodBadge from '@/components/analysis/MethodBadge.vue'
import { SCENARIOS, apiKey, scenarioLabel } from '@/utils/flowScenario'

const props = defineProps({
  // 패널 노드 data { fileId, name, path, unselected? }
  node: { type: Object, required: true },
  // 이 파일에서 시작하는 API [{ method, path, fileId }]
  apis: { type: Array, default: () => [] },
  // 흐름을 만드는 중 (버튼을 끈다)
  busy: { type: Boolean, default: false },
  // 분석에 넣는 중 (WP-5 AC30)
  including: { type: Boolean, default: false },
})

// include: 고르지 않은 파일(node.unselected)을 분석에 넣기 (WP-5 AC30)
const emit = defineEmits(['start', 'include'])

const uid = useId()
const open = ref(false)
const apiChoice = ref('')
const scenario = ref('NORMAL')
const chosenApi = computed(() => props.apis.find((api) => apiKey(api) === apiChoice.value))

function reset() {
  apiChoice.value = props.apis[0] ? apiKey(props.apis[0]) : ''
  scenario.value = 'NORMAL'
}

watch(
  () => props.node.fileId,
  () => {
    open.value = false
    reset()
  },
  { immediate: true },
)
watch(() => props.apis, reset)

function start() {
  const api = chosenApi.value
  if (!api) return
  emit('start', { method: api.method, path: api.path, scenario: scenario.value })
}
</script>

<template>
  <div class="flex flex-col gap-2 border-t border-border pt-2" data-section="node-actions">
    <BaseButton
      v-if="node.unselected"
      variant="secondary"
      size="sm"
      class="self-start"
      data-action="include-file"
      :loading="including"
      loading-label="넣는 중…"
      @click="emit('include', node)"
    >
      분석에 넣기
    </BaseButton>
    <BaseButton
      variant="secondary"
      size="sm"
      class="self-start"
      data-action="start-here"
      :aria-expanded="open ? 'true' : 'false'"
      :aria-controls="`${uid}-start`"
      @click="open = !open"
    >
      여기서 시작
    </BaseButton>
    <div v-if="open" :id="`${uid}-start`" class="flex flex-col gap-2" data-section="start-here">
      <p v-if="apis.length === 0" class="m-0 text-text-muted" data-message="no-start-apis">
        이 파일에서 시작하는 API를 찾지 못했어요
      </p>
      <template v-else>
        <fieldset class="m-0 flex min-w-0 flex-col gap-1 border-0 p-0">
          <legend class="mb-1 font-semibold">API</legend>
          <label
            v-for="api in apis"
            :key="apiKey(api)"
            class="flex min-w-0 cursor-pointer items-center gap-2"
          >
            <input
              v-model="apiChoice"
              type="radio"
              class="flex-none"
              :name="`${uid}-api`"
              :value="apiKey(api)"
              :data-start-api="apiKey(api)"
            />
            <MethodBadge :method="api.method" />
            <span class="min-w-0 wrap-anywhere"><FilePath :path="api.path" /></span>
          </label>
        </fieldset>
        <fieldset class="m-0 flex flex-wrap gap-x-4 gap-y-1 border-0 p-0">
          <legend class="mb-1 font-semibold">경로</legend>
          <label
            v-for="item in SCENARIOS"
            :key="item"
            class="flex cursor-pointer items-center gap-1.5"
          >
            <input
              v-model="scenario"
              type="radio"
              :name="`${uid}-scenario`"
              :value="item"
              :data-start-scenario="item"
            />
            {{ scenarioLabel(item) }}
          </label>
        </fieldset>
        <BaseButton
          size="sm"
          class="self-start"
          data-action="start-flow"
          :disabled="!chosenApi || busy"
          @click="start"
        >
          흐름 보기
        </BaseButton>
      </template>
    </div>
  </div>
</template>
