<script setup>
// SC-19 내 정보 수정·탈퇴 (F-03 AC10). 저장하면 헤더 닉네임·수준(store)에 바로 반영한다.
// WP-13b AC6: 절 순서 프로필(정보 수정·희망 직무·학습 목표 WP-7 AC25) → 비밀번호 변경 → 로그인 기기 → 알림 → 탈퇴. 탈퇴는 ConfirmDialog(danger)로 한 번 더 묻는다.
// NU-1h AC-H3 (시안 Q-Settings-Admin "설정"): 1024 이상은 왼쪽 목차 + 오른쪽 설정 카드. 연출은 하나 — 목차 길 위를 점이 미끄러져
// 지금 절을 가리킨다(목차를 누르거나 스크롤해 지금 절이 바뀔 때만). 동작 줄이기면 미끄러지지 않고 바로 옮겨 간다.
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import FormField from '@/components/common/FormField.vue'
import PasswordInput from '@/components/common/PasswordInput.vue'
import CareerGoalForm from '@/components/job/CareerGoalForm.vue'
import LearningGoalSection from '@/components/settings/LearningGoalSection.vue'
import NotificationSettingsSection from '@/components/settings/NotificationSettingsSection.vue'
import PasswordChangeSection from '@/components/settings/PasswordChangeSection.vue'
import SessionSection from '@/components/settings/SessionSection.vue'
import MotionSettingSection from '@/components/settings/MotionSettingSection.vue'
import { fetchMe, updateMe, withdraw } from '@/api/users'
import { errorDetails, errorMessage } from '@/api/http'
import { BIO_MAX, LEVELS, validateProfile } from '@/utils/authValidation'
import { useReducedMotion } from '@/composables/useReducedMotion'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const loading = ref(true)
const loadError = ref('')
const email = ref('')
const learningGoal = reactive({ dailyGoal: 3, targetDate: null }) // WP-7 AC25 (따로 저장)

const form = reactive({ nickname: '', bio: '', level: '' })
const fieldErrors = ref({})
const formError = ref('')
const saved = ref(false)
const saving = ref(false)

const leave = reactive({ password: '', confirmed: false })
const leaveErrors = ref({})
const leaveError = ref('')
const leaving = ref(false)
const leaveDialogOpen = ref(false)
const canLeave = computed(() => !!leave.password && leave.confirmed && !leaving.value)

const TEAM_NOTICE = '팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제돼요.'

// 시안 설정 카드 (각 절 부품과 같은 모양)
const CARD = 'flex min-w-0 scroll-mt-20 flex-col gap-4 rounded-md bg-surface p-5 sm:p-7'
const INPUT =
  'rounded-[26px] border-0 bg-field px-5 py-2 min-h-13 w-full text-base text-text aria-invalid:ring-2 aria-invalid:ring-danger disabled:bg-surface-2 disabled:text-text-muted'

// 목차 (NU-1h AC-H3). 알림 절 id는 알림 종 드롭다운 링크(#notifications, WP-13b AC16)와 같다
const TOC = [
  { id: 'settings-profile', label: '정보 수정' },
  { id: 'settings-job', label: '희망 직무' },
  { id: 'settings-goal', label: '학습 목표' },
  { id: 'settings-password', label: '비밀번호 변경' },
  { id: 'settings-sessions', label: '로그인 기기' },
  { id: 'notifications', label: '알림' },
  { id: 'settings-motion', label: '움직임 줄이기' }, // FR-1d AC43
  { id: 'settings-withdraw', label: '회원 탈퇴', danger: true },
]
const TOC_STEP = 52 // 목차 한 줄 높이(px). 점은 줄마다 이만큼 내려간다

const reduced = useReducedMotion()
const currentSection = ref(TOC[0].id)
const currentIndex = computed(() =>
  Math.max(
    0,
    TOC.findIndex((t) => t.id === currentSection.value),
  ),
)
const tocMotion = computed(() =>
  reduced.value ? 'none' : 'transform 0.45s var(--vn-ease), height 0.45s var(--vn-ease)',
)

