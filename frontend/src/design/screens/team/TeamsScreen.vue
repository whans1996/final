<script setup>
// 시안(12-23) Teams: 내 팀 · 초대 코드로 참여 · 새 팀 만들기
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { INVITE_CODE_LENGTH, createTeam, fetchMyTeams, joinTeam } from '@/api/teams'
import { errorDetails, errorMessage } from '@/api/http'
import DcArrow from '../../chrome/DcArrow.vue'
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
  } catch (e) {
    failed.value = errorMessage(e)
  }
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
        class="g2"
        style="flex: 1; grid-template-columns: repeat(auto-fit, minmax(min(320px, 100%), 1fr))"
      >
        <RouterLink
          v-for="team in teams"
          :key="team.id"
          :to="`/teams/${team.id}`"
          style="
            background: #ff5c1a;
            border-radius: 28px;
            padding: 30px;
            text-decoration: none;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            gap: 20px;
          "
        >
          <span
            ><strong style="font-size: 34px; font-weight: 900; letter-spacing: -0.045em">{{
              team.name
            }}</strong
            ><br />{{ team.memberCount }}명 · 내가 속한 팀</span
          >
          <span class="r"
            ><strong class="g">{{ team.description || `팀장 ${team.ownerNickname}` }}</strong
            ><DcArrow
          /></span>
        </RouterLink>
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
          <button class="b big" style="margin-top: auto" :disabled="busy">참여하기</button>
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
  </DcShell>
</template>
