<script setup>
// FR-1 0.2절 옆 서랍 틀 (FR-1a AC5·AC11). 640px 이상은 오른쪽 서랍, 미만은 아래 시트. 탭 두 개 "개념 카드"·"AI에게 묻기".
// 화면을 덮지 않아(모달 아님) 서랍을 연 채 코드를 읽는다. Esc·닫기로 닫고, 열면 제목으로 포커스를 옮긴다.
// 비회원은 묻기 탭 대신 가입 안내(canAsk=false). 한 번 연 묻기 패널은 닫아도 지우지 않아 쓰던 질문이 남는다 (PR #561 Codex)
import { computed, nextTick, ref, watch } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  /** 'ask' | 'card' */
  tab: { type: String, default: 'card' },
  canAsk: { type: Boolean, default: false },
})
const emit = defineEmits(['close', 'update:tab'])

// 비회원(샘플)은 카드 탭만 (AC11)
const items = computed(() =>
  [
    { value: 'card', label: '개념 카드', attrs: { 'data-drawer-tab': 'card' } },
    { value: 'ask', label: 'AI에게 묻기', attrs: { 'data-drawer-tab': 'ask' } },
  ].filter((t) => t.value === 'card' || props.canAsk),
)
const model = computed({
  get: () => (props.tab === 'ask' && props.canAsk ? 'ask' : 'card'),
  set: (value) => emit('update:tab', value),
})
const heading = ref(null)
watch(
  () => props.open,
  async (open) => {
    if (!open) return
    await nextTick()
    heading.value?.focus?.()
  },
  { immediate: true },
)
</script>

<template>
  <aside
    v-show="open"
    class="fixed inset-x-0 bottom-0 z-40 flex max-h-[85vh] flex-col rounded-t-md border-t border-border bg-surface shadow-2 sm:inset-y-0 sm:right-0 sm:left-auto sm:max-h-none sm:w-[28rem] sm:rounded-none sm:border-t-0 sm:border-l"
    aria-labelledby="side-drawer-title"
    data-role="side-drawer"
    :data-drawer="open ? tab : 'closed'"
    @keydown.esc="emit('close')"
  >
    <div class="flex items-center justify-between border-b border-border px-4 py-3">
      <h2 id="side-drawer-title" ref="heading" tabindex="-1" class="m-0 text-base font-semibold">
        길잡이 서랍
      </h2>
      <button
        type="button"
        class="min-h-11 text-sm underline sm:min-h-8"
        data-action="close-drawer"
        @click="emit('close')"
      >
        닫기
      </button>
    </div>
    <div class="@container min-h-0 flex-1 overflow-y-auto p-4">
      <BaseTabs v-model="model" :items="items" label="서랍 보기" keep-mounted>
        <template #card>
          <div class="pt-3"><slot name="card" /></div>
        </template>
        <template v-if="canAsk" #ask>
          <div class="pt-3"><slot name="ask" /></div>
        </template>
      </BaseTabs>
      <div
        v-if="!canAsk"
        class="mt-4 flex flex-col items-start gap-2 border-t border-border pt-4"
        data-message="drawer-signup"
      >
        <p class="m-0 text-sm">
          AI에게 묻기는 가입한 회원이 써요. 내 코드로 분석하면 그 코드를 근거로 답해요.
        </p>
        <BaseButton :to="{ name: 'signup' }" size="sm" data-action="drawer-signup">
          가입하고 물어보기
        </BaseButton>
      </div>
    </div>
  </aside>
</template>