// 목차를 눌러 스크롤하는 동안에는 IO 갱신을 무시한다 (스크롤이 끝난 뒤 앞 절이 골라져 점이 되돌아가지 않게).
// scrollend가 있으면 그때 풀고, 없으면 짧은 시간 뒤 푼다. scrollend가 안 오는 경우(이미 그 자리)를 위해 안전 시간도 둔다.
const SCROLL_LOCK_MS = 800
const SCROLL_LOCK_SAFETY_MS = 3000
let scrollLocked = false
let scrollLockTimer = null
function releaseScrollLock() {
  scrollLocked = false
  clearTimeout(scrollLockTimer)
  scrollLockTimer = null
  window.removeEventListener('scrollend', releaseScrollLock)
}
function lockScrollSpy() {
  releaseScrollLock()
  scrollLocked = true
  const hasScrollEnd = 'onscrollend' in window
  if (hasScrollEnd) window.addEventListener('scrollend', releaseScrollLock, { once: true })
  scrollLockTimer = setTimeout(
    releaseScrollLock,
    hasScrollEnd ? SCROLL_LOCK_SAFETY_MS : SCROLL_LOCK_MS,
  )
}

function goToSection(id) {
  currentSection.value = id
  lockScrollSpy()
  document.getElementById(id)?.scrollIntoView?.({
    behavior: reduced.value ? 'auto' : 'smooth',
    block: 'start',
  })
}

// 문서 바닥에 닿았는지 (스크롤할 수 있는 문서에서만). 바닥이면 짧은 마지막 절(알림·탈퇴)이 위쪽 40%에 못 들어와도 마지막 절을 고른다
function atDocumentBottom() {
  const doc = document.documentElement
  if (doc.scrollHeight <= window.innerHeight) return false
  return window.innerHeight + window.scrollY >= doc.scrollHeight - 2
}

// 스크롤로 지금 절이 바뀌면 점도 따라간다 (화면 위쪽 40% 안에 든 절 중 목차 순서로 첫 절)
let spy = null
const visible = new Set()
function watchSections() {
  spy?.disconnect()
  visible.clear()
  if (typeof window === 'undefined' || !window.IntersectionObserver) return
  spy = new window.IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) visible.add(entry.target.id)
        else visible.delete(entry.target.id)
      }
      if (scrollLocked) return
      if (atDocumentBottom()) {
        currentSection.value = TOC.at(-1).id
        return
      }
      const first = TOC.find((t) => visible.has(t.id))
      if (first) currentSection.value = first.id
    },
    { rootMargin: '0px 0px -60% 0px' },
  )
  for (const { id } of TOC) {
    const el = document.getElementById(id)
    if (el) spy.observe(el)
  }
}
onBeforeUnmount(() => {
  spy?.disconnect()
  releaseScrollLock()
})

function fillForm(me) {
  email.value = me.email
  form.nickname = me.nickname
  form.bio = me.bio ?? ''
  form.level = me.level
  learningGoal.dailyGoal = me.dailyGoal ?? 3
  learningGoal.targetDate = me.targetDate ?? null
}

