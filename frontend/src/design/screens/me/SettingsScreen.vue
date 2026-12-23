<script setup>
import { RouterLink } from 'vue-router'
import { useCoachRestart } from '@/components/onboarding/useCoachRestart'
// 시안(12-23) Settings: 설정. 비밀번호·알림·로그아웃·탈퇴는 아래 접힌 칸에 둔다
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchMe, updateMe, withdraw } from '@/api/users'
import { fetchJobs } from '@/api/jobs'
import { errorDetails, errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { askConfirm } from '@/composables/useConfirmDialog'
import { validateProfile } from '@/utils/authValidation'
import NotificationSettingsSection from '@/components/settings/NotificationSettingsSection.vue'
import PasswordChangeSection from '@/components/settings/PasswordChangeSection.vue'
import SessionSection from '@/components/settings/SessionSection.vue'
import MotionSettingSection from '@/components/settings/MotionSettingSection.vue'
import DcSelect from '../../chrome/DcSelect.vue'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()

const form = reactive({
  nickname: '',
  bio: '',
  level: 'BEGINNER',
  desiredJob: '',
  targetDate: '',
  dailyGoal: 3,
})
const saved = ref(null)
const jobs = ref([])
const failed = ref('')
const busy = ref(false)
const leavePassword = ref('')
const leaveError = ref('')

function fill(me) {
  saved.value = me
  form.nickname = me.nickname
  form.bio = me.bio ?? ''
  form.level = me.level
  form.desiredJob = me.desiredJob ?? ''
  form.targetDate = me.targetDate ?? ''
  form.dailyGoal = me.dailyGoal
}

onMounted(async () => {
  try {
    fill(await fetchMe())
    const result = await fetchJobs()
    jobs.value = result.items ?? result
  } catch (e) {
    failed.value = errorMessage(e)
  }
})

async function save() {
  if (busy.value || !saved.value) return
  failed.value = ''
  const errors = validateProfile({ nickname: form.nickname.trim(), bio: form.bio })
  if (Object.keys(errors).length) {
    failed.value = Object.values(errors)[0]
    return
  }
  const goal = Number(form.dailyGoal)
  if (!Number.isInteger(goal) || goal < 1 || goal > 20) {
    failed.value = '하루 목표량은 1~20 사이로 입력하세요.'
    return
  }
  const body = {
    nickname: form.nickname.trim(),
    bio: form.bio,
    level: form.level,
    dailyGoal: goal,
  }
  // 지난 면접일이 그대로 가면 "오늘 이후" 검사에 걸리므로 바꾼 것만 보낸다
  if (form.desiredJob && form.desiredJob !== saved.value.desiredJob)
    body.desiredJob = form.desiredJob
  if (form.targetDate !== (saved.value.targetDate ?? '')) body.targetDate = form.targetDate
  busy.value = true
  try {
    const me = await updateMe(body)
    fill(me)
    auth.updateUser({ nickname: me.nickname, level: me.level })
    say('저장했어요')
  } catch (e) {
    failed.value = Object.values(errorDetails(e) ?? {})[0] ?? errorMessage(e)
  } finally {
    busy.value = false
  }
}

// 탈퇴 안내는 접힌 칸과 확인 창에 같은 글로 보인다
const WITHDRAW_NOTICE =
  '탈퇴하면 이메일·닉네임·소개가 지워지고 모든 기기에서 로그아웃돼요. 내 분석(업로드한 코드와 결과)은 모두 삭제돼요. 팀장인 팀은 가장 먼저 가입한 팀원에게 넘어가고, 혼자인 팀은 삭제돼요. 작성한 글과 댓글은 "탈퇴한 사용자"로 남아요. 되돌릴 수 없어요.'
const canLeave = computed(() => !!leavePassword.value)
async function leave() {
  if (!canLeave.value) return
  const ok = await askConfirm(WITHDRAW_NOTICE, { confirmLabel: '탈퇴', danger: true })
  if (!ok) return
  leaveError.value = ''
  try {
    await withdraw(leavePassword.value)
  } catch (e) {
    leaveError.value = errorDetails(e)?.password ?? errorMessage(e)
    return
  }
  auth.clear()
  router.push({ name: 'home' })
}
const restartCoach = useCoachRestart()
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <h1>설정</h1>
      <p v-if="!saved && !failed" role="status">불러오는 중</p>
      <form class="w c" style="gap: 18px" novalidate @submit.prevent="save">
        <div
          class="cols"
          style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px 24px"
        >
          <div>
            <label for="s1" style="font-weight: 700">닉네임</label>
            <input id="s1" v-model="form.nickname" class="in" maxlength="20" />
          </div>
          <div>
            <label for="s2" style="font-weight: 700">소개</label>
            <input id="s2" v-model="form.bio" class="in" maxlength="100" />
          </div>
          <div>
            <label for="s3" style="font-weight: 700">희망 직무</label><br />
            <DcSelect
              id="s3"
              v-model="form.desiredJob"
              placeholder="고르지 않음"
              style="background: #edf2f1; width: 100%"
              :options="jobs.map((j) => ({ value: j.code, label: j.name }))"
            />
          </div>
          <div>
            <label for="s4" style="font-weight: 700">면접일</label>
            <input id="s4" v-model="form.targetDate" type="date" class="in" />
          </div>
          <div>
            <p style="font-weight: 700">내 학습 수준</p>
            <DcSeg
              v-model="form.level"
              label="내 학습 수준"
              back="#EDF2F1"
              :options="[
                ['BEGINNER', '입문'],
                ['JUNIOR', '주니어'],
                ['SENIOR', '숙련'],
              ]"
            />
          </div>
          <div>
            <label for="s5" style="font-weight: 700">하루 학습 목표</label>
            <input id="s5" v-model="form.dailyGoal" type="number" min="1" max="20" class="in" />
          </div>
        </div>
        <div class="r">
          <p role="alert" class="er g">{{ failed }}</p>
          <button class="b or big" :disabled="busy">저장하기</button>
        </div>
      </form>
      <section class="w r">
        <h2 class="g">목표·동작·도움말</h2>
        <RouterLink class="b" to="/me/settings/manage" data-action="manage">자세한 설정</RouterLink>
        <button type="button" class="b" data-action="coach-restart" @click="restartCoach">
          도움말 다시 보기
        </button>
      </section>
      <details class="w">
        <summary style="font-weight: 800; font-size: 19px; cursor: pointer">
          비밀번호 · 알림 · 로그아웃 · 탈퇴
        </summary>
        <div class="c" style="gap: 20px; margin-top: 20px">
          <PasswordChangeSection />
          <SessionSection />
          <NotificationSettingsSection />
          <MotionSettingSection />
          <form class="d c" novalidate @submit.prevent="leave">
            <h2>회원 탈퇴</h2>
            <p data-role="withdraw-notice">{{ WITHDRAW_NOTICE }}</p>
            <label for="s6" style="font-weight: 700">현재 비밀번호</label>
            <input
              id="s6"
              v-model="leavePassword"
              type="password"
              class="in"
              autocomplete="current-password"
              style="background: #fff"
            />
            <p role="alert" class="er">{{ leaveError }}</p>
            <button class="b wt" :disabled="!canLeave">탈퇴하기</button>
          </form>
        </div>
      </details>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
