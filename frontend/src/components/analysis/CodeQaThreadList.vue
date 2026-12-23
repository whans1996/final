<script setup>
// 좁은 칸은 선택 상자, 넓은 칸은 대화 행 목록. 기준은 CodeQaPanel 2단과 같은 담는 칸 폭(@container @3xl = 48rem, PR #564 Codex)
// UX-17 AC36: 좁은 칸은 새 대화 · 대화 고르기 · 지우기를 한 줄로 둔다 (더 보기·오류는 다음 줄). 누르는 높이는 44px.
// "묻기" 탭 대화 목록 (WP-15 AC15·AC16). 데스크톱(1024 이상)은 왼쪽 행 목록, 그보다 좁으면 위 선택 상자로 고른다.
// 고르기·새 대화·삭제는 부모(CodeQaPanel)에 알린다. 삭제 확인(ConfirmDialog)과 서버 호출도 부모가 한다.
// emphasizeNew면 대화가 길어 더 이어 갈 수 없다는 안내와 함께 "새 대화" 버튼을 강조한다 (AC16 400).
import { formatMonthDayTime } from '@/utils/dateFormat'
import { computed } from 'vue'
import { Plus, Trash2 } from 'lucide-vue-next'
import RowList from '@/components/common/RowList.vue'

const props = defineProps({
  /** [{ conversationId, title, turns, lastAskedAt }] 최신순 */
  items: { type: Array, required: true },
  /** 고른 대화 id. null이면 새 대화 */
  selectedId: { type: Number, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  emphasizeNew: { type: Boolean, default: false },
  /** 다음 쪽이 있으면 "대화 더 보기" (쪽당 20) */
  hasMore: { type: Boolean, default: false },
})
const emit = defineEmits(['select', 'new', 'delete', 'retry', 'more'])

const EMPTY = '아직 대화가 없어요. 아래에서 첫 질문을 해 보세요'

const selectValue = computed(() => (props.selectedId == null ? '' : String(props.selectedId)))
// 주소의 대화가 아직 받지 않은 쪽에 있으면 선택 상자가 빈 값으로 보이지 않게 그 자리를 둔다
const selectedMissing = computed(
  () => props.selectedId != null && !props.items.some((t) => t.conversationId === props.selectedId),
)

function onSelectChange(event) {
  const value = event.target.value
  if (value === '') emit('new')
  else emit('select', Number(value))
}

const when = formatMonthDayTime
</script>

<template>
  <nav
    class="flex min-w-0 flex-wrap items-center gap-2 border-b border-border px-4 py-2 @3xl:flex-col @3xl:flex-nowrap @3xl:items-stretch @3xl:overflow-y-auto @3xl:border-e @3xl:border-b-0 @3xl:py-4"
    aria-label="대화 목록"
    data-section="qa-threads"
  >
    <button
      type="button"
      class="flex min-h-11 shrink-0 items-center justify-center gap-1 rounded-sm border px-3 text-sm font-semibold focus-visible:outline-2 focus-visible:outline-text"
      :class="
        emphasizeNew
          ? 'border-text bg-text text-on-solid hover:bg-text'
          : 'border-border bg-surface text-text hover:bg-primary-soft'
      "
      :data-emphasis="emphasizeNew ? 'true' : undefined"
      data-action="new-conversation"
      @click="emit('new')"
    >
      <Plus :size="16" aria-hidden="true" />
      새 대화
    </button>

    <!-- 좁은 화면: 위 선택 상자 -->
    <div class="flex min-w-0 flex-1 items-center gap-2 @3xl:hidden">
      <label class="sr-only" for="qa-thread-select">대화 고르기</label>
      <select
        id="qa-thread-select"
        class="h-11 min-w-0 flex-1 rounded-sm border border-border bg-surface px-2 text-sm text-text"
        :value="selectValue"
        data-control="thread-select"
        @change="onSelectChange"
      >
        <option value="">새로 묻기</option>
        <option
          v-for="item in items"
          :key="item.conversationId"
          :value="String(item.conversationId)"
        >
          {{ item.title }} ({{ item.turns }})
        </option>
        <option v-if="selectedMissing" :value="String(selectedId)">고른 대화</option>
      </select>
      <button
        v-if="selectedId != null"
        type="button"
        class="flex size-11 shrink-0 sm:size-9 items-center justify-center rounded-sm border border-border text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
        aria-label="이 대화 지우기"
        data-action="delete-selected"
        @click="emit('delete', selectedId)"
      >
        <Trash2 :size="16" aria-hidden="true" />
      </button>
    </div>

    <!-- 넓은 화면: 왼쪽 행 목록 -->
    <div class="hidden @3xl:block">
      <RowList
        :loading="loading && items.length === 0"
        :error="error"
        :empty="!loading && items.length === 0"
        :empty-message="EMPTY"
        @retry="emit('retry')"
      >
        <li
          v-for="item in items"
          :key="item.conversationId"
          class="flex items-stretch border-b border-border last:border-b-0"
          :data-conversation="item.conversationId"
        >
          <button
            type="button"
            class="flex min-w-0 flex-1 flex-col gap-0.5 border-l-[3px] px-3 py-2 text-start text-sm text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-text"
            :class="
              item.conversationId === selectedId
                ? 'border-l-text bg-primary-soft font-bold'
                : 'border-l-transparent'
            "
            :aria-current="item.conversationId === selectedId ? 'true' : undefined"
            data-action="select-conversation"
            @click="emit('select', item.conversationId)"
          >
            <span class="truncate">{{ item.title }}</span>
            <span class="text-xs font-normal text-text-muted">
              {{ item.turns }}턴 · {{ when(item.lastAskedAt) }}
            </span>
          </button>
          <button
            type="button"
            class="flex w-11 shrink-0 items-center justify-center text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-text"
            :aria-label="`대화 지우기: ${item.title}`"
            data-action="delete-conversation"
            @click="emit('delete', item.conversationId)"
          >
            <Trash2 :size="16" aria-hidden="true" />
          </button>
        </li>
      </RowList>
    </div>
    <button
      v-if="hasMore"
      type="button"
      class="min-h-11 basis-full text-start @3xl:basis-auto text-sm text-text underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
      :disabled="loading"
      data-action="more-conversations"
      @click="emit('more')"
    >
      {{ loading ? '불러오는 중' : '대화 더 보기' }}
    </button>
    <!-- 좁은 화면은 행 목록이 숨으므로 에러와 다시 시도를 여기에 (Codex 리뷰) -->
    <div
      v-if="error"
      class="flex basis-full flex-wrap items-center gap-2 @3xl:hidden"
      role="alert"
      data-error="threads"
    >
      <p class="m-0 text-sm text-danger">{{ error }}</p>
      <button
        type="button"
        class="min-h-11 rounded-sm border border-border bg-surface px-3 text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
        data-action="retry-threads"
        @click="emit('retry')"
      >
        다시 시도
      </button>
    </div>
  </nav>
</template>
