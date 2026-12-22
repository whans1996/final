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
import { todayInSeoul } from '@/utils/seoulDate'
import { monthDay } from '../review/dates'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()
const id = computed(() => (route.params.id ? Number(route.params.id) : null))

const view = ref('ALL')
const mineById = ref({}) // 참여한 챌린지의 진도
const items = ref([])
const challenge = ref(null)
const failed = ref('')
const loading = ref(true)
const busy = ref(false)

const UNIT = { REVIEW_COUNT: '번', QUIZ_COUNT: '번', ANALYSIS_COUNT: '번' }
const options = computed(() => [
  ['ALL', '전체'],
  ['ONGOING', '진행 중'],
  ['UPCOMING', '예정'],
  ['ENDED', '종료'],
  ...(auth.user ? [['MINE', '내 챌린지']] : []),
])
const STATUS = { ONGOING: '진행 중', UPCOMING: '예정', ENDED: '종료' }
const ORDER = { ONGOING: 0, UPCOMING: 1, ENDED: 2 }
// 끝나는 날까지 남은 날 (서울 기준)
function dday(c) {
  if (c.status !== 'ONGOING') return ''
  const left = Math.round((Date.parse(c.endDate) - Date.parse(todayInSeoul())) / 86400000)
  return left > 0 ? `D-${left}` : 'D-day'
}
const cards = computed(() =>
  [...items.value]
    .sort((a, b) => ORDER[a.status] - ORDER[b.status])
    .map((c, i) => {
      const me = mineById.value[c.id]
      const done = me?.completedAt
      return {
        ...c,
        first: i === 0 && c.status === 'ONGOING',
        state: STATUS[c.status],
        left: dday(c),
        right: done
          ? `달성 완료 · ${monthDay(me.completedAt)}`
          : me
            ? `${me.progress} / ${c.goalValue}`
            : c.joined
              ? '참여 중'
              : '참여 전',
        bars: me
          ? Array.from({ length: Math.min(c.goalValue, 10) }, (_, k) =>
              done ? true : k < Math.floor((me.progress / c.goalValue) * Math.min(c.goalValue, 10)),
            )
          : [],
      }
    }),
)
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
      const mine = auth.user
        ? await fetchMyChallenges({ size: 50 }).catch(() => ({ items: [] }))
        : { items: [] }
      mineById.value = Object.fromEntries(mine.items.map((c) => [c.id, c]))
      const result =
        view.value === 'MINE'
          ? mine
          : await fetchChallenges({
              status: view.value === 'ALL' ? undefined : view.value,
              size: 20,
            })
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
            v-for="c in cards"
            :key="c.id"
            :to="`/challenges/${c.id}`"
            class="c"
            :style="`text-decoration:none;border-radius:28px;padding:22px 28px;gap:10px;background:${c.first ? '#FF5C1A' : '#fff'}`"
          >
            <span class="r" style="gap: 10px">
              <span class="t k">{{ c.state }}</span>
              <strong v-if="c.left">{{ c.left }}</strong>
              <span class="g"></span>
              <strong>{{ c.right }}</strong>
            </span>
            <span class="r" style="gap: 8px 24px">
              <strong
                class="g"
                style="font-size: 26px; font-weight: 900; letter-spacing: -0.035em; flex: 1 1 260px"
                >{{ c.title }}</strong
              >
              <span>{{ period(c) }}</span>
              <span v-if="c.participantCount != null">{{ c.participantCount }}명 참여</span>
            </span>
            <span
              v-if="c.bars.length"
              aria-hidden="true"
              :style="`display:grid;grid-template-columns:repeat(${c.bars.length},minmax(0,1fr));gap:6px`"
            >
              <span
                v-for="(on, k) in c.bars"
                :key="k"
                :style="`height:10px;border-radius:5px;background:${on ? '#10262E' : c.first ? '#FFB08D' : '#E4EBEA'}`"
              ></span>
            </span>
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
