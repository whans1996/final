<script setup>
// FR-1 0.2절 옆 서랍 틀 (FR-1a AC5·AC11). 640px 이상은 오른쪽 서랍, 미만은 아래 시트. 탭 두 개 "개념 카드"·"AI에게 묻기".
// 화면을 덮지 않아(모달 아님) 서랍을 연 채 코드를 읽는다. Esc·닫기로 닫고, 열면 제목으로 포커스를 옮긴다.
// UX-17 AC36: 머리는 탭 줄 하나(제목은 낭독기용), 카드 탭은 내용이 스크롤되고 묻기 탭은 패널이 높이를 꽉 채워 쓰는 칸이 늘 아래에 있다.
// 비회원은 묻기 탭 대신 가입 안내(canAsk=false). 한 번 연 묻기 패널은 닫아도 지우지 않아 쓰던 질문이 남는다 (PR #561 Codex)
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  /** 'ask' | 'card' */
  tab: { type: String, default: 'card' },
  canAsk: { type: Boolean, default: false },
})
const emit = defineEmits(['close', 'update:tab'])
// 가입하면 보던 방으로 돌아온다 (UX-17 AC39)
const route = useRoute()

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
const asking = computed(() => model.value === 'ask')
const heading = ref(null)
// 한글을 조합하는 중의 Esc는 조합을 끝내는 키라 서랍을 닫지 않는다
function onEsc(event) {
  if (!event.isComposing) emit('close')
}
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
    class="fixed inset-x-0 bottom-0 z-40 flex max-h-[85dvh] flex-col overflow-hidden rounded-t-md bg-surface shadow-2 sm:inset-y-0 sm:right-0 sm:left-auto sm:h-auto sm:max-h-none sm:w-[28rem] sm:rounded-none sm:border-l-2 sm:border-border lg:w-[32rem]"
    :class="{ 'h-[85dvh]': asking }"
    aria-labelledby="side-drawer-title"
    data-role="side-drawer"
    :data-drawer="open ? tab : 'closed'"
    @keydown.esc="onEsc"
  >
    <h2 id="side-drawer-title" ref="heading" tabindex="-1" class="sr-only">길잡이 서랍</h2>
    <BaseTabs v-model="model" :items="items" label="서랍 보기" keep-mounted fill class="@container">
      <template #end>
        <button
          type="button"
          class="inline-flex min-h-11 items-center cursor-pointer rounded-sm border-0 bg-transparent px-3 text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
          data-action="close-drawer"
          @click="emit('close')"
        >
          닫기
        </button>
      </template>
      <template #card>
        <div class="flex flex-col gap-4 p-4 sm:p-5">
          <slot name="card" />
          <div
            v-if="!canAsk"
            class="flex flex-col items-start gap-3 rounded-sm bg-surface-2 p-4"
            data-message="drawer-signup"
          >
            <p class="m-0 text-base">
              AI에게 묻기는 가입한 회원이 써요. 내 코드로 분석하면 그 코드를 근거로 답해요.
            </p>
            <BaseButton
              :to="{ name: 'signup', query: { redirect: route?.fullPath } }"
              size="sm"
              data-action="drawer-signup"
            >
              가입하고 물어보기
            </BaseButton>
          </div>
        </div>
      </template>
      <template v-if="canAsk" #ask>
        <div class="h-full"><slot name="ask" /></div>
      </template>
    </BaseTabs>
  </aside>
</template>
