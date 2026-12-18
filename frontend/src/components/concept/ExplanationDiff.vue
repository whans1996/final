<script setup>
// 설명 기록 비교 (NU-3 AC34·AC35). "내 말로 설명하기"에서 피드백을 받은(DONE) 기록 두 개를 나란히 놓고
// 단어 단위로 지운 말(옛 글, 취소선)·더한 말(새 글, 밑줄)을 표시하고, 결과의 짚은 점·빠진 점·틀린 점 수 변화를 보인다.
// 색만으로 구분하지 않는다: del·ins의 취소선·밑줄과 화면 읽기용 "지움:"·"더함:" 글자를 함께 쓴다 (AC35).
// items는 최근 순(GET /api/concepts/{id}/self-explanations)이고 기본은 가장 오래된 것 ↔ 최근 것이다.
import { computed, ref, watch } from 'vue'
import { wordDiff } from '@/utils/wordDiff'
import { GRADES, monthDayLabel } from '@/utils/reviewGrade'

const props = defineProps({
  /** DONE 설명 기록 (최근 순, 2개 이상) */
  items: { type: Array, required: true },
})

const beforeId = ref(null)
const afterId = ref(null)

function reset() {
  beforeId.value = props.items.at(-1)?.id ?? null
  afterId.value = props.items[0]?.id ?? null
}
reset()
// 기록이 바뀌었는데(지우기·새 기록) 고른 것이 없어졌으면 기본으로 돌린다
watch(
  () => props.items.map((i) => i.id).join(','),
  () => {
    const ids = props.items.map((i) => i.id)
    if (!ids.includes(beforeId.value) || !ids.includes(afterId.value)) reset()
  },
)

const byId = (id) => props.items.find((i) => i.id === id) ?? null
const before = computed(() => byId(beforeId.value))
const after = computed(() => byId(afterId.value))
const same = computed(() => beforeId.value === afterId.value)

const ops = computed(() =>
  before.value && after.value ? wordDiff(before.value.text, after.value.text) : [],
)
const beforeOps = computed(() => ops.value.filter((o) => o.type !== 'insert'))
const afterOps = computed(() => ops.value.filter((o) => o.type !== 'delete'))

const gradeLabel = (value) => GRADES.find((g) => g.value === value)?.label ?? value ?? ''
function label(item) {
  const at = typeof item.requestedAt === 'string' ? item.requestedAt : ''
  const date = at
    ? `${monthDayLabel(at.slice(0, 10))} ${at.slice(11, 16)}`.trim()
    : `기록 ${item.id}`
  const grade = gradeLabel(item.result?.suggestedGrade)
  return grade ? `${date} · 제안 ${grade}` : date
}

const COUNTS = [
  { key: 'covered', label: '짚은 점' },
  { key: 'missing', label: '빠진 점' },
  { key: 'incorrect', label: '틀린 점' },
]
const changes = computed(() =>
  COUNTS.map(({ key, label: name }) => ({
    key,
    text: `${name} ${before.value?.result?.[key]?.length ?? 0} → ${after.value?.result?.[key]?.length ?? 0}`,
  })),
)

const SELECT =
  'h-11 w-full min-w-0 rounded-sm border-[1.5px] border-border-input bg-surface px-3 text-sm text-text'
</script>

<template>
  <section
    class="mt-3 flex flex-col gap-3"
    aria-labelledby="explanation-diff-title"
    data-section="explanation-diff"
  >
    <h3 id="explanation-diff-title" class="m-0 text-base">설명 기록 비교</h3>
    <div class="grid gap-3 sm:grid-cols-2">
      <label class="flex min-w-0 flex-col gap-1 text-sm font-bold">
        이전 기록
        <select v-model.number="beforeId" name="before" :class="SELECT">
          <option v-for="item in items" :key="item.id" :value="item.id">{{ label(item) }}</option>
        </select>
      </label>
      <label class="flex min-w-0 flex-col gap-1 text-sm font-bold">
        비교할 기록
        <select v-model.number="afterId" name="after" :class="SELECT">
          <option v-for="item in items" :key="item.id" :value="item.id">{{ label(item) }}</option>
        </select>
      </label>
    </div>

    <p v-if="same" class="m-0 text-sm text-text-muted" role="status">
      같은 기록을 골랐어요. 다른 기록을 고르면 차이를 보여 드려요.
    </p>

    <div class="grid gap-3 sm:grid-cols-2">
      <div class="min-w-0 rounded-sm border border-border bg-bg p-3" data-side="before">
        <p class="m-0 text-xs text-text-muted">
          이전 기록 <span v-if="!same">(지운 말: 취소선)</span>
        </p>
        <p class="m-0 mt-1 leading-relaxed break-words text-text">
          <template v-for="(op, i) in beforeOps" :key="`b${i}`">
            <del
              v-if="op.type === 'delete'"
              class="rounded-xs bg-danger/10 px-0.5 text-danger line-through decoration-2"
              ><span class="sr-only">지움:</span
              ><span data-words>{{ op.words.join(' ') }}</span></del
            ><span v-else>{{ op.words.join(' ') }}</span
            >{{ ' ' }}
          </template>
        </p>
      </div>
      <div class="min-w-0 rounded-sm border border-border bg-bg p-3" data-side="after">
        <p class="m-0 text-xs text-text-muted">
          비교할 기록 <span v-if="!same">(더한 말: 밑줄)</span>
        </p>
        <p class="m-0 mt-1 leading-relaxed break-words text-text">
          <template v-for="(op, i) in afterOps" :key="`a${i}`">
            <ins
              v-if="op.type === 'insert'"
              class="rounded-xs bg-success/10 px-0.5 text-success underline decoration-2 underline-offset-2"
              ><span class="sr-only">더함:</span
              ><span data-words>{{ op.words.join(' ') }}</span></ins
            ><span v-else>{{ op.words.join(' ') }}</span
            >{{ ' ' }}
          </template>
        </p>
      </div>
    </div>

    <div>
      <p class="m-0 text-sm font-semibold">피드백 결과 변화</p>
      <ul
        class="m-0 mt-1 flex list-none flex-wrap gap-x-4 gap-y-1 p-0 text-sm"
        data-role="result-change"
      >
        <li v-for="change in changes" :key="change.key" :data-count="change.key">
          {{ change.text }}
        </li>
      </ul>
    </div>
  </section>
</template>
