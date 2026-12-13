<script setup>
// SC-07 "파일" 탭 (F-06 AC14·AC15): 레이어별 파일 목록 + 선택한 파일의 설명과 코드.
// 선택 파일과 강조할 줄은 부모가 route query(`file`·`lines`)로 관리한다. 여기서는 `select` 이벤트로 알리기만 한다.
// 면접 질문 근거(I-1a AC13·AC15)로 들어오면 highlight 범위를 코드에서 형광펜 색으로 강조한다.
// 분석·파일을 바꾸면 이전 요청을 취소하고 늦은 응답은 버린다 (V-4, #250).
// 팀 프로젝트의 "내 분석에서 보기"(T-1a AC15)로 들어오면 focusLayer 묶음으로 스크롤하고 묶음 제목을 강조한다.
// 선별 파일 아래에 접힌 "분석에서 고르지 않은 파일" 목록(F-28b AC11)을 두고, 설명이 없는 파일은 주인에게 "AI 설명 받기"를 보인다(AC12·AC13).
// 다른 수준을 보고 있으면 선택 파일의 역할·요약·왜·흔한 오해를 그 수준 글로 바꾸고, 만드는 중이면 원래 글을 흐리게,
// 그 수준에 빠졌으면 "이 수준 설명이 없어요"를 보인다 (WP-6 AC13·AC14). 코드는 수준과 무관하다.
import { computed, nextTick, ref, watch } from 'vue'
import { fetchAnalysisFile, fetchAnalysisFiles, updateFileSelected } from '@/api/analyses'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { groupByLayer, layerLabel } from '@/utils/layers'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeViewer from '@/components/analysis/CodeViewer.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import FileExplainRequest from '@/components/analysis/FileExplainRequest.vue'
import UnselectedFileList from '@/components/analysis/UnselectedFileList.vue'
import LevelMissingNote from '@/components/analysis/LevelMissingNote.vue'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import ExplanationParagraph from '@/components/analysis/ExplanationParagraph.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import JobBadge from '@/components/job/JobBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  selectedFileId: { type: Number, default: null },
  highlight: { type: Object, default: null },
  /** 스크롤해 강조할 레이어 (T-1a AC15). 없는 레이어면 아무 일도 하지 않는다 */
  focusLayer: { type: String, default: null },
  /** 내 분석인지 (설명 요청 버튼, F-28b AC12) */
  mine: { type: Boolean, default: false },
  /** 선별 밖 파일 수. null(F-26a 이전 분석)이거나 0이면 목록 영역을 숨긴다 (F-28b AC11) */
  unselectedCount: { type: Number, default: null },
  /** 내 직무와 이어지는 파일 id (WP-8 AC24 job-focus). 해당 행에 "내 직무" 배지 */
  jobFileIds: { type: Array, default: () => [] },
  /** 다른 탭(코드 지도)에서 파일을 넣거나 빼면 부모가 올린다. 숨겨 둔 이 탭의 목록을 다시 부른다 (UC-5 D4, PR #499 Codex) */
  selectionVersion: { type: Number, default: 0 },
})

// explained: 요청 설명이 끝남 (부모가 분석 상세의 설명 수·간이 모드를 다시 불러온다, Codex P2)
// selection-changed: 분석에 넣거나 뺌 (부모가 파일 수를 다시 불러온다, WP-5 AC30·AC31)
const emit = defineEmits(['select', 'explained', 'selection-changed'])

const files = ref([])
const listLoading = ref(true)
const listError = ref('')

const file = ref(null)
const fileLoading = ref(false)
const fileError = ref('')
const fileNotFound = ref(false)

const groups = computed(() => groupByLayer(files.value))

const levelStore = useAnalysisExplanationsStore()
// 설명이 없는 파일(원래 수준에도 없음)은 수준과 무관하게 원래 안내·설명 요청을 보인다
const levelView = computed(() =>
  file.value?.summary
    ? levelStore.fileView(props.analysisId, file.value.id)
    : { state: 'original', item: null },
)
const shown = computed(() => {
  const f = file.value
  const v = levelView.value
  if (!f || v.state !== 'level') return f
  return {
    ...f,
    role: v.item.role ?? f.role,
    summary: v.item.summary?.text ?? f.summary,
    whyThisWay: v.item.whyThisWay?.text ?? null,
    commonMisconception: v.item.commonMisconception?.text ?? null,
  }
})
const dimmed = computed(() => levelView.value.state === 'pending')
// 고치기·틀렸어요는 원래 글이나 그 수준 글이 보일 때만 (WP-6 AC20·AC24)
const paragraphActive = computed(() => ['original', 'level'].includes(levelView.value.state))

const unselectedList = ref(null)

