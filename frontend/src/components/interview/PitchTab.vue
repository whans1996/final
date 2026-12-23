<script setup>
// SC-31 "소개·기술 선택" 탭 (I-2 AC14·AC15). NONE이면 안내 + 만들기, PENDING이면 3초마다 다시 조회해 끝나면 멈춘다
// (탭을 떠나면 unmount로 멈춤, 120회(6분) 넘으면 "상태 다시 확인"). 조회는 useLatestRequest로 늦은 응답을 버린다.
// 상태가 바뀔 때마다 부모에 알려 내보내기 버튼(AC16)이 따라가게 한다.
// WP-9 AC40(I7): 30초·2분 소개를 고쳐 저장하면(둘을 함께 보낸다) 고친 글이 보이고 AI 원본은 따로 남는다.
import { computed, onMounted, ref } from 'vue'
import { fetchPitch, requestPitch, resetScript, saveScript } from '@/api/pitches'
import { errorCode, errorMessage } from '@/api/http'
import { PAUSED_NOTE } from '@/utils/aiUsageText'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePolling } from '@/composables/usePolling'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useAuthStore } from '@/stores/auth'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import PitchScriptCard from '@/components/interview/PitchScriptCard.vue'
import TechChoiceList from '@/components/interview/TechChoiceList.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'

const POLL_INTERVAL_MS = 3000
const MAX_PENDING_POLLS = 120

const props = defineProps({
  analysisId: { type: Number, required: true },
})

const emit = defineEmits(['status'])
const auth = useAuthStore()
// AI를 잠시 멈췄으면 FAILED 다시 만들기를 끈다 (WP-2b #383)
const aiUsage = useAiUsageStore()

const pitch = ref(null)
const loading = ref(true)
const loadError = ref('')
const requestError = ref('')
const submitting = ref(false)
const timedOut = ref(false)
let pendingPolls = 0

function apply(result) {
  pitch.value = result
  emit('status', result.status)
}

const latest = useLatestRequest()
const regenerateFailed = ref(false)

// 고친 글 (AC40)
const SHORT_MAX = 600
const LONG_MAX = 3000
const shortText = computed(
  () => pitch.value?.editedScript?.shortScript ?? pitch.value?.content?.shortScript ?? '',
)
const longText = computed(
  () => pitch.value?.editedScript?.longScript ?? pitch.value?.content?.longScript ?? '',
)
// 고친 글은 30초·2분을 한 쌍으로 저장하므로, 배지·원본 보기는 카드마다 AI 원본과 다를 때만 단다
const shortEdited = computed(
  () => pitch.value?.editedScript != null && shortText.value !== pitch.value?.content?.shortScript,
)
const longEdited = computed(
  () => pitch.value?.editedScript != null && longText.value !== pitch.value?.content?.longScript,
)
const savingKind = ref(null)
const saveErrors = ref({ short: '', long: '' })
const resetError = ref('')

async function saveEdited(kind, text) {
  // 30초·2분을 한 쌍으로 덮어쓰므로 저장은 하나씩만 한다. 다음 저장은 앞 저장 결과(shortText·longText)를 함께 보낸다
  if (savingKind.value) return
  savingKind.value = kind
  saveErrors.value = { short: '', long: '' }
  try {
    const result = await saveScript(props.analysisId, {
      shortScript: kind === 'short' ? text : shortText.value,
      longScript: kind === 'long' ? text : longText.value,
    })
    apply(result)
  } catch (error) {
    saveErrors.value = { ...saveErrors.value, [kind]: errorMessage(error) }
  } finally {
    savingKind.value = null
  }
}

// 되돌리기도 저장과 같은 잠금(savingKind = 'reset')을 쓴다. 늦게 온 저장 응답이 지운 글을 되살리지 않게 (Codex 리뷰)
async function resetEdited() {
  if (savingKind.value) return
  savingKind.value = 'reset'
  resetError.value = ''
  try {
    await resetScript(props.analysisId)
    pitch.value = { ...pitch.value, editedScript: null, editedBeforeRegeneration: false }
  } catch (error) {
    resetError.value = errorMessage(error)
  } finally {
    savingKind.value = null
  }
}

