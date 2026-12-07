<script setup>
// SC-23 "분석 공유" (F-20b AC11, T-1a AC17 #201). 내 분석 중 DONE이고 이 팀에 아직 공유하지 않은 것을 골라 공유한다.
// 내 분석을 50개씩 불러오고 더 있으면 "더 보기"로 붙인다. 퀴즈가 없는 분석(hasQuiz false)은 이유와 함께 고를 수 없다.
// 서버도 TEAM_009로 막는다 (고르기 목록 아래 message, 선택 유지).
// 고르기 상자가 공유 확인 단계라 "공유" 버튼 위에 팀원에게 보이는 것(퀴즈 문항·코드 조각, 비공개여도)을 알린다 (WP-1 AC23, V5).
// 분석을 고르면 "내용도 공개" 체크(기본 꺼짐, WP-10 AC20 K5)가 나온다. 켜면 팀원이 설명·개념·선별 파일도 읽는다.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchAnalyses } from '@/api/analyses'
import { shareTeamAnalysis } from '@/api/teams'
import { errorMessage } from '@/api/http'
import { analysisLabel } from '@/components/community/boardTypes'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  teamId: { type: Number, required: true },
  sharedIds: { type: Array, default: () => [] },
  /** 공유가 10개면 true */
  full: { type: Boolean, default: false },
})

const emit = defineEmits(['shared'])

const PAGE_SIZE = 50
const NO_QUIZ = '퀴즈가 없어 공유할 수 없어요'
const SHARE_NOTICE =
  '이 분석의 퀴즈 문항(코드 조각 포함)이 팀원에게 보여요. 비공개 분석이어도 공유돼요.'

const open = ref(false)
const analyses = ref(null)
const total = ref(0)
const page = ref(0)
const loadingMore = ref(false)
const loadError = ref('')
const selected = ref('')
const openContent = ref(false)
const sharing = ref(false)
const error = ref('')

const candidates = computed(() =>
  (analyses.value ?? []).filter((a) => a.status === 'DONE' && !props.sharedIds.includes(a.id)),
)
const selectable = computed(() => candidates.value.filter((a) => a.hasQuiz))
// 불러온 쪽 수로 판단한다. 쪽 사이에 새 분석이 생겨 겹친 항목을 중복 제거하면 항목 수는 total에 닿지 않는다
const hasMore = computed(
  () => analyses.value !== null && page.value > 0 && page.value * PAGE_SIZE < total.value,
)

const latest = useLatestRequest()

async function toggle() {
  if (open.value) {
    open.value = false
    latest.invalidate()
    return
  }
  open.value = true
  selected.value = ''
  openContent.value = false
  error.value = ''
  await loadAnalyses()
}

/** 처음부터 다시 불러온다. */
async function loadAnalyses() {
  analyses.value = null
  page.value = 0
  total.value = 0
  await loadNext()
}

async function loadNext() {
  const request = latest.begin()
  const next = page.value + 1
  loadError.value = ''
  loadingMore.value = true
  try {
    const result = await fetchAnalyses({ page: next, size: PAGE_SIZE })
    if (!request.isCurrent()) return
    const seen = new Set((analyses.value ?? []).map((a) => a.id))
    analyses.value = [...(analyses.value ?? []), ...result.items.filter((a) => !seen.has(a.id))]
    total.value = result.total
    page.value = next
  } catch (e) {
    if (!request.isCurrent()) return
    if (analyses.value === null) analyses.value = []
    loadError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loadingMore.value = false
  }
}

async function share() {
  if (!selected.value || sharing.value) return
  sharing.value = true
  error.value = ''
  try {
    await shareTeamAnalysis(props.teamId, Number(selected.value), {
      openContent: openContent.value,
    })
    open.value = false
    selected.value = ''
    openContent.value = false
    emit('shared')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    sharing.value = false
  }
}
</script>

<template>
  <div class="flex flex-col items-start gap-2">
    <BaseButton
      variant="secondary"
      size="sm"
      data-action="open-share"
      :disabled="full || sharing"
      :aria-expanded="open"
      @click="toggle"
    >
      분석 공유
    </BaseButton>

    <div
      v-if="open"
      class="flex w-full flex-col gap-2 rounded-md border border-border bg-surface p-3"
    >
      <p v-if="analyses === null" class="m-0 text-sm text-text-muted">불러오는 중…</p>
      <template v-else>
        <!-- 고를 수 있는 것이 없고 더 불러올 것도 없으면 안내 (퀴즈 없는 분석은 이유와 함께 아래 목록에 남긴다) -->
        <p
          v-if="selectable.length === 0 && !hasMore && !loadError"
          class="m-0 text-sm text-text-muted"
          data-role="no-candidates"
        >
          공유할 수 있는 완료된 분석이 없습니다.
          <RouterLink to="/analyses/new">분석 요청하기</RouterLink>
        </p>
        <p
          v-if="candidates.length > 0"
          class="m-0 text-sm text-warning"
          data-message="share-notice"
        >
          {{ SHARE_NOTICE }}
        </p>
        <div v-if="candidates.length > 0" class="flex flex-wrap items-center gap-2">
          <select
            v-model="selected"
            data-field="analysis"
            aria-label="공유할 분석"
            class="h-10 min-w-0 flex-1 rounded-sm border border-border bg-surface px-2 text-text"
          >
            <option value="" disabled>분석을 고르세요</option>
            <option
              v-for="a in candidates"
              :key="a.id"
              :value="String(a.id)"
              :disabled="!a.hasQuiz"
              :data-no-quiz="a.hasQuiz ? undefined : 'true'"
            >
              {{ a.hasQuiz ? analysisLabel(a) : `${analysisLabel(a)} · ${NO_QUIZ}` }}
            </option>
          </select>
          <BaseButton
            size="sm"
            data-action="share"
            :disabled="!selected || sharing"
            :loading="sharing"
            @click="share"
          >
            {{ sharing ? '공유 중…' : '공유' }}
          </BaseButton>
        </div>
        <div v-if="selected" class="flex flex-col gap-1">
          <label class="flex items-center gap-2 text-sm">
            <input v-model="openContent" type="checkbox" data-field="open-content" />
            설명·개념·선별 파일도 팀원이 읽게 하기
          </label>
          <p class="m-0 text-xs text-text-muted" data-message="open-content">
            켜면 비공개 분석이어도 팀원이 읽을 수 있어요
          </p>
        </div>
        <div v-if="loadError" class="flex flex-wrap items-center gap-2">
          <p class="m-0 text-sm text-danger" role="alert">{{ loadError }}</p>
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="retry-picker"
            @click="page === 0 ? loadAnalyses() : loadNext()"
          >
            다시 시도
          </BaseButton>
        </div>
        <BaseButton
          v-else-if="hasMore"
          variant="ghost"
          size="sm"
          data-action="load-more"
          :loading="loadingMore"
          @click="loadNext"
        >
          더 보기
        </BaseButton>
      </template>
      <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="share">
        {{ error }}
      </p>
    </div>
  </div>
</template>