/** 요청 설명이 끝나면 상세·목록 항목을 고친다 (F-28b AC13). */
// 설명이 끝나면 스크린 리더에 알린다 (요청 영역은 설명이 생기면 사라진다, reviewer 권장)
const explainNotice = ref('')

function onExplained(updated) {
  explainNotice.value = updated.explainStatus === 'DONE' ? 'AI 설명을 받았어요.' : ''
  if (file.value?.id === updated.id) file.value = { ...file.value, ...updated }
  const index = files.value.findIndex((f) => f.id === updated.id)
  if (index !== -1) {
    files.value[index] = {
      ...files.value[index],
      role: updated.role,
      summary: updated.summary,
      explainStatus: updated.explainStatus,
    }
  }
  unselectedList.value?.updateItem(updated)
  // 새 문단에 고치기·신고가 붙게 원래 수준 설명을 다시 읽는다 (WP-6 PR② Codex)
  if (updated.explainStatus === 'DONE') levelStore.refreshOriginal(props.analysisId)
  emit('explained', updated)
}

// WP-5 AC30: 고르지 않은 파일을 분석에 넣으면 목록을 다시 불러 그 파일을 연다. 설명이 필요하면 PENDING이라
// 열린 상세의 "AI 설명 받기"가 F-28b처럼 끝날 때까지 기다린다
function onIncluded(updated) {
  loadFiles()
  emit('selection-changed', updated)
  if (props.selectedFileId === updated.id) loadFile()
  else emit('select', updated.id)
}

// WP-5 AC31 분석에서 빼기: 확인 창 한 번 → PATCH false. 설명·개념 연결·흐름은 그대로 남는다.
// 마지막 1개(409 ANALYSIS_026) 같은 거절은 서버 문구를 보인다
const excludeOpen = ref(false)
const excluding = ref(false)
const excludeError = ref('')
// 빼면 고르지 않은 목록이 바뀌므로 다시 그려 처음 펼칠 때 새로 불러오게 한다
const unselectedKey = ref(0)

async function confirmExclude() {
  const target = file.value
  if (!target) return
  excluding.value = true
  excludeError.value = ''
  try {
    const updated = await updateFileSelected(props.analysisId, target.id, false)
    if (file.value?.id === updated.id) file.value = { ...file.value, ...updated }
    unselectedKey.value++
    loadFiles()
    emit('selection-changed', updated)
  } catch (error) {
    excludeError.value = errorMessage(error)
  } finally {
    excluding.value = false
    excludeOpen.value = false
  }
}

const listLatest = useLatestRequest()
const fileLatest = useLatestRequest()

async function loadFiles() {
  const request = listLatest.begin()
  listLoading.value = true
  listError.value = ''
  try {
    const result = await fetchAnalysisFiles(props.analysisId)
    if (request.isCurrent()) files.value = result
  } catch (error) {
    if (request.isCurrent()) listError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) listLoading.value = false
  }
}

// 목록에서 고른 파일의 상세로 스크롤한다 (F-28b ui 점검). 640px 미만은 상세가 긴 목록 아래에 있어 누른 뒤 보이지 않는다.
// 640px 이상은(UC-5 D1, 1024 → 640) 상세가 화면에 붙어 있으므로(sticky) 스크롤하지 않는다. 주소로 바로 들어온 경우(면접 근거 등)는 건드리지 않는다.
const detailRoot = ref(null)
let scrollAfterLoad = false

function isWide() {
  return typeof window !== 'undefined' && window.matchMedia?.('(min-width: 640px)').matches === true
}

function scrollToDetail() {
  if (!isWide()) detailRoot.value?.scrollIntoView?.({ block: 'start' })
}

// UC-5 D1: 1단에서 상세를 읽은 뒤 목록으로 돌아간다
function backToList() {
  listRoot.value?.scrollIntoView?.({ block: 'start' })
}

function selectFromList(id) {
  if (id === props.selectedFileId) {
    scrollToDetail()
    return
  }
  scrollAfterLoad = true
  emit('select', id)
}

async function loadFile() {
  const fileId = props.selectedFileId
  explainNotice.value = ''
  excludeError.value = ''
  const request = fileLatest.begin()
  file.value = null
  fileError.value = ''
  fileNotFound.value = false
  if (fileId == null) {
    fileLoading.value = false
    return
  }
  fileLoading.value = true
  try {
    const result = await fetchAnalysisFile(props.analysisId, fileId)
    if (request.isCurrent()) {
      file.value = result
      if (scrollAfterLoad) {
        scrollAfterLoad = false
        await nextTick()
        scrollToDetail()
      }
    }
  } catch (error) {
    if (!request.isCurrent()) return
    scrollAfterLoad = false
    if (errorCode(error) === 'ANALYSIS_001') fileNotFound.value = true
    else fileError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) fileLoading.value = false
  }
}

watch(() => props.analysisId, loadFiles, { immediate: true })