async function poll(isCurrent) {
  const request = latest.begin()
  try {
    const result = await fetchPitch(props.analysisId, { signal: request.signal })
    if (!request.isCurrent() || !isCurrent()) return false
    // 다시 만드는 중을 지켜보다 실패로 DONE에 돌아온 때만 안내한다. errorCode는 다음 성공까지 응답에 남아,
    // 조건 없이 보이면 지난 실패가 화면을 열 때마다 나온다 (강사 리뷰 2, InterviewTab 이슈 473과 같음)
    regenerateFailed.value =
      pitch.value?.status === 'PENDING' && result.status === 'DONE' && !!result.errorCode
    apply(result)
    loadError.value = ''
    if (result.status !== 'PENDING') return false
    pendingPolls += 1
    if (pendingPolls >= MAX_PENDING_POLLS) {
      timedOut.value = true
      return false
    }
    return true
  } catch (error) {
    if (!request.isCurrent()) return false
    throw error // 몇 번까지 다시 볼지는 usePolling이 정한다 (강사 리뷰 14)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  // 보일 것이 아직 없으면 첫 실패부터 알리고(뒤에서는 계속 다시 본다), 있으면 멈췄을 때만 알린다
  onError: (error, { stopped }) => {
    if (stopped || !pitch.value) loadError.value = errorMessage(error)
  },
})

function reload() {
  pendingPolls = 0
  timedOut.value = false
  requestError.value = ''
  polling.start()
}

async function create() {
  submitting.value = true
  requestError.value = ''
  try {
    const result = await requestPitch(props.analysisId)
    latest.invalidate()
    apply(result)
    pendingPolls = 0
    timedOut.value = false
    // 방금 받은 응답이 최신이므로 다음 조회는 한 주기 뒤에 한다
    polling.start({ delay: POLL_INTERVAL_MS })
  } catch (error) {
    requestError.value = errorMessage(error)
    // 비상 스위치·하루 상한(WP-2b #383): 사용량을 다시 불러 다시 만들기를 끈다. 멈춤이 확인되면 다시 만들기 자리에
    // 같은 안내가 보이므로 서버 문구를 비운다 (사용량을 못 불러오면 서버 문구를 그대로 둔다)
    if (errorCode(error) === 'LLM_001') {
      await aiUsage.refresh()
      if (aiUsage.isPaused()) requestError.value = ''
    }
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  reload()
  aiUsage.load()
})
</script>

