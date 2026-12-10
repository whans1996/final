<script setup>
// 관리자 가입 초대 코드 (O-1a AC13~AC15, #448). 기존 API(WP-3 AC6)에 화면만 더한다.
// 목록(최근 만든 순, 원문 없음)·만들기 폼·만든 직후 원문 한 번 보이기·취소. 승격은 웹에 두지 않는다 (deploy/admin.sh, 결정 ㉘).
// 원문 코드는 패널 상태(created)에만 두고, 닫거나 화면을 떠나면 사라진다.
import { onMounted, reactive, ref } from 'vue'
import {
  createSignupInvite,
  fetchSignupInvites,
  revokeSignupInvite,
} from '@/api/adminSignupInvites'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import FormField from '@/components/common/FormField.vue'

// 서버 SignupInviteRequest와 같은 범위·문구
const LIMITS = {
  label: { max: 50, message: '이름표는 1~50자로 입력하세요.' },
  maxUses: { min: 1, max: 500, message: '최대 사용 수는 1~500입니다.' },
  validDays: { min: 1, max: 30, message: '유효 일수는 1~30일입니다.' },
}

const STATUS = {
  ACTIVE: { label: '사용 가능', tone: 'primary' },
  EXPIRED: { label: '만료', tone: 'neutral' },
  USED_UP: { label: '다 씀', tone: 'neutral' },
  REVOKED: { label: '취소', tone: 'danger' },
}

const COPIED = '복사했습니다'
const COPY_FAILED = '복사하지 못했습니다. 코드를 직접 복사해 주세요.'
const GONE = '이미 없는 코드예요'

const invites = ref([])
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

const form = reactive({ label: '', maxUses: 5, validDays: 7 })
const fieldErrors = reactive({ label: '', maxUses: '', validDays: '' })
const formError = ref('')
const creating = ref(false)

/** 만든 직후의 원문 코드 패널. 닫으면 null */
const created = ref(null)
const copyResult = ref('')

const revokeTarget = ref(null)
const revokeOpen = ref(false)
const revoking = ref(false)
const notice = ref('')

const formatDateTime = (iso) => `${iso.slice(0, 10)} ${iso.slice(11, 16)}`