const listRoot = ref(null)

watch(
  () => [files.value, props.focusLayer],
  async ([, layer]) => {
    if (!layer) return
    await nextTick()
    const sections = listRoot.value?.querySelectorAll('[data-layer]') ?? []
    const section = [...sections].find((el) => el.dataset.layer === layer)
    section?.scrollIntoView?.({ block: 'start' })
  },
  { flush: 'post' },
)
watch(() => [props.analysisId, props.selectedFileId], loadFile, { immediate: true })
watch(
  () => props.selectionVersion,
  () => {
    unselectedKey.value++
    loadFiles()
    if (props.selectedFileId != null) loadFile()
  },
)
</script>

<template>
  <div class="grid grid-cols-1 items-start gap-6 sm:grid-cols-[minmax(200px,300px)_minmax(0,1fr)]">
    <nav
      ref="listRoot"
      class="flex min-w-0 scroll-mt-16 flex-col gap-4"
      aria-label="파일 목록"
      data-section="file-list"
    >
      <p v-if="listLoading" class="text-text-muted">파일 목록을 불러오는 중…</p>
      <div v-else-if="listError" class="flex flex-col items-start gap-2">
        <p class="text-danger" role="alert">{{ listError }}</p>
        <BaseButton variant="secondary" size="sm" data-action="retry-files" @click="loadFiles">
          다시 시도
        </BaseButton>
      </div>
      <p v-else-if="!files.length" class="text-text-muted">저장된 파일이 없습니다.</p>
      <template v-else>
        <section
          v-for="group in groups"
          :key="group.layer"
          :data-layer="group.layer"
          :data-focused="group.layer === focusLayer ? 'true' : undefined"
        >
          <h3
            class="mb-1 text-sm"
            :class="
              group.layer === focusLayer
                ? 'rounded-sm bg-highlight px-1 font-semibold text-on-highlight'
                : 'text-text-muted'
            "
          >
            {{ group.label }}
          </h3>
          <ul class="flex list-none flex-col gap-1 ps-0">
            <li v-for="item in group.items" :key="item.id">
              <button
                type="button"
                class="flex w-full cursor-pointer flex-col rounded-sm border px-3 py-2 text-left hover:border-border hover:bg-bg"
                :class="
                  item.id === selectedFileId
                    ? 'border-primary bg-primary-soft'
                    : 'border-transparent bg-transparent'
                "
                :data-file-id="item.id"
                :aria-current="item.id === selectedFileId ? 'true' : undefined"
                @click="selectFromList(item.id)"
              >
                <FilePath class="text-sm wrap-anywhere" :path="item.path" />
                <span v-if="item.role" class="text-sm text-text-muted">{{ item.role }}</span>
                <!-- WP-4 AC18: AI가 앞부분만 읽고 설명한 파일 -->
                <BaseBadge v-if="item.truncated" class="mt-1 self-start" data-badge="truncated"
                  >앞부분만 읽음</BaseBadge
                >
                <!-- WP-5 AC36: 분석 때 설명을 만들지 못한 파일 (상세에서 "다시 설명 받기") -->
                <BaseBadge
                  v-if="mine && !item.summary && item.explainStatus !== 'PENDING'"
                  class="mt-1 self-start"
                  data-badge="no-summary"
                  >설명 없음</BaseBadge
                >
                <JobBadge v-if="jobFileIds.includes(item.id)" class="mt-1 self-start" />
              </button>
            </li>
          </ul>
        </section>
      </template>
      <UnselectedFileList
        v-if="!listLoading && !listError && unselectedCount > 0"
        ref="unselectedList"
        :key="unselectedKey"
        :analysis-id="analysisId"
        :count="unselectedCount"
        :selected-file-id="selectedFileId"
        :mine="mine"
        @select="selectFromList"
        @included="onIncluded"
      />
    </nav>

    <article
      ref="detailRoot"
      class="flex min-w-0 scroll-mt-16 flex-col gap-4 sm:sticky sm:top-18 sm:max-h-[calc(100dvh-5.5rem)] sm:overflow-y-auto"
      data-section="file-detail"
    >
      <button
        v-if="selectedFileId != null"
        type="button"
        class="self-start text-sm text-text-muted underline sm:hidden"
        data-action="back-to-list"
        @click="backToList"
      >
        ↑ 목록으로
      </button>
      <p class="sr-only" role="status" data-notice="explained">{{ explainNotice }}</p>
      <p v-if="selectedFileId == null" class="text-text-muted">
        목록에서 파일을 고르면 설명과 코드를 보여 줍니다.
      </p>
      <p v-else-if="fileLoading" class="text-text-muted">파일을 불러오는 중…</p>
      <!-- 남·비회원에게는 선별 밖 파일도 ANALYSIS_001이다 (WP-1 AC3·AC6) -->
      <p v-else-if="fileNotFound && !mine" class="text-text-muted" data-message="file-outside">
        공개 범위 밖 파일이에요
      </p>
      <p v-else-if="fileNotFound" class="text-danger">파일을 찾을 수 없습니다.</p>
      <div v-else-if="fileError" class="flex flex-col items-start gap-2">
        <p class="text-danger" role="alert">{{ fileError }}</p>
        <BaseButton variant="secondary" size="sm" data-action="retry-file" @click="loadFile">
          다시 시도
        </BaseButton>
      </div>
      <template v-else-if="file">
        <header class="flex flex-col gap-1">
          <span
            class="self-start rounded-full bg-primary-soft px-2 text-xs font-semibold text-primary"
          >
            {{ layerLabel(file.layer) }}
          </span>
          <h3 class="text-base"><FilePath class="wrap-anywhere" :path="file.path" /></h3>
          <!-- WP-5 AC31: 분석에 든 파일은 주인이 뺄 수 있다 -->
          <BaseButton
            v-if="mine && file.selected !== false"
            variant="ghost"
            size="sm"
            class="self-start"
            data-action="exclude-file"
            @click="excludeOpen = true"
          >
            분석에서 빼기
          </BaseButton>
          <p v-if="excludeError" class="m-0 text-sm text-danger" role="alert" data-error="exclude">
            {{ excludeError }}
          </p>
          <p v-if="shown.role" class="text-sm text-text-muted" :class="{ 'opacity-60': dimmed }">
            {{ shown.role }}
          </p>
          <p
            v-if="file.truncated"
            class="flex flex-wrap items-center gap-2 text-sm text-text-muted"
          >
            <BaseBadge data-badge="truncated">앞부분만 읽음</BaseBadge>
            <span data-notice="truncated"
              >AI는 앞 {{ (file.aiReadChars ?? 0).toLocaleString('ko-KR') }}자만 읽고
              설명했어요</span
            >
          </p>
        </header>
        <LevelMissingNote v-if="levelView.state === 'missing'" />
        <p v-if="dimmed" class="sr-only" data-state="level-pending">
          이 수준 설명을 만드는 중이라 원래 수준 글을 흐리게 보여요
        </p>
        <!-- WP-5 AC8: 파일 설명은 코드로 확인하지 않은 AI 글이다 -->
        <EvidenceMark v-if="shown.summary" kind="ai" class="text-sm" data-e2e="summary-grade" />
        <ExplanationParagraph
          v-if="shown.summary"
          :analysis-id="analysisId"
          target-type="FILE"
          :target-id="file.id"
          field="summary"
          :fallback="shown.summary"
          :active="paragraphActive"
          :text-class="{ 'opacity-60': dimmed }"
        />
        <template v-else>
          <p class="text-text-muted" data-state="no-summary">
            {{
              file.selected === false
                ? '분석 때 설명하지 않은 파일이에요.'
                : '이 파일은 설명을 만들지 못했습니다.'
            }}
          </p>
          <FileExplainRequest
            v-if="mine"
            :key="file.id"
            :analysis-id="analysisId"
            :file="file"
            @explained="onExplained"
          />
        </template>
        <section
          v-if="shown.whyThisWay"
          class="flex flex-col gap-1"
          :class="{ 'opacity-60': dimmed }"
          data-section="why-this-way"
        >
          <h4 class="text-sm font-semibold text-text-muted">왜 이렇게 썼나요</h4>
          <ExplanationParagraph
            :analysis-id="analysisId"
            target-type="FILE"
            :target-id="file.id"
            field="whyThisWay"
            :fallback="shown.whyThisWay"
            :active="paragraphActive"
          />
        </section>
        <section
          v-if="shown.commonMisconception"
          class="flex flex-col gap-1"
          :class="{ 'opacity-60': dimmed }"
          data-section="common-misconception"
        >
          <h4 class="text-sm font-semibold text-text-muted">흔한 오해</h4>
          <ExplanationParagraph
            :analysis-id="analysisId"
            target-type="FILE"
            :target-id="file.id"
            field="commonMisconception"
            :fallback="shown.commonMisconception"
            :active="paragraphActive"
          />
        </section>
        <CodeViewer
          :content="file.content ?? ''"
          :label="`${file.path} 코드`"
          :highlight="highlight"
          :scroll-ready="!listLoading"
        />
      </template>
    </article>

    <ConfirmDialog
      v-if="mine"
      v-model:open="excludeOpen"
      title="이 파일을 분석에서 뺄까요?"
      message="받은 설명과 개념 연결, 실행 흐름은 그대로 남아요. 나중에 다시 넣을 수 있어요."
      confirm-label="빼기"
      :loading="excluding"
      @confirm="confirmExclude"
    />
  </div>
</template>
