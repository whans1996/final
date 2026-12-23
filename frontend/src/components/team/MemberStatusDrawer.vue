<script setup>
// SC-41 팀원 상세 서랍 (WP-10 AC28). 640 이상은 오른쪽 서랍, 미만은 아래 시트.
// 최근 4주 주별 정답률 막대(글자 "3/5 · 60%"와 함께, 색이 아니라 길이로)와 약한 개념(카드 SC-10 링크)을 보인다.
// member가 바뀌면 다시 불러오고 늦게 온 응답은 버린다 (useLatestRequest). 닫으면 close.
import { computed, ref, watch } from 'vue'
import { X } from 'lucide-vue-next'
import {
  DialogClose,
  DialogContent,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
} from 'reka-ui'
import { fetchMemberStatus } from '@/api/teams'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import RowList from '@/components/common/RowList.vue'
import RowItem from '@/components/common/RowItem.vue'

const props = defineProps({
  teamId: { type: Number, required: true },
  /** { userId, nickname } 또는 null(닫힘) */
  member: { type: Object, default: null },
})

const emit = defineEmits(['close'])

const data = ref(null)
const loading = ref(false)
const loadError = ref('')

const open = computed({
  get: () => props.member != null,
  set: (value) => {
    if (!value) emit('close')
  },
})

const latest = useLatestRequest()

async function load() {
  if (!props.member) return
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchMemberStatus(props.teamId, props.member.userId, {
      signal: request.signal,
    })
    if (request.isCurrent()) data.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    data.value = null
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(
  () => props.member?.userId,
  () => {
    data.value = null
    if (props.member) load()
    else latest.invalidate()
  },
  { immediate: true },
)

const rate = (week) => (week.total === 0 ? null : Math.round((week.correct * 100) / week.total))
const shortDate = (iso) => iso.slice(5).replace('-', '/')
</script>

<template>
  <DialogRoot v-model:open="open">
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-40 bg-black/40" />
      <DialogContent
        :aria-describedby="undefined"
        data-role="member-drawer"
        class="fixed inset-x-0 bottom-0 z-50 flex max-h-[80vh] flex-col gap-4 overflow-y-auto border-t border-border bg-surface p-4 pb-[calc(16px+env(safe-area-inset-bottom))] text-text sm:inset-x-auto sm:inset-y-0 sm:right-0 sm:max-h-none sm:w-96 sm:border-t-0 sm:border-l dark:bg-surface-raised"
      >
        <div class="flex items-center justify-between gap-2">
          <DialogTitle as="h2" class="m-0 text-lg">{{ member?.nickname }} 님 최근 4주</DialogTitle>
          <DialogClose
            aria-label="닫기"
            data-action="close-drawer"
            class="flex size-11 items-center justify-center rounded-sm text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
          >
            <X class="size-5" aria-hidden="true" />
          </DialogClose>
        </div>

        <p v-if="loading" role="status" class="m-0 text-text-muted">불러오는 중</p>
        <div v-else-if="loadError" role="alert" class="flex flex-wrap items-center gap-3">
          <p class="m-0 text-danger">{{ loadError }}</p>
          <button
            type="button"
            class="min-h-11 press rounded-sm border-0 bg-surface px-5 [--edge:var(--vn-edge)] [--line:var(--vn-edge)] py-2 text-sm font-semibold text-text hover:bg-primary-soft"
            @click="load"
          >
            다시 시도
          </button>
        </div>
        <template v-else-if="data">
          <section class="flex flex-col gap-2">
            <h3 class="m-0 text-base">주별 퀴즈 정답률</h3>
            <ul class="m-0 flex list-none flex-col gap-2 ps-0">
              <li
                v-for="week in data.weeks"
                :key="week.from"
                class="flex flex-col gap-1"
                :data-week="week.from"
              >
                <div class="flex justify-between font-mono text-xs text-text-muted">
                  <span>{{ shortDate(week.from) }}~{{ shortDate(week.to) }}</span>
                  <span v-if="week.total === 0">풀이 없음</span>
                  <span v-else class="text-text"
                    >{{ week.correct }}/{{ week.total }} · {{ rate(week) }}%</span
                  >
                </div>
                <div class="h-3 w-full overflow-hidden rounded-full bg-field" aria-hidden="true">
                  <div
                    class="h-3 rounded-full bg-primary"
                    data-role="bar"
                    :style="{ width: `${rate(week) ?? 0}%` }"
                  />
                </div>
              </li>
            </ul>
          </section>
          <section class="flex flex-col gap-2">
            <h3 class="m-0 text-base">자주 틀린 개념</h3>
            <RowList
              class="border-t border-border"
              :empty="data.weakConcepts.length === 0"
              empty-message="최근 4주에 틀린 개념이 없어요"
            >
              <RowItem
                v-for="c in data.weakConcepts"
                :key="c.conceptId"
                :to="`/concepts/${c.conceptId}`"
                class="border-b border-border"
              >
                <span class="flex justify-between gap-2">
                  <span class="wrap-anywhere">{{ c.name }}</span>
                  <span class="shrink-0 font-mono text-xs text-text-muted">오답 {{ c.wrong }}</span>
                </span>
              </RowItem>
            </RowList>
          </section>
        </template>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
