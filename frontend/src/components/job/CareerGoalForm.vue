<script setup>
// SC-19 내 정보 "희망 직무" (UX-7 AC81·AC82, 이전 WP-8 AC21 DesiredJobForm을 대신함). 채용 직무명 5개 중 하나를 고르고,
// 목표 회사(선택)·채용 공고 본문(5,000자, 선택)을 넣는다. 저장은 PUT /api/users/me/career-goal 하나이고, NCS 직무(역량 지도)는
// 서버가 직무를 바꿀 때 뒤에서 매핑한다. "공고 지우기"는 확인한 뒤 DELETE로 회사·공고만 지운다(직무는 저장 전 선택까지 남음).
// 공고 본문은 본인만 보고 로그·알림·공개 프로필에 나가지 않는다 (AC92). 면접일은 아래 "학습 목표" 절에서 정한다
import { computed, reactive, ref } from 'vue'
import { clearCareerPosting, fetchCareerGoal, saveCareerGoal } from '@/api/career'
import { errorDetails, errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import RowList from '@/components/common/RowList.vue'
import CareerRolePicker from '@/components/job/CareerRolePicker.vue'
import { COMPANY_MAX, POSTING_MAX } from '@/components/job/careerRoles'

defineProps({
  /** AU-1 AC62: 설정 화면의 저장 버튼 하나로 저장하면 이 절의 버튼은 숨긴다 */
  embedded: { type: Boolean, default: false },
})

const emit = defineEmits(['saved'])

const ROLE_REQUIRED = '희망 직무를 골라 주세요.'

const saved = reactive({ jobRole: null, company: '', postingText: '' })
const form = reactive({ jobRole: null, company: '', postingText: '' })

function remember(goal) {
  saved.jobRole = goal?.jobRole ?? null
  saved.company = goal?.company ?? ''
  saved.postingText = goal?.postingText ?? ''
}
function fill(goal) {
  remember(goal)
  Object.assign(form, saved)
}

const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const goal = await fetchCareerGoal()
    if (!request.isCurrent()) return
    fill(goal)
  } catch (e) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}
load()

const saving = ref(false)
const done = ref('')
const saveError = ref('')
const fieldErrors = ref({})

const postingLength = computed(() => form.postingText.length)
const hasSavedPosting = computed(() => !!saved.postingText || !!saved.company)

/** 저장한다. 성공하면 true (AU-1 AC62: 설정 화면의 저장 버튼 하나가 성공 여부를 본다) */
async function onSave() {
  if (saving.value) return false
  done.value = ''
  saveError.value = ''
  fieldErrors.value = {}
  if (!form.jobRole) {
    fieldErrors.value = { jobRole: ROLE_REQUIRED }
    return false
  }
  saving.value = true
  try {
    const goal = await saveCareerGoal({
      jobRole: form.jobRole,
      company: form.company.trim() || null,
      postingText: form.postingText.trim() || null,
    })
    fill(goal)
    done.value = '저장했어요.'
    emit('saved', goal)
    return true
  } catch (e) {
    fieldErrors.value = errorDetails(e)
    saveError.value = errorMessage(e)
    return false
  } finally {
    saving.value = false
  }
}

async function onClearPosting() {
  if (saving.value) return
  const ok = await askConfirm(
    '목표 회사와 채용 공고를 지울까요? 저장한 내용까지 바로 지워지고 되돌릴 수 없어요.',
    { confirmLabel: '지우기' },
  )
  if (!ok || saving.value) return
  done.value = ''
  saveError.value = ''
  saving.value = true
  try {
    const goal = await clearCareerPosting()
    remember(goal)
    // 아직 저장하지 않은 직무 선택은 되돌리지 않는다
    form.company = saved.company
    form.postingText = saved.postingText
    done.value = '공고를 지웠어요.'
    emit('saved', goal)
  } catch (e) {
    saveError.value = errorMessage(e)
  } finally {
    saving.value = false
  }
}

