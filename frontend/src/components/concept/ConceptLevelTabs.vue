<script setup>
// 카드 상세 "수준별 설명" 절 내용 (CD-1a AC2~AC8). 글이 있는 수준만 탭으로, 처음에는 내 수준(없으면 가까운 수준)을 연다.
// 탭 선택은 이 컴포넌트 상태에만 둔다 (URL·저장소에 남기지 않는다). levels가 바뀌면(다른 카드) 다시 고른다.
// NU-1f AC-F1 (시안 Q-Learn .q-seg): 칸 나눈 분할 버튼 모양. 역할·키보드(tablist·tab·tabpanel, ←→)는 Reka Tabs가 맡고,
// 지금 수준 표시 막대(data-role=level-indicator)가 고른 칸으로 0.35초 밀려 간다 (분석 상세 LevelSwitcher와 같은 모양)
import { computed, ref, watch } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { TabsContent, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'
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

// 칸 수(글이 있는 수준 수)와 지금 칸 번호로 표시 막대 폭·위치를 정한다 (칸 폭 = (상자 안쪽 폭) / 칸 수)
const listStyle = computed(() => ({
  gridTemplateColumns: `repeat(${Math.max(items.value.length, 1)}, minmax(0, 1fr))`,
}))
const selectedIndex = computed(() => items.value.findIndex((item) => item.value === selected.value))
const indicatorStyle = computed(() => ({
  width: `calc((100% - 0.75rem) / ${Math.max(items.value.length, 1)})`,
  transform: `translateX(${selectedIndex.value * 100}%)`,
}))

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
    <TabsRoot v-model="selected" class="flex flex-col gap-4">
      <TabsList
        aria-label="설명 수준"
        class="relative grid rounded-md border border-border bg-surface-2 p-1.5"
        :style="listStyle"
      >
        <span
          v-if="selectedIndex >= 0"
          aria-hidden="true"
          data-role="level-indicator"
          class="pointer-events-none absolute top-1.5 bottom-1.5 left-1.5 rounded-sm border border-primary bg-surface shadow-1 transition-transform duration-[var(--vn-dur-ui)] ease-[var(--vn-ease)] motion-reduce:transition-none"
          :style="indicatorStyle"
          ><span class="absolute inset-x-0 bottom-0 h-[3px] rounded-b-sm bg-primary"
        /></span>
        <TabsTrigger
          v-for="item in items"
          :key="item.value"
          :value="item.value"
          class="relative flex min-h-14 cursor-pointer items-center rounded-sm px-3.5 py-2 text-left text-base text-text-muted hover:text-text focus-visible:outline-2 focus-visible:outline-primary data-[state=active]:font-bold data-[state=active]:text-text"
        >
          <span class="inline-flex flex-wrap items-center gap-2">
            {{ item.label }}
            <BaseBadge v-if="isMyLevel(item.value)" tone="primary" data-role="my-level"
              >내 수준</BaseBadge
            >
          </span>
        </TabsTrigger>
      </TabsList>
      <TabsContent
        v-for="item in items"
        :key="item.value"
        :value="item.value"
        class="focus-visible:outline-2 focus-visible:outline-primary"
      >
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
      </TabsContent>
    </TabsRoot>
  </div>
</template>