<template>
  <div class="flex min-w-0 flex-col gap-5" data-section="pitch">
    <div
      v-if="requestError"
      class="flex flex-col items-start gap-3 rounded-md bg-danger-soft p-5"
      role="alert"
      data-error="request"
    >
      <p class="text-danger">{{ requestError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="reload">
        다시 시도
      </BaseButton>
    </div>

    <AsyncState :loading="loading && !pitch" :error="pitch ? '' : loadError" @retry="reload">
      <template v-if="pitch">
        <div
          v-if="loadError"
          class="flex flex-col items-start gap-3 rounded-md bg-danger-soft p-5"
          role="alert"
          data-error="load"
        >
          <p class="text-danger">{{ loadError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-poll" @click="reload">
            다시 시도
          </BaseButton>
        </div>

        <div
          v-if="pitch.status === 'NONE'"
          class="flex flex-col items-start gap-5"
          data-state="none"
        >
          <p class="text-text-muted">
            이 프로젝트 코드로 30초·2분 소개와 기술 선택 이유를 만들어요. 기술마다 근거 코드를 함께
            보여 드려요.
          </p>
          <BaseButton :loading="submitting" data-action="create" @click="create">
            소개 자료 만들기
          </BaseButton>
        </div>

        <div
          v-else-if="pitch.status === 'PENDING'"
          class="flex flex-col items-start gap-4"
          data-state="pending"
        >
          <WayBuddy :size="124" prop="scarf" pose="tilt" mood="think" />
          <p role="status" class="m-0 text-xl font-bold">소개 자료를 만드는 중이에요…</p>
          <template v-if="timedOut">
            <p class="text-warning" data-message="timeout">예상보다 오래 걸리고 있어요.</p>
            <BaseButton variant="secondary" size="sm" data-action="recheck" @click="reload">
              상태 다시 확인
            </BaseButton>
          </template>
        </div>

        <div
          v-else-if="pitch.status === 'FAILED'"
          class="flex flex-col items-start gap-5"
          data-state="failed"
        >
          <p class="text-danger">{{ pitch.errorMessage }}</p>
          <BaseButton
            :loading="submitting"
            :disabled="aiUsage.isPaused()"
            data-action="retry-failed"
            @click="create"
          >
            다시 만들기
          </BaseButton>
          <p v-if="aiUsage.isPaused()" class="text-text-muted" data-message="paused">
            {{ PAUSED_NOTE }}
          </p>
        </div>

        <template v-else-if="pitch.status === 'DONE' && pitch.content">
          <div class="flex flex-wrap items-center gap-x-4 gap-y-3" data-state="done">
            <h2 class="m-0 me-auto text-xl leading-tight font-black">
              이 프로젝트를 소개해 주세요
            </h2>
            <BaseButton
              variant="secondary"
              size="sm"
              :loading="submitting"
              :disabled="pitch.regenerationsLeft <= 0"
              data-action="regenerate"
              @click="create"
            >
              다시 만들기 (남은 {{ pitch.regenerationsLeft }}회)
            </BaseButton>
            <p
              v-if="pitch.regenerationsLeft <= 0"
              class="text-sm text-text-muted"
              data-message="no-regenerations"
            >
              다시 만들기 횟수를 모두 썼어요.
            </p>
          </div>
          <p
            v-if="regenerateFailed && pitch.errorMessage"
            class="m-0 rounded-md bg-warning-soft px-5 py-4"
            role="status"
            data-message="regenerate-failed"
          >
            {{ pitch.errorMessage }} 이전 소개 자료를 그대로 두었어요.
          </p>
          <p
            v-if="pitch.editedBeforeRegeneration"
            class="m-0 text-sm text-text-muted"
            role="status"
            data-message="regenerated-after-edit"
          >
            AI 원본이 새로 만들어졌어요. 고친 글은 그대로예요.
          </p>
          <p v-if="resetError" class="m-0 text-sm text-danger" role="alert" data-error="reset">
            {{ resetError }}
          </p>
          <div
            class="grid grid-cols-1 items-start gap-5 lg:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]"
          >
            <PitchScriptCard
              title="30초 소개"
              :text="shortText"
              :original="pitch.content.shortScript"
              :edited="shortEdited"
              :max="SHORT_MAX"
              :saving="savingKind === 'short'"
              :locked="savingKind !== null && savingKind !== 'short'"
              :save-error="saveErrors.short"
              :draft-key="`vibenote.pitch.${auth.user?.id ?? 0}.${analysisId}.short`"
              data-script-card="short"
              @save="saveEdited('short', $event)"
              @reset="resetEdited"
            />
            <PitchScriptCard
              title="2분 소개"
              :text="longText"
              :original="pitch.content.longScript"
              :edited="longEdited"
              :max="LONG_MAX"
              :saving="savingKind === 'long'"
              :locked="savingKind !== null && savingKind !== 'long'"
              :save-error="saveErrors.long"
              :draft-key="`vibenote.pitch.${auth.user?.id ?? 0}.${analysisId}.long`"
              data-script-card="long"
              @save="saveEdited('long', $event)"
              @reset="resetEdited"
            />
          </div>
          <section class="flex flex-col gap-2 border-t-2 border-border pt-6">
            <h3 class="text-lg font-bold">기술 선택 이유</h3>
            <TechChoiceList :choices="pitch.content.techChoices" :analysis-id="analysisId" />
          </section>
        </template>
      </template>
    </AsyncState>
  </div>
</template>