// AU-1 AC62: 설정 화면이 바뀐 절만 저장하도록 바뀜 여부와 저장 함수를 내보낸다
const dirty = computed(
  () =>
    form.jobRole !== saved.jobRole ||
    form.company !== saved.company ||
    form.postingText !== saved.postingText,
)
defineExpose({ dirty, save: onSave })

const INPUT =
  'min-h-13 w-full rounded-[26px] border-0 bg-field px-5 py-3 text-base text-text aria-invalid:ring-2 aria-invalid:ring-danger'
</script>

<template>
  <form
    class="flex min-w-0 scroll-mt-20 flex-col gap-4 rounded-md bg-surface p-5 sm:p-7"
    data-form="desired-job"
    novalidate
    @submit.prevent="onSave"
  >
    <h2 class="m-0 text-lg font-bold">희망 직무</h2>
    <p class="m-0 text-sm text-text-muted">
      고른 직무에 맞춰 대시보드에 "목표 직무 준비도"가 보여요. 공고를 붙여 넣으면 공고가 원하는
      개념과 내 상태를 맞춰 봐요.
    </p>
    <p v-if="saveError" class="m-0 text-danger" role="alert" data-error="desired-job">
      {{ saveError }}
    </p>
    <RowList v-if="loading || loadError" :loading="loading" :error="loadError" @retry="load" />
    <template v-else>
      <div class="grid min-w-0 items-start gap-x-8 gap-y-4 lg:grid-cols-2">
        <fieldset class="m-0 flex flex-col gap-1.5 border-0 p-0" data-field="jobRole">
          <legend class="mb-1.5 text-sm font-semibold">직무</legend>
          <CareerRolePicker v-model="form.jobRole" name="settingsCareerRole" :disabled="saving" />
          <p v-if="fieldErrors.jobRole" class="m-0 text-sm text-danger" data-error="jobRole">
            {{ fieldErrors.jobRole }}
          </p>
        </fieldset>

        <div class="flex min-w-0 flex-col gap-4">
          <FormField
            v-slot="{ id, describedBy, invalid }"
            label="목표 회사 (선택)"
            :error="fieldErrors.company"
            data-field="company"
          >
            <input
              :id="id"
              v-model="form.company"
              name="company"
              type="text"
              :maxlength="COMPANY_MAX"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :class="INPUT"
            />
          </FormField>

          <FormField
            v-slot="{ id, describedBy, invalid }"
            label="채용 공고 (선택)"
            :error="fieldErrors.postingText"
            hint="공고 본문을 붙여 넣어요. 나만 보고, 공개 프로필·알림에는 나가지 않아요."
            data-field="postingText"
          >
            <textarea
              :id="id"
              v-model="form.postingText"
              name="postingText"
              rows="6"
              :maxlength="POSTING_MAX"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :class="INPUT"
            />
          </FormField>
          <p class="m-0 self-end font-num text-sm text-text-muted" data-role="posting-count">
            {{ postingLength.toLocaleString() }} / {{ POSTING_MAX.toLocaleString() }}자
          </p>
          <p class="m-0 text-sm text-text-muted">면접일은 아래 "학습 목표"에서 정해요.</p>
        </div>
      </div>
    </template>

    <p v-if="done" class="m-0 text-success" role="status" data-message="desired-job-saved">
      {{ done }}
    </p>
    <div class="flex flex-wrap items-center gap-3">
      <BaseButton
        v-if="!embedded"
        type="submit"
        variant="secondary"
        :disabled="loading || !!loadError"
        :loading="saving"
        loading-label="저장 중…"
        data-action="save-desired-job"
      >
        희망 직무 저장
      </BaseButton>
      <BaseButton
        v-if="hasSavedPosting"
        variant="danger-outline"
        :disabled="saving"
        data-action="clear-posting"
        @click="onClearPosting"
      >
        공고 지우기
      </BaseButton>
    </div>
  </form>
</template>
