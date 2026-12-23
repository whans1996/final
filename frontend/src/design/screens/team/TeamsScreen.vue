<script setup>
// 시안(12-23) Teams: 내 팀 · 초대 코드로 참여 · 새 팀 만들기
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  INVITE_CODE_LENGTH,
  createTeam,
  fetchMyTeams,
  fetchTeam,
  fetchTeamAnalyses,
  fetchTeamStatus,
  joinTeam,
} from '@/api/teams'
import { errorDetails, errorMessage } from '@/api/http'
import DcShell from '../../chrome/DcShell.vue'

const route = useRoute()
const router = useRouter()

const teams = ref([])
const failed = ref('')
const code = ref(String(route.query.code ?? '').toUpperCase())
const codeError = ref('')
const name = ref('')
const nameError = ref('')
const busy = ref(false)

const message = (e, field) => errorDetails(e)?.[field] ?? errorMessage(e)

async function load() {
  failed.value = ''
  try {
    teams.value = await fetchMyTeams()
    teams.value.forEach(detail)
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
// 팀마다 사람과 기록. 못 읽으면 그 줄만 비운다
const extra = ref({})
function detail(team) {
  const put = (patch) =>
    (extra.value = { ...extra.value, [team.id]: { ...extra.value[team.id], ...patch } })
  fetchTeam(team.id)
    .then((r) => put({ members: r.members }))
    .catch(() => {})
  fetchTeamStatus(team.id)
    .then((r) => put({ summary: r.summary, week: r.weekly?.at(-1) }))
    .catch(() => {})
  fetchTeamAnalyses(team.id)
    .then((r) => put({ analyses: r.items ?? r }))
    .catch(() => {})
}
function facts(id) {
  const { summary, week, analyses } = extra.value[id] ?? {}
  return [
    ['이번 주에 푼 퀴즈', week && `${week.quiz}번`],
    ['이번 주에 복습한 카드', week && `${week.review}장`],
    ['복습 완료율', summary?.reviewDoneRate != null && `${summary.reviewDoneRate}%`],
    ['공유한 분석', analyses?.[0] && (analyses[0].title || analyses[0].projectName)],
  ].filter(([, value]) => value)
}
onMounted(load)

async function join() {
  if (!code.value.trim() || busy.value) return
  busy.value = true
  codeError.value = ''
  try {
    const { teamId } = await joinTeam(code.value.replace(/\s+/g, '').toUpperCase())
    await router.push(`/teams/${teamId}`)
  } catch (e) {
    codeError.value = message(e, 'inviteCode')
  } finally {
    busy.value = false
  }
}

async function make() {
  if (!name.value.trim() || busy.value) return
  busy.value = true
  nameError.value = ''
  try {
    const { id } = await createTeam({ name: name.value.trim() })
    await router.push(`/teams/${id}`)
  } catch (e) {
    nameError.value = message(e, 'name')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <DcShell current="projects" tab="팀">
    <div class="pg">
      <h1>함께 만든 코드를 함께 이해해요</h1>
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <div
        class="cols"
        :style="`display:grid;grid-template-columns:${teams.length ? 'minmax(0,1.35fr) minmax(0,1fr)' : 'minmax(0,1fr)'};gap:20px;align-items:start`"
      >
        <div v-if="teams.length" class="c" style="gap: 20px">
          <section
            v-for="team in teams"
            :key="team.id"
            style="
              background: #ff5c1a;
              border-radius: 28px;
              padding: 28px;
              display: flex;
              flex-direction: column;
              gap: 18px;
            "
          >
            <div class="r">
              <div class="g" style="flex: 1 1 220px">
                <h2 style="font-size: 32px">{{ team.name }}</h2>
                <p>{{ team.description || `${team.memberCount}명 · 내가 속한 팀` }}</p>
              </div>
              <RouterLink class="b ik big" data-team-card :to="`/teams/${team.id}`"
                >팀 열기<span class="sr"> {{ team.name }}</span></RouterLink
              >
            </div>
            <ul
              v-if="extra[team.id]?.members"
              class="r"
              style="gap: 10px 18px; flex-direction: row"
            >
              <li v-for="m in extra[team.id].members" :key="m.userId" class="r" style="gap: 8px">
                <span
                  aria-hidden="true"
                  style="
                    width: 36px;
                    height: 36px;
                    border-radius: 50%;
                    background: #fff;
                    display: grid;
                    place-items: center;
                    font-weight: 900;
                  "
                  >{{ m.nickname.slice(0, 1) }}</span
                >
                <strong>{{ m.nickname }}</strong>
              </li>
            </ul>
            <dl
              v-if="facts(team.id).length"
              style="background: #fff; border-radius: 20px; padding: 6px 20px; margin: 0"
            >
              <div
                v-for="([label, value], i) in facts(team.id)"
                :key="label"
                class="r"
                :style="`justify-content:space-between;min-height:52px;border-top:${i ? '2px solid #E4EBEA' : '0'}`"
              >
                <dt>{{ label }}</dt>
                <dd style="margin: 0; font-weight: 900; font-size: 19px">{{ value }}</dd>
              </div>
            </dl>
          </section>
        </div>
        <div class="c" style="gap: 20px">
          <form class="w c" @submit.prevent="join">
            <h2>초대 코드로 참여</h2>
            <p>팀장에게 받은 {{ INVITE_CODE_LENGTH }}자리 코드를 넣어 주세요.</p>
            <label class="sr" for="tc">초대 코드</label>
            <input
              id="tc"
              v-model="code"
              class="in"
              placeholder="예: STUDYM8T"
              style="text-transform: uppercase"
              :maxlength="INVITE_CODE_LENGTH"
            />
            <p role="alert" class="er" style="min-height: 1.5em">{{ codeError }}</p>
            <p class="s mu" style="margin-top: auto">
              팀원에게는 닉네임·학습 수준·담당 폴더가 보여요. 퀴즈 점수는 팀 합계에만 들어가고, 팀
              상세에서 바꿀 수 있어요.
            </p>
            <button class="b big" :disabled="busy">참여하기</button>
          </form>
          <form class="w c" @submit.prevent="make">
            <h2>새 팀 만들기</h2>
            <p>5팀까지 만들 수 있고 한 팀은 10명까지예요.</p>
            <label class="sr" for="tn">팀 이름</label>
            <input id="tn" v-model="name" class="in" placeholder="팀 이름" maxlength="30" />
            <p role="alert" class="er" style="min-height: 1.5em">{{ nameError }}</p>
            <button class="b ik big" style="margin-top: auto" :disabled="busy">팀 만들기</button>
          </form>
        </div>
      </div>
    </div>
  </DcShell>
</template>
