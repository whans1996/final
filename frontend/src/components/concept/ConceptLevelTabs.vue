<script setup>
// 카드 상세 "수준별 설명" 절 내용 (CD-1a AC2~AC8). 글이 있는 수준만 탭으로, 처음에는 내 수준(없으면 가까운 수준)을 연다.
// 탭 선택은 이 컴포넌트 상태에만 둔다 (URL·저장소에 남기지 않는다). levels가 바뀌면(다른 카드) 다시 고른다.
// NU-1f AC-F1 (시안 Q-Learn .q-seg): 칸 나눈 분할 버튼 모양 (UX-18: 고른 칸은 파란 테두리). 역할·키보드(tablist·tab·tabpanel, ←→)는 Reka Tabs가 맡고,
// 지금 수준 표시 막대(data-role=level-indicator)가 고른 칸으로 0.35초 밀려 간다 (분석 상세 LevelSwitcher와 같은 모양)
import { computed, ref, watch } from 'vue'
import { ChevronDown } from 'lucide-vue-next'
import { TabsContent, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import InlineMarkdown from '@/components/concept/InlineMarkdown'
import { splitLead } from '@/components/concept/lead'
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

// UX-18: 요약의 첫 문장만 크게 두고, 수준 본문은 "더 읽기"로 편다. 편 상태는 수준을 바꿔도 이어진다
const leads = computed(() =>
  Object.fromEntries(
    available.value.map((value) => [value, splitLead(contents.value[value].summary)]),
  ),
)
const moreOpen = ref(false)

const selected = ref('')
const opened = ref(null)
watch(
  () => props.levels,
  () => {
    opened.value = initialLevel(available.value, props.viewerLevel)
    selected.value = opened.value ?? ''
    moreOpen.value = false
  },
  { immediate: true },
)

// 칸 수(글이 있는 수준 수)와 지금 칸 번호로 표시 막대 폭·위치를 정한다 (칸 폭 = (상자 안쪽 폭) / 칸 수)
const listStyle = computed(() => ({
  gridTemplateColumns: `repeat(${Math.max(items.value.length, 1)}, minmax(0, 1fr))`,
}))
const selectedIndex = computed(() => items.value.findIndex((item) => item.value === selected.value))
const indicatorStyle = computed(() => ({
  width: `calc((100% - 0.5rem) / ${Math.max(items.value.length, 1)})`,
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
    <p v-if="fallbackNotice" data-role="level-fallback" class="m-0 text-sm text-text-muted">
      {{ fallbackNotice }}
    </p>
    <TabsRoot v-model="selected" class="flex flex-col gap-6">
      <TabsList
        aria-label="설명 수준"
        class="relative grid rounded-sm border-2 border-border bg-bg p-0.5"
        :style="listStyle"
      >
        <span
          v-if="selectedIndex >= 0"
          aria-hidden="true"
          data-role="level-indicator"
          class="pointer-events-none absolute top-0.5 bottom-0.5 left-0.5 rounded-[12px] border-2 border-primary bg-primary-soft transition-transform duration-[var(--vn-dur-ui)] ease-[var(--vn-ease)] motion-reduce:transition-none"
          :style="indicatorStyle"
        />
        <TabsTrigger
          v-for="item in items"
          :key="item.value"
          :value="item.value"
          class="relative flex min-h-12 cursor-pointer items-center justify-center rounded-[12px] border-0 bg-transparent px-2 text-center font-bold text-text sm:px-3.5 focus-visible:outline-2 focus-visible:outline-primary data-[state=active]:text-primary"
        >
          <span class="inline-flex flex-wrap items-center justify-center gap-x-2">
            {{ item.label }}
            <span
              v-if="isMyLevel(item.value)"
              class="text-sm font-semibold text-text-muted"
              data-role="my-level"
              >내 수준</span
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
          <div
            v-if="contents[item.value].summary"
            data-role="level-summary"
            data-field="level-summary"
            class="flex flex-col gap-3 wrap-anywhere"
          >
            <p class="m-0 text-xl leading-normal font-bold break-keep">
              <InlineMarkdown :source="leads[item.value].lead" />
            </p>
            <p v-if="leads[item.value].rest" class="m-0 text-[17px] leading-relaxed">
              <InlineMarkdown :source="leads[item.value].rest" />
            </p>
          </div>
          <template v-if="contents[item.value].body">
            <details
              v-if="contents[item.value].summary"
              class="group"
              data-fold="level-body"
              :open="moreOpen"
              @toggle="moreOpen = $event.target.open"
            >
              <summary
                class="inline-flex min-h-11 cursor-pointer list-none items-center gap-1 rounded-sm font-bold text-primary focus-visible:outline-2 focus-visible:outline-primary [&::-webkit-details-marker]:hidden"
              >
                <span class="group-open:hidden">더 읽기</span>
                <span class="hidden group-open:inline">접기</span>
                <ChevronDown
                  class="size-5 transition-transform group-open:rotate-180 motion-reduce:transition-none"
                  aria-hidden="true"
                />
              </summary>
              <MarkdownBody class="motion-drop pt-1" :source="contents[item.value].body" />
            </details>
            <MarkdownBody v-else :source="contents[item.value].body" />
          </template>
        </div>
      </TabsContent>
    </TabsRoot>
  </div>
</template>
