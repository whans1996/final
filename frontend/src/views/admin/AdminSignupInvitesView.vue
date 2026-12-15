<script setup>
// 관리자 가입 초대 코드 (O-1a AC13~AC15, #448). 기존 API(WP-3 AC6)에 화면만 더한다.
// 목록(최근 만든 순, 원문 없음)·만들기 폼·만든 직후 원문 한 번 보이기·취소. 승격은 웹에 두지 않는다 (deploy/admin.sh, 결정 ㉘).
// 원문 코드는 패널 상태(created)에만 두고, 닫거나 화면을 떠나면 사라진다.
// NU-1h AC-H3 (시안 Q-Settings-Admin "가입 초대"): 만들기 폼 카드 + 1px 선 표. 연출은 하나 — 새 코드에 형광펜(TextHighlighter)을
// 한 번 칠한다 (형광펜은 "지금" 만든 코드에만, 동작 줄이기면 칠한 채).
import { formatDateTime } from '@/utils/dateFormat'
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
import TextHighlighter from '@/components/motion/TextHighlighter.vue'

// 서버 SignupInviteRequest와 같은 범위·문구
const LIMITS = {
  label: { max: 50, message: '이름표는 1~50자로 입력하세요.' },
  maxUses: { min: 1, max: 500, message: '최대 사용 수는 1~500이에요.' },
  validDays: { min: 1, max: 30, message: '유효 일수는 1~30일이에요.' },
}

const STATUS = {
  ACTIVE: { label: '사용 가능', tone: 'primary' },
  EXPIRED: { label: '만료', tone: 'neutral' },
  USED_UP: { label: '다 씀', tone: 'neutral' },
  REVOKED: { label: '취소', tone: 'danger' },
}

const COPIED = '복사했어요'
const COPY_FAILED = '복사하지 못했어요. 코드를 직접 복사해 주세요.'
const GONE = '이미 없는 코드예요'

// 시안 표: 둥근 1px 선 상자, 머리 줄은 surface-2 바탕의 작은 글자
const HEAD = 'bg-surface-2 px-5 py-2.5 text-left text-xs font-semibold text-text-muted'
const CELL = 'border-t border-border px-5 py-3'
const INPUT =
  'w-full rounded-sm border border-border-input bg-surface px-3 py-2 text-base text-text aria-invalid:border-danger'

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
      <h1 class="m-0 text-2xl">가입 초대</h1>
      <p class="m-0 max-w-[44em] text-base text-text-muted">
        가입은 초대 코드로만 돼요. 코드 원문은 만들 때 한 번만 보이고 서버에는 남지 않아요. 관리자
        승격은 서버에서
        <code class="rounded-sm bg-surface-2 px-1.5 py-px font-mono text-sm">deploy/admin.sh</code
        >로만 해요.
      </p>
    </header>

    <section
      class="flex flex-col gap-[18px] rounded-md border border-border bg-surface px-5 py-6 shadow-1 sm:px-8 sm:py-7 dark:bg-surface-raised"
      aria-labelledby="create-invite-title"
    >
      <h2 id="create-invite-title" class="m-0 text-lg">초대 코드 만들기</h2>
      <form
        class="flex flex-col gap-[18px]"
        data-form="create-invite"
        novalidate
        @submit.prevent="create"
      >
        <div class="grid grid-cols-1 items-start gap-4 sm:grid-cols-[2fr_1fr_1fr]">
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
              :class="INPUT"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :required="required"
            />
          </FormField>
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
              :class="[INPUT, 'font-num']"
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
              :class="[INPUT, 'font-num']"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :required="required"
            />
          </FormField>
        </div>
        <BaseButton
          type="submit"
          class="self-start"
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
        class="flex flex-col gap-4 rounded-md border-[1.5px] border-evidence bg-primary-soft px-5 py-5 sm:flex-row sm:items-center"
        data-role="new-invite-code"
        role="region"
        aria-label="새 초대 코드"
      >
        <div class="flex min-w-0 flex-col gap-1">
          <span class="text-sm font-semibold">{{ created.label }}</span>
          <!-- NU-1h AC-H3 연출: 새 코드에 형광펜을 한 번 칠한다 -->
          <TextHighlighter
            as="code"
            :delay="250"
            class="self-start rounded-sm font-mono text-xl font-bold tracking-[0.06em] break-all select-all"
            data-role="new-invite-code-text"
            >{{ created.code }}</TextHighlighter
          >
        </div>
        <div class="flex min-w-0 flex-1 flex-col gap-2">
          <p class="m-0 text-sm">
            <b>{{ formatDateTime(created.expiresAt) }}</b>까지 쓸 수 있어요. 이 화면을 벗어나면 다시
            볼 수 없어요.
          </p>
          <span
            v-if="copyResult"
            role="status"
            class="text-sm font-bold"
            :class="copyResult === COPIED ? 'text-success' : 'text-danger'"
            data-role="copy-result"
            >{{ copyResult }}</span
          >
        </div>
        <div class="flex shrink-0 flex-wrap items-center gap-2">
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
        </div>
      </div>
    </section>

    <section class="mt-2 flex flex-col gap-3" aria-labelledby="invite-list-title">
      <h2 id="invite-list-title" class="m-0 text-lg">만든 초대 코드</h2>
      <p v-if="notice" role="status" class="m-0 text-sm text-danger" data-role="invite-notice">
        {{ notice }}
      </p>
      <AsyncState :loading="loading" :error="error" @retry="load">
        <p v-if="!invites.length" class="m-0 text-text-muted" data-empty>
          아직 만든 초대 코드가 없어요
        </p>
        <div v-else class="overflow-x-auto rounded-md border border-border bg-surface">
          <table class="w-full border-collapse text-sm">
            <thead>
              <tr>
                <th scope="col" :class="HEAD">이름표</th>
                <th scope="col" :class="HEAD">사용</th>
                <th scope="col" :class="HEAD">만료</th>
                <th scope="col" :class="HEAD">상태</th>
                <th scope="col" :class="HEAD">
                  <span class="sr-only">동작</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="invite in invites" :key="invite.id" :data-invite="invite.id">
                <th scope="row" :class="CELL" class="text-left text-base font-bold">
                  {{ invite.label }}
                </th>
                <td :class="CELL" class="font-num" data-cell="uses">
                  {{ invite.usedCount }} / {{ invite.maxUses }}
                </td>
                <td :class="CELL" class="font-num" data-cell="expires">
                  {{ formatDateTime(invite.expiresAt) }}
                </td>
                <td :class="CELL">
                  <BaseBadge :tone="STATUS[statusOf(invite)].tone" :data-status="statusOf(invite)">
                    {{ STATUS[statusOf(invite)].label }}
                  </BaseBadge>
                </td>
                <td :class="CELL" class="text-right">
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
