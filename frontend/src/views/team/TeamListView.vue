<script setup>
// SC-22 내 팀 (F-20a AC12·AC13). 내 팀 카드 목록, 팀 만들기, 초대 코드로 가입.
// 가입 입력란 아래에 팀에 보이는 것과 기본 공개 수준을 알린다 (WP-1 AC14).
// `/teams?code=XXXX`로 들어오면 코드 입력란만 미리 채운다 (자동 가입하지 않는다).
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { INVITE_CODE_LENGTH, createTeam, fetchMyTeams, joinTeam } from '@/api/teams'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FormField from '@/components/common/FormField.vue'
import TeamCard from '@/components/team/TeamCard.vue'
import TeamForm from '@/components/team/TeamForm.vue'

// UX-1 (AU-1 AC63): 괄호 없는 짧은 문장 두 개
const JOIN_SHARE_HINT =
  '팀원에게는 닉네임·학습 수준·담당 폴더가 보여요. 퀴즈 점수는 팀 합계에만 들어가고, 팀 상세에서 바꿀 수 있어요.'

const route = useRoute()
const router = useRouter()

const teams = ref([])
const loading = ref(true)
const loadError = ref('')

const creating = ref(false)
const createFieldErrors = ref({})
const createError = ref('')

const joinCode = ref('')
const joining = ref(false)
const joinFieldError = ref('')
const joinError = ref('')

// 공백을 먼저 빼고 8자로 자른다. 입력란에 maxlength를 두지 않는 것은 브라우저가 붙여 넣는 순간 공백을 포함해
// 8자로 잘라 " K7M2QX9P"가 7자 코드가 되기 때문이다 (8자 제한은 이 함수가 맡는다).
function normalizeCode(value) {
  return String(value ?? '')
    .replace(/\s+/g, '')
    .toUpperCase()
    .slice(0, INVITE_CODE_LENGTH)
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    teams.value = await fetchMyTeams()
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)

watch(
  () => route.query.code,
  (code) => {
    if (typeof code === 'string' && code) joinCode.value = normalizeCode(code)
  },
  { immediate: true },
)

/** 400이면 details를 필드별로, 그 밖에는 서버 메시지를 폼 아래에 둔다. */
function splitError(error) {
  const details = errorCode(error) === 'COMMON_400' ? errorDetails(error) : null
  if (details && Object.keys(details).length > 0) return { fields: details, form: '' }
  return { fields: {}, form: errorMessage(error) }
}

async function onCreate(body) {
  creating.value = true
  createFieldErrors.value = {}
  createError.value = ''
  try {
    const { id } = await createTeam(body)
    await router.push(`/teams/${id}`)
  } catch (error) {
    const { fields, form } = splitError(error)
    createFieldErrors.value = fields
    createError.value = form
  } finally {
    creating.value = false
  }
}

function onCodeInput(event) {
  const value = normalizeCode(event.target.value)
  joinCode.value = value
  event.target.value = value
}

async function onJoin() {
  if (!joinCode.value.trim() || joining.value) return
  joining.value = true
  joinFieldError.value = ''
  joinError.value = ''
  try {
    const { teamId } = await joinTeam(joinCode.value)
    await router.push(`/teams/${teamId}`)
  } catch (error) {
    const { fields, form } = splitError(error)
    joinFieldError.value = fields.inviteCode ?? ''
    joinError.value = form || (fields.inviteCode ? '' : errorMessage(error))
  } finally {
    joining.value = false
  }
}
</script>

<template>
  <section class="py-8">
    <h1 class="mb-4">내 팀</h1>

    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" data-action="retry" @click="load">다시 시도</BaseButton>
    </div>
    <EmptyState
      v-else-if="teams.length === 0"
      message="아직 속한 팀이 없어요. 팀을 만들거나 초대 코드로 가입해 보세요."
    />
    <div v-else class="grid grid-cols-[repeat(auto-fill,minmax(min(100%,16rem),1fr))] gap-3">
      <TeamCard v-for="team in teams" :key="team.id" :team="team" />
    </div>

    <div class="mt-8 grid grid-cols-[repeat(auto-fit,minmax(min(100%,20rem),1fr))] gap-4">
      <BaseCard as="section" class="min-w-0" data-form="create-panel">
        <h2 class="text-lg">팀 만들기</h2>
        <TeamForm
          data-form="create"
          submit-label="만들기"
          :busy="creating"
          :field-errors="createFieldErrors"
          :form-error="createError"
          @submit="onCreate"
        />
      </BaseCard>

      <BaseCard as="section" class="min-w-0">
        <h2 class="text-lg">초대 코드로 가입</h2>
        <form class="flex flex-col gap-3" data-form="join" novalidate @submit.prevent="onJoin">
          <FormField
            v-slot="{ id, describedBy, invalid }"
            label="초대 코드"
            :error="joinFieldError"
            data-field="inviteCode"
          >
            <input
              :id="id"
              :value="joinCode"
              name="inviteCode"
              type="text"
              autocomplete="off"
              autocapitalize="characters"
              placeholder="예: K7M2QX9P"
              :aria-describedby="[describedBy, 'join-share-hint'].filter(Boolean).join(' ')"
              :aria-invalid="invalid"
              class="w-full rounded-sm border border-border bg-surface px-3 py-2 tracking-widest text-text aria-invalid:border-danger focus-visible:outline-2 focus-visible:outline-primary"
              @input="onCodeInput"
            />
          </FormField>
          <!-- 가입 전에 팀에 무엇이 보이는지 알린다 (WP-1 AC14). 오류가 나도 남도록 FormField hint가 아니라 따로 둔다 -->
          <p id="join-share-hint" class="m-0 text-sm text-text-muted" data-role="share-hint">
            {{ JOIN_SHARE_HINT }}
          </p>
          <p v-if="joinError" class="text-danger" role="alert" data-error="form">
            {{ joinError }}
          </p>
          <div class="flex items-center justify-end gap-3">
            <span
              v-if="!joinCode.trim()"
              class="text-sm text-text-muted"
              data-role="join-disabled-hint"
              >초대 코드를 입력하면 켜져요</span
            >
            <BaseButton type="submit" :disabled="!joinCode.trim() || joining">가입</BaseButton>
          </div>
        </form>
      </BaseCard>
    </div>
  </section>
</template>