// UC-9 U14: 불러오기 실패면 "다시 시도"로 다시 부른다
async function loadMe() {
  loading.value = true
  loadError.value = ''
  try {
    fillForm(await fetchMe())
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(loadMe)

watch(loading, async (isLoading) => {
  if (isLoading || loadError.value) return
  await nextTick()
  watchSections()
  goToHash()
})

// UX-17 AC39: "알림 설정"(#notifications) 같은 링크는 이동할 때 아직 불러오는 중이라 절이 없다. 그린 뒤에 간다
function goToHash() {
  const id = route.hash.slice(1)
  if (TOC.some((t) => t.id === id)) goToSection(id)
}
watch(
  () => route.hash,
  () => {
    if (!loading.value && !loadError.value) goToHash()
  },
)

/** 정보 수정을 저장한다. 성공하면 true (AU-1 AC62: 실패하면 저장 버튼 하나가 나머지 절을 저장하지 않는다) */
async function onSave() {
  formError.value = ''
  saved.value = false
  fieldErrors.value = validateProfile(form)
  if (Object.keys(fieldErrors.value).length > 0) return false

  saving.value = true
  try {
    const me = await updateMe({ nickname: form.nickname.trim(), bio: form.bio, level: form.level })
    fillForm(me)
    auth.updateUser({ nickname: me.nickname, level: me.level })
    saved.value = true
    return true
  } catch (error) {
    fieldErrors.value = errorDetails(error)
    if (Object.keys(fieldErrors.value).length === 0) formError.value = errorMessage(error)
    return false
  } finally {
    saving.value = false
  }
}

// AU-1 AC62: 저장 버튼 하나. 정보 수정은 늘 저장하고, 희망 직무·학습 목표는 바뀌었을 때만 저장한다.
// 정보 수정이 실패하면(입력 오류·서버 오류) 나머지도 저장하지 않는다: 일부만 저장되면 무엇이 저장됐는지 알기 어렵다
const jobForm = ref(null)
const goalForm = ref(null)
const savingAll = ref(false)
async function saveAll() {
  if (savingAll.value) return
  savingAll.value = true
  try {
    if (!(await onSave())) return
    // "저장했어요"는 바꾼 절까지 모두 저장됐을 때만 남긴다 (실패한 절은 그 절에 오류를 보인다, Codex #549)
    let ok = true
    if (jobForm.value?.dirty) ok = (await jobForm.value.save()) && ok
    if (goalForm.value?.dirty) ok = (await goalForm.value.save()) && ok
    if (!ok) saved.value = false
  } finally {
    savingAll.value = false
  }
}

function askWithdraw() {
  if (!canLeave.value) return
  leaveDialogOpen.value = true
}

async function onWithdraw() {
  if (!canLeave.value) return
  leaveErrors.value = {}
  leaveError.value = ''
  leaving.value = true
  try {
    await withdraw(leave.password)
  } catch (error) {
    leaveErrors.value = errorDetails(error)
    if (!leaveErrors.value.password) leaveError.value = errorMessage(error)
    leaving.value = false
    // 오류는 폼(비밀번호 칸 아래·폼 위)에 보이므로 확인창을 닫는다
    leaveDialogOpen.value = false
    return
  }
  leaving.value = false
  leaveDialogOpen.value = false
  // 서버가 refresh 쿠키와 모든 기기의 토큰을 이미 폐기했으므로 이 기기의 상태만 비운다
  auth.clear()
  await router.push({ name: 'home' })
}
</script>

<template>
  <!-- 제목은 메뉴·탭 제목과 같은 h1설정</h1> 그대로 두고(UC-9 AC9 원문 검사), 시안 크기는 감싼 곳에서 준다 -->
  <section class="flex min-w-0 flex-col pt-6 pb-8 sm:pt-7">
    <h1 class="m-0 text-xl font-black sm:text-2xl">설정</h1>
    <p class="m-0 mt-1 text-text-muted">계정 정보, 학습 수준·목표, 알림을 바꿔요.</p>
    <p v-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="mt-6 flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" data-action="retry-load" @click="loadMe">
        다시 시도
      </BaseButton>
    </div>

    <div v-else class="mt-5 lg:grid lg:grid-cols-[180px_minmax(0,1fr)] lg:gap-8">
      <!-- NU-1h AC-H3 목차: 길(선) 위를 점이 미끄러져 지금 절을 가리킨다. 1024 미만은 숨긴다 -->
      <nav
        class="sticky top-20 hidden self-start ps-6 lg:block"
        aria-label="설정 목차"
        data-role="settings-toc"
      >
        <span
          class="absolute top-[22px] left-[7px] w-[3px] rounded-full bg-border"
          :style="{ height: `${(TOC.length - 1) * TOC_STEP}px` }"
          aria-hidden="true"
        />
        <span
          class="absolute top-[22px] left-[7px] w-[3px] rounded-full bg-primary"
          :style="{ height: `${currentIndex * TOC_STEP}px`, transition: tocMotion }"
          aria-hidden="true"
          data-role="toc-fill"
        />
        <span
          class="absolute top-4 left-0.5 size-[13px] rounded-full bg-primary ring-[5px] ring-primary-soft"
          :style="{
            transform: `translateY(${currentIndex * TOC_STEP}px)`,
            transition: tocMotion,
          }"
          aria-hidden="true"
          data-role="toc-dot"
        />
        <a
          v-for="item in TOC"
          :key="item.id"
          :href="`#${item.id}`"
          :aria-current="currentSection === item.id ? 'true' : undefined"
          class="flex h-[52px] items-center ps-2 text-sm no-underline hover:text-text aria-[current=true]:font-bold"
          :class="
            item.danger
              ? 'text-danger'
              : currentSection === item.id
                ? 'text-text'
                : 'text-text-muted'
          "
          :data-toc="item.id"
          @click.prevent="goToSection(item.id)"
          >{{ item.label }}</a
        >
      </nav>

      <div class="grid min-w-0 items-start gap-4 sm:gap-5 min-[1240px]:grid-cols-2! [&>*]:min-w-0">
        <form
          id="settings-profile"
          :class="CARD"
          class="min-[1240px]:col-span-2"
          data-form="profile"
          novalidate
          @submit.prevent="saveAll"
        >
          <h2 class="m-0 text-lg font-bold">정보 수정</h2>
          <p v-if="formError" class="m-0 text-danger" role="alert">{{ formError }}</p>

          <div class="grid items-start gap-4 sm:grid-cols-2">
            <FormField v-slot="{ id }" label="이메일" data-field="email">
              <input :id="id" :value="email" name="email" type="email" disabled :class="INPUT" />
            </FormField>

            <FormField
              v-slot="{ id, describedBy, invalid }"
              label="닉네임"
              :error="fieldErrors.nickname"
              hint="2~20자, 한글·영문·숫자·_"
              data-field="nickname"
            >
              <input
                :id="id"
                v-model="form.nickname"
                name="nickname"
                type="text"
                autocomplete="nickname"
                :aria-describedby="describedBy"
                :aria-invalid="invalid"
                :class="INPUT"
              />
            </FormField>
          </div>

          <FormField
            v-slot="{ id, describedBy, invalid }"
            label="소개"
            :error="fieldErrors.bio"
            :hint="`${form.bio.trim().length} / ${BIO_MAX}`"
            data-field="bio"
          >
            <textarea
              :id="id"
              v-model="form.bio"
              name="bio"
              rows="2"
              :aria-describedby="describedBy"
              :aria-invalid="invalid"
              :class="[INPUT, 'resize-y']"
            ></textarea>
          </FormField>

          <!-- 수준 고르기는 설명이 붙은 라디오 카드 묶음이라 FormField 대신 fieldset으로 둔다 (CD-1b AC8). 시안: 640 이상 3열 -->
          <fieldset class="m-0 flex flex-col gap-2 border-0 p-0" data-field="level">
            <legend class="p-0 text-sm font-semibold">내 학습 수준</legend>
            <p class="m-0 text-sm text-text-muted">새로 요청하는 분석 설명의 기본 난이도가 돼요.</p>
            <!-- AU-1 AC49: 1024에서 글자가 세로로 쌓이지 않게 카드 최소 폭 200px(좁으면 세로), 한글은 단어 단위로 -->
            <div
              class="grid grid-cols-[repeat(auto-fit,minmax(200px,1fr))] gap-2.5 break-keep"
              data-role="level-cards"
            >
              <label
                v-for="item in LEVELS"
                :key="item.value"
                class="grid cursor-pointer grid-cols-[20px_1fr] content-start items-start gap-x-3 gap-y-1 rounded-[22px] bg-field px-5 py-4 transition-colors hover:bg-primary-soft has-checked:ring-3 has-checked:ring-primary has-checked:ring-inset has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
              >
                <input
                  v-model="form.level"
                  type="radio"
                  name="level"
                  :value="item.value"
                  class="m-0 mt-1 size-5 accent-primary"
                />
                <strong class="text-base">{{ item.label }}</strong>
                <span class="col-start-2 text-sm text-text-muted">{{ item.description }}</span>
              </label>
            </div>
            <p v-if="fieldErrors.level" class="m-0 text-sm text-danger" data-error="level">
              {{ fieldErrors.level }}
            </p>
          </fieldset>
        </form>

        <!-- UX-7 AC81·AC82: 희망 직무는 채용 직무명 + 목표 회사·채용 공고 (NCS 직무는 서버가 뒤에서 매핑) -->
        <CareerGoalForm id="settings-job" ref="jobForm" class="min-[1240px]:col-span-2" embedded />
        <LearningGoalSection
          id="settings-goal"
          ref="goalForm"
          class="min-[1240px]:col-span-2"
          embedded
          :daily-goal="learningGoal.dailyGoal"
          :target-date="learningGoal.targetDate"
          @saved="
            Object.assign(learningGoal, {
              dailyGoal: $event.dailyGoal,
              targetDate: $event.targetDate,
            })
          "
        />

        <!-- AU-1 AC62: 정보 수정·희망 직무·학습 목표를 한 번에 저장하는 버튼 하나 (화면 아래에 붙어 따라온다) -->
        <div
          class="sticky bottom-3 z-10 flex flex-wrap items-center gap-3 rounded-md bg-surface-2 px-5 py-3 shadow-2 after:absolute after:inset-x-0 after:top-full after:h-4 after:bg-bg after:content-[''] max-lg:bottom-20 min-[1240px]:col-span-2"
          data-role="settings-save-bar"
        >
          <BaseButton
            :loading="savingAll"
            loading-label="저장 중…"
            data-action="save-settings"
            @click="saveAll"
          >
            저장하기
          </BaseButton>
          <span class="text-sm text-text-muted"
            >정보 수정·희망 직무·학습 목표 중 바뀐 것을 저장해요</span
          >
          <p
            v-if="saved"
            class="m-0 font-bold text-success"
            data-message="profile-saved"
            role="status"
          >
            저장했어요.
          </p>
        </div>

        <PasswordChangeSection id="settings-password" />
        <SessionSection id="settings-sessions" />
        <NotificationSettingsSection />
        <MotionSettingSection id="settings-motion" />

        <form
          id="settings-withdraw"
          :class="CARD"
          class="min-[1240px]:col-span-2"
          data-form="withdraw"
          novalidate
          @submit.prevent="askWithdraw"
        >
          <h2 class="m-0 text-lg font-bold text-danger">회원 탈퇴</h2>
          <p class="m-0 text-base" data-role="withdraw-notice">
            탈퇴하면 이메일·닉네임·소개가 지워지고 모든 기기에서 로그아웃돼요. 내 분석(업로드한
            코드와 결과)은 모두 삭제돼요. {{ TEAM_NOTICE }} 작성한 글과 댓글은 "탈퇴한 사용자"로
            남아요.
          </p>
          <p v-if="leaveError" class="m-0 text-danger" role="alert">{{ leaveError }}</p>

          <FormField
            v-slot="{ id, describedBy, invalid }"
            label="현재 비밀번호"
            :error="leaveErrors.password"
            data-field="withdraw-password"
          >
            <PasswordInput
              :id="id"
              v-model="leave.password"
              name="withdraw-password"
              autocomplete="current-password"
              :described-by="describedBy"
              :invalid="invalid"
            />
          </FormField>

          <label class="flex min-h-11 cursor-pointer items-start gap-3 py-2.5 text-base">
            <input
              v-model="leave.confirmed"
              type="checkbox"
              name="withdraw-confirm"
              class="m-0 mt-1 size-[22px] shrink-0 accent-danger"
            />
            <span>탈퇴하면 되돌릴 수 없다는 것을 확인했어요.</span>
          </label>

          <BaseButton
            variant="danger"
            type="submit"
            class="self-start"
            data-action="withdraw"
            :disabled="!canLeave"
          >
            탈퇴하기
          </BaseButton>
        </form>
      </div>

      <ConfirmDialog
        v-model:open="leaveDialogOpen"
        title="정말 탈퇴할까요?"
        :message="`되돌릴 수 없어요. ${TEAM_NOTICE}`"
        confirm-label="탈퇴하기"
        danger
        :loading="leaving"
        @confirm="onWithdraw"
      />
    </div>
  </section>
</template>
