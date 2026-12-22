<script setup>
// 시안(12-23) Challenge: 목록과 상세
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  cancelChallenge,
  fetchChallenge,
  fetchChallenges,
  fetchMyChallenges,
  joinChallenge,
} from '@/api/challenges'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { goalAction, goalTypeLabel } from '@/components/challenge/labels'
import { monthDay } from '../review/dates'
import DcArrow from '../../chrome/DcArrow.vue'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()
const id = computed(() => (route.params.id ? Number(route.params.id) : null))

const view = ref('ONGOING')
const items = ref([])
const challenge = ref(null)
const failed = ref('')
const loading = ref(true)
const busy = ref(false)

const UNIT = { REVIEW_COUNT: '번', QUIZ_COUNT: '번', ANALYSIS_COUNT: '번' }
const COLORS = ['#FF5C1A', '#DCE4FF', '#FFD9C7', '#fff']
const options = computed(() => [
  ['ONGOING', '진행 중'],
  ['UPCOMING', '예정'],
  ...(auth.user ? [['MINE', '참여한']] : []),
  ['ENDED', '지난'],
])
const goal = (c) => `${goalTypeLabel(c.goalType)} ${c.goalValue}${UNIT[c.goalType]}`
const period = (c) => `${monthDay(c.startDate)} ~ ${monthDay(c.endDate)}`

const progress = computed(() => challenge.value?.participation?.progress ?? 0)
const road = computed(() => {
  const n = Math.min(challenge.value?.goalValue ?? 0, 10)
  const done = challenge.value?.goalValue
    ? Math.floor((progress.value / challenge.value.goalValue) * n)
    : 0
  return Array.from({ length: n }, (_, k) => ({
    flex: k ? 1 : 0,
    line: k < done ? '#10262E' : 'rgba(16,38,46,.25)',
    fill: k < done ? '#10262E' : '#fff',
    ring: k < done ? '#10262E' : 'rgba(16,38,46,.25)',
  }))
})
const state = computed(() => {
  const c = challenge.value
  if (c?.participation?.completedAt) return '달성했어요'
  if (c?.participation) return `${c.goalValue}번 중 ${progress.value}번 했어요`
  if (c?.status === 'ENDED') return '끝난 챌린지예요'
  if (c?.status === 'UPCOMING') return '곧 시작해요'
  return '아직 참여하지 않았어요'
})

async function load() {
  loading.value = true
  failed.value = ''
  try {
    if (id.value) challenge.value = await fetchChallenge(id.value)
    else {
      const result =
        view.value === 'MINE'
          ? await fetchMyChallenges({ size: 20 })
          : await fetchChallenges({ status: view.value, size: 20 })
      items.value = result.items
    }
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
watch([id, view], load, { immediate: true })

async function toggle() {
  if (!auth.user) return router.push({ path: '/login', query: { redirect: route.fullPath } })
  busy.value = true
  try {
    if (challenge.value.participation) await cancelChallenge(id.value)
    else await joinChallenge(id.value)
    challenge.value = await fetchChallenge(id.value)
  } catch (e) {
    say(errorMessage(e))
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <DcShell current="explore" tab="챌린지">
    <div class="pg">
      <template v-if="!id">
        <div class="r">
          <h1 class="g">챌린지</h1>
          <DcSeg v-model="view" label="보기 바꾸기" :options="options" />
        </div>
        <p v-if="loading" role="status">불러오는 중</p>
        <p v-else-if="failed" class="er" role="alert">
          {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
        </p>
        <template v-else>
          <RouterLink
            v-for="(c, i) in items"
            :key="c.id"
            :to="`/challenges/${c.id}`"
            class="r"
            :style="`text-decoration:none;border-radius:32px;padding:34px 36px;gap:16px 30px;background:${COLORS[i % COLORS.length]}`"
          >
            <span class="g" style="flex: 1 1 300px"
              ><strong style="font-size: 32px; font-weight: 900; letter-spacing: -0.045em">{{
                c.title
              }}</strong
              ><br />{{ period(c) }}</span
            >
            <span style="font-weight: 700">{{ goal(c) }}</span>
            <strong style="font-size: 20px">{{
              c.joined || view === 'MINE' ? '참여 중' : `${c.participantCount ?? 0}명 참여`
            }}</strong>
            <DcArrow />
          </RouterLink>
          <div
            v-if="!items.length"
            style="
              flex: 1;
              display: flex;
              flex-direction: column;
              align-items: center;
              justify-content: center;
              text-align: center;
              gap: 16px;
              min-height: 320px;
            "
          >
            <svg
              aria-hidden="true"
              width="220"
              height="30"
              fill="none"
              stroke-width="12"
              stroke-linecap="round"
            >
              <path d="M8 15H90" stroke="#FF5C1A" />
              <path d="M130 15H212" stroke="#C0CDCF" stroke-dasharray="1 22" />
            </svg>
            <h2 style="font-size: 32px; font-weight: 900">여기에 해당하는 챌린지가 없어요</h2>
            <p>진행 중인 챌린지에 참여해 보세요.</p>
          </div>
        </template>
      </template>
      <template v-else>
        <div><RouterLink class="lk" to="/challenges">← 챌린지 목록</RouterLink></div>
        <p v-if="failed" class="er" role="alert">{{ failed }}</p>
        <p v-else-if="loading || !challenge" role="status">불러오는 중</p>
        <section
          v-else
          style="
            flex: 1;
            background: #ff5c1a;
            border-radius: 36px;
            padding: clamp(24px, 3.4vw, 52px);
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            gap: 26px;
          "
        >
          <div>
            <h1 style="font-size: clamp(34px, 4.6vw, 66px)">{{ challenge.title }}</h1>
            <p style="font-size: 20px; margin-top: 10px">
              {{ period(challenge) }} · {{ goal(challenge) }} · {{ challenge.participantCount }}명
              참여
            </p>
            <p style="margin-top: 10px">{{ challenge.description }}</p>
          </div>
          <div role="img" aria-label="챌린지 진행" style="display: flex; align-items: center">
            <template v-for="(k, i) in road" :key="i">
              <span :style="`flex:${k.flex};height:10px;background:${k.line}`"></span>
              <span
                :style="`flex:none;width:40px;height:40px;border-radius:50%;box-sizing:border-box;background:${k.fill};border:5px solid ${k.ring}`"
              ></span>
            </template>
          </div>
          <div class="r">
            <strong class="g" style="font-size: 24px; flex: 1 1 260px">{{ state }}</strong>
            <button
              v-if="challenge.status !== 'ENDED' && !challenge.participation?.completedAt"
              type="button"
              class="b ik big"
              :disabled="busy"
              @click="toggle"
            >
              {{ challenge.participation ? '참여 취소' : '참여하기' }}
            </button>
            <RouterLink
              v-if="challenge.participation && goalAction(challenge.goalType)"
              class="b wt big"
              :to="goalAction(challenge.goalType).to"
              >{{ goalAction(challenge.goalType).label }}</RouterLink
            >
          </div>
        </section>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