function statusOf(invite, now = new Date()) {
  if (invite.revoked) return 'REVOKED'
  if (new Date(invite.expiresAt).getTime() <= now.getTime()) return 'EXPIRED'
  if (invite.usedCount >= invite.maxUses) return 'USED_UP'
  return 'ACTIVE'
}

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchSignupInvites({ signal: request.signal })
    if (request.isCurrent()) invites.value = result
  } catch (e) {
    if (request.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function inRange(value, { min, max }) {
  return Number.isInteger(value) && value >= min && value <= max
}

/** 범위 밖이면 칸별 안내를 채우고 null */
function validBody() {
  const label = String(form.label ?? '').trim()
  const maxUses = Number(form.maxUses)
  const validDays = Number(form.validDays)
  fieldErrors.label = label && label.length <= LIMITS.label.max ? '' : LIMITS.label.message
  fieldErrors.maxUses = inRange(maxUses, LIMITS.maxUses) ? '' : LIMITS.maxUses.message
  fieldErrors.validDays = inRange(validDays, LIMITS.validDays) ? '' : LIMITS.validDays.message
  if (fieldErrors.label || fieldErrors.maxUses || fieldErrors.validDays) return null
  return { label, maxUses, validDays }
}

async function create() {
  if (creating.value) return
  formError.value = ''
  const body = validBody()
  if (!body) return
  creating.value = true
  try {
    const invite = await createSignupInvite(body)
    created.value = { code: invite.code, expiresAt: invite.expiresAt, label: invite.label }
    copyResult.value = ''
    // 목록에는 원문을 남기지 않는다 (목록 응답과 같게 code: null)
    invites.value = [{ ...invite, code: null }, ...invites.value]
    form.label = ''
  } catch (e) {
    const details = errorCode(e) === 'COMMON_400' ? errorDetails(e) : {}
    for (const key of Object.keys(fieldErrors)) fieldErrors[key] = details[key] ?? ''
    if (!Object.keys(details).some((key) => key in fieldErrors)) formError.value = errorMessage(e)
  } finally {
    creating.value = false
  }
}

async function copyCode() {
  try {
    if (!navigator.clipboard?.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(created.value.code)
    copyResult.value = COPIED
  } catch {
    copyResult.value = COPY_FAILED
  }
}

function closeCreated() {
  created.value = null
  copyResult.value = ''
}

function askRevoke(invite) {
  revokeTarget.value = invite
  notice.value = ''
  revokeOpen.value = true
}

async function confirmRevoke() {
  const target = revokeTarget.value
  if (!target || revoking.value) return
  revoking.value = true
  try {
    await revokeSignupInvite(target.id)
    invites.value = invites.value.map((i) => (i.id === target.id ? { ...i, revoked: true } : i))
  } catch (e) {
    if (errorCode(e) === 'INVITE_404') {
      notice.value = GONE
      load()
    } else {
      notice.value = errorMessage(e)
    }
  } finally {
    revoking.value = false
    revokeOpen.value = false
    revokeTarget.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="flex flex-col gap-6">
    <header class="flex flex-col gap-2">
      <h1 class="m-0">가입 초대</h1>
      <p class="text-sm text-text-muted">
        가입은 초대 코드로만 됩니다. 코드 원문은 만들 때 한 번만 보이고 서버에는 남지 않아요. 관리자
        승격은 서버에서 <code>deploy/admin.sh</code>로만 합니다.
      </p>
    </header>

    <section class="flex flex-col gap-3" aria-labelledby="create-invite-title">
      <h2 id="create-invite-title" class="m-0 text-base">초대 코드 만들기</h2>
      <form
        class="flex flex-col gap-3 sm:flex-row sm:items-start"
        data-form="create-invite"
        novalidate
        @submit.prevent="create"
      >
        <div class="sm:flex-1">
          <FormField
            label="이름표"
            required
            hint="어디에 나눠 준 코드인지 (1~50자)"
            :error="fieldErrors.label"
            v-slot="{ id, describedBy, invalid, required }"
          >
            <input
              :id="id"
              v-model="form.label"
              type="text"
              maxlength="50"
              data-field="label"
              class="rounded-sm border border-border bg-surface px-3 py-2 text-text"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :required="required"
            />
          </FormField>
        </div>
        <FormField
          label="최대 사용 수"
          required
          hint="1~500"
          :error="fieldErrors.maxUses"
          v-slot="{ id, describedBy, invalid, required }"
        >
          <input
            :id="id"
            v-model="form.maxUses"
            type="number"
            min="1"
            max="500"
            data-field="maxUses"
            class="w-full rounded-sm border border-border bg-surface px-3 py-2 text-text sm:w-32"
            :aria-describedby="describedBy"
            :aria-invalid="invalid"
            :required="required"
          />
        </FormField>
        <FormField
          label="유효 일수"
          required
          hint="1~30일, 그날 23:59까지"
          :error="fieldErrors.validDays"
          v-slot="{ id, describedBy, invalid, required }"
        >
          <input
            :id="id"
            v-model="form.validDays"
            type="number"
            min="1"
            max="30"
            data-field="validDays"
            class="w-full rounded-sm border border-border bg-surface px-3 py-2 text-text sm:w-32"
            :aria-describedby="describedBy"
            :aria-invalid="invalid"
            :required="required"
          />
        </FormField>
        <BaseButton
          type="submit"
          class="sm:mt-6"
          :loading="creating"
          loading-label="만드는 중…"
          data-action="create-invite"
        >
          만들기
        </BaseButton>
      </form>
      <p v-if="formError" role="alert" class="m-0 text-sm text-danger">{{ formError }}</p>

      <div
        v-if="created"
        class="flex flex-col gap-3 rounded-sm border border-dashed border-primary p-4"
        data-role="new-invite-code"
        role="region"
        aria-label="새 초대 코드"
      >
        <div class="flex flex-wrap items-center gap-3">
          <span class="font-semibold">{{ created.label }}</span>
          <code class="text-lg font-bold tracking-[0.15em] select-all">{{ created.code }}</code>
        </div>
        <p class="m-0 text-sm text-text-muted">
          {{ formatDateTime(created.expiresAt) }}까지 쓸 수 있어요. 이 화면을 벗어나면 다시 볼 수
          없어요.
        </p>
        <div class="flex flex-wrap items-center gap-2">
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="copy-invite-code"
            @click="copyCode"
          >
            코드 복사
          </BaseButton>
          <BaseButton
            variant="ghost"
            size="sm"
            data-action="close-invite-code"
            @click="closeCreated"
          >
            닫기
          </BaseButton>
          <span
            v-if="copyResult"
            role="status"
            class="text-sm"
            :class="copyResult === COPIED ? 'text-text-muted' : 'text-danger'"
            data-role="copy-result"
            >{{ copyResult }}</span
          >
        </div>
      </div>
    </section>

    <section class="flex flex-col gap-3" aria-labelledby="invite-list-title">
      <h2 id="invite-list-title" class="m-0 text-base">만든 초대 코드</h2>
      <p v-if="notice" role="status" class="m-0 text-sm text-danger" data-role="invite-notice">
        {{ notice }}
      </p>
      <AsyncState :loading="loading" :error="error" @retry="load">
        <p v-if="!invites.length" class="m-0 text-text-muted" data-empty>
          아직 만든 초대 코드가 없어요
        </p>
        <div v-else class="overflow-x-auto">
          <table class="w-full border-collapse text-sm">
            <thead>
              <tr class="text-left text-text-muted">
                <th scope="col" class="border-b border-border p-2 font-semibold">이름표</th>
                <th scope="col" class="border-b border-border p-2 font-semibold">사용</th>
                <th scope="col" class="border-b border-border p-2 font-semibold">만료</th>
                <th scope="col" class="border-b border-border p-2 font-semibold">상태</th>
                <th scope="col" class="border-b border-border p-2 font-semibold">
                  <span class="sr-only">동작</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="invite in invites" :key="invite.id" :data-invite="invite.id">
                <th scope="row" class="border-b border-border p-2 text-left font-semibold">
                  {{ invite.label }}
                </th>
                <td class="border-b border-border p-2" data-cell="uses">
                  {{ invite.usedCount }} / {{ invite.maxUses }}
                </td>
                <td class="border-b border-border p-2" data-cell="expires">
                  {{ formatDateTime(invite.expiresAt) }}
                </td>
                <td class="border-b border-border p-2">
                  <BaseBadge :tone="STATUS[statusOf(invite)].tone" :data-status="statusOf(invite)">
                    {{ STATUS[statusOf(invite)].label }}
                  </BaseBadge>
                </td>
                <td class="border-b border-border p-2 text-right">
                  <BaseButton
                    v-if="statusOf(invite) === 'ACTIVE'"
                    variant="ghost"
                    size="sm"
                    data-action="revoke-invite"
                    @click="askRevoke(invite)"
                  >
                    취소
                  </BaseButton>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </AsyncState>
    </section>

    <ConfirmDialog
      v-model:open="revokeOpen"
      title="초대 코드 취소"
      :message="
        revokeTarget
          ? `'${revokeTarget.label}' 코드로 더는 가입할 수 없어요. 이미 가입한 회원은 그대로예요.`
          : ''
      "
      confirm-label="취소하기"
      cancel-label="닫기"
      danger
      :loading="revoking"
      @confirm="confirmRevoke"
    />
  </div>
</template>
