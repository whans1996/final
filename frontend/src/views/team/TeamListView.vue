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
import FormField from '@/components/common/FormField.vue'
import TeamCard from '@/components/team/TeamCard.vue'
import TeamForm from '@/components/team/TeamForm.vue'

// UX-1 (AU-1 AC63): 괄호 없는 짧은 문장 두 개
const JOIN_SHARE_HINT =
  '팀원에게는 닉네임·학습 수준·담당 폴더가 보여요. 퀴즈 점수는 팀 합계에만 들어가고, 팀 상세에서 바꿀 수 있어요.'

const TEAM_BENEFITS = [
  '팀원이 만든 폴더를 누가 설명할 수 있는지 보여요',
  '발표에서 막힐 곳을 미리 찾아 함께 공부해요',
  '코드를 만든 사람에게 바로 물어볼 수 있어요',
]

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
  <section class="flex flex-col gap-5 pt-6 pb-8 sm:pt-7">
    <h1 class="m-0 text-xl font-black sm:text-2xl">함께 만든 코드를 함께 이해해요</h1>

    <div class="grid gap-4 lg:grid-cols-[minmax(0,1.4fr)_minmax(0,1fr)] lg:items-start sm:gap-5">
      <div class="flex min-w-0 flex-col gap-4 sm:gap-5" data-section="my-teams">
        <p v-if="loading" class="m-0 rounded-md bg-surface p-5 text-text-muted sm:p-7">
          불러오는 중…
        </p>
        <div
          v-else-if="loadError"
          class="flex flex-wrap items-center gap-3 rounded-md bg-surface p-5 sm:p-7"
        >
          <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
          <BaseButton variant="secondary" data-action="retry" @click="load">다시 시도</BaseButton>
        </div>
        <!-- 아직 팀이 없으면 무엇이 달라지는지 먼저 알린다 -->
        <div
          v-else-if="teams.length === 0"
          class="flex flex-col gap-3 rounded-md bg-surface-2 p-5 sm:p-7"
          data-section="no-team"
        >
          <h2 class="m-0 text-lg font-bold sm:text-[1.5rem]">같이 만든 코드가 있나요?</h2>
          <p class="m-0">아직 속한 팀이 없어요. 팀을 만들거나 초대 코드로 가입해 보세요.</p>
          <ul class="m-0 flex list-none flex-col gap-2 ps-0">
            <li v-for="line in TEAM_BENEFITS" :key="line" class="flex items-start gap-3">
              <span class="mt-2 size-2.5 shrink-0 rounded-full bg-primary" aria-hidden="true" />{{
                line
              }}
            </li>
          </ul>
        </div>
        <template v-else>
          <TeamCard v-for="(team, i) in teams" :key="team.id" :team="team" :featured="i === 0" />
        </template>
      </div>

      <div class="flex min-w-0 flex-col gap-4 sm:gap-5">
        <BaseCard as="section" class="min-w-0">
          <h2 class="m-0 text-lg font-bold">초대 코드로 가입</h2>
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
                class="rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 w-full tracking-widest text-text aria-invalid:ring-2 aria-invalid:ring-danger focus-visible:outline-2 focus-visible:outline-primary"
                @input="onCodeInput"
              />
            </FormField>
            <!-- 가입 전에 팀에 무엇이 보이는지 알린다 (WP-1 AC14). 오류가 나도 남도록 FormField hint가 아니라 따로 둔다 -->
            <p id="join-share-hint" class="m-0 text-sm text-text-muted" data-role="share-hint">
              {{ JOIN_SHARE_HINT }}
            </p>
            <p v-if="joinError" class="m-0 text-danger" role="alert" data-error="form">
              {{ joinError }}
            </p>
            <BaseButton
              type="submit"
              variant="secondary"
              class="w-full"
              :disabled="!joinCode.trim() || joining"
              >가입</BaseButton
            >
            <span
              v-if="!joinCode.trim()"
              class="text-center text-sm text-text-muted"
              data-role="join-disabled-hint"
              >초대 코드를 입력하면 켜져요</span
            >
          </form>
        </BaseCard>

        <BaseCard as="section" class="min-w-0" data-form="create-panel">
          <h2 class="m-0 text-lg font-bold">팀 만들기</h2>
          <TeamForm
            data-form="create"
            submit-label="만들기"
            :busy="creating"
            :field-errors="createFieldErrors"
            :form-error="createError"
            @submit="onCreate"
          />
        </BaseCard>
      </div>
    </div>
  </section>
</template>
