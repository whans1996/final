<script setup>
// 카드 상세 "수준별 설명" 절 내용 (CD-1a AC2~AC8). 글이 있는 수준만 탭으로, 처음에는 내 수준(없으면 가까운 수준)을 연다.
// 탭 선택은 이 컴포넌트 상태에만 둔다 (URL·저장소에 남기지 않는다). levels가 바뀌면(다른 카드) 다시 고른다.
import { computed, ref, watch } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import InlineMarkdown from '@/components/concept/InlineMarkdown'
import { LEVELS } from '@/utils/authValidation'
import { availableLevels, initialLevel, levelContent } from '@/utils/conceptLevels'

const props = defineProps({
  /** K-1 응답 levels [{ level, summary, body }] */
  levels: { type: Array, default: null },
  /** 로그인 회원의 수준, 비로그인은 null */
  viewerLevel: { type: String, default: null },
  /** 카드 공통 본문 (수준 본문이 없을 때 대신 보인다) */
  body: { type: String, default: null },
})

const levelLabel = (value) => LEVELS.find((l) => l.value === value)?.label ?? value

const available = computed(() => availableLevels(props.levels))
const items = computed(() => available.value.map((value) => ({ value, label: levelLabel(value) })))
const contents = computed(() =>
  Object.fromEntries(
    available.value.map((value) => [value, levelContent(props.levels, value, props.body)]),
  ),
)

const selected = ref('')
const opened = ref(null)
watch(
  () => props.levels,
  () => {
    opened.value = initialLevel(available.value, props.viewerLevel)
    selected.value = opened.value ?? ''
  },
  { immediate: true },
)

const isMyLevel = (value) => props.viewerLevel !== null && value === props.viewerLevel
// 로그인했는데 내 수준 글이 없어 다른 수준을 열었을 때만 안내한다 (AC6). 비로그인은 안내하지 않는다 (AC7)
const fallbackNotice = computed(() => {
  const mine = props.viewerLevel
  if (!mine || !opened.value || opened.value === mine || !LEVELS.some((l) => l.value === mine)) {
    return ''
  }
  return `내 수준(${levelLabel(mine)}) 글이 아직 없어 ${levelLabel(opened.value)} 글을 보여 드려요.`
})
</script>

<template>
  <div class="flex flex-col gap-3">
    <p v-if="fallbackNotice" data-role="level-fallback" class="text-sm text-text-muted">
      {{ fallbackNotice }}
    </p>
    <BaseTabs v-model="selected" :items="items" label="설명 수준">
      <template #trigger="{ item }">
        <span class="inline-flex items-center gap-1">
          {{ item.label }}
          <BaseBadge v-if="isMyLevel(item.value)" tone="primary" data-role="my-level"
            >내 수준</BaseBadge
          >
        </span>
      </template>
      <template v-for="item in items" :key="item.value" #[item.value]>
        <div class="flex flex-col gap-3">
          <p
            v-if="contents[item.value].summary"
            data-role="level-summary"
            class="m-0 self-start rounded-sm bg-highlight px-1 font-semibold text-on-highlight [overflow-wrap:anywhere]"
          >
            <InlineMarkdown :source="contents[item.value].summary" />
          </p>
          <MarkdownBody v-if="contents[item.value].body" :source="contents[item.value].body" />
        </div>
      </template>
    </BaseTabs>
  </div>
</template>
