<script setup>
// 시안(12-23) Team: 팀 요약 · 멤버 · 공개 범위 · 목표 · 공유한 분석
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  createTeamProject,
  fetchTeam,
  fetchTeamAnalyses,
  fetchTeamChallenges,
  fetchTeamProjects,
  fetchTeamStatus,
  leaveTeam,
  updateShareLevel,
} from '@/api/teams'
import { errorDetails, errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import { useAuthStore } from '@/stores/auth'
import { levelLabel } from '@/components/team/teamLabels'
import { monthDay } from '../review/dates'
import DcArrow from '../../chrome/DcArrow.vue'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()
const id = computed(() => Number(route.params.id))

const team = ref(null)
const summary = ref(null)
const projects = ref([])
const analyses = ref([])
const goals = ref([])
const failed = ref('')
const source = ref('')
const adding = ref(false)

const SHARE = [
  ['DETAIL', '자세히', '내 분석 수준·버전과 퀴즈 점수까지 팀원에게 보여요.'],
  ['SUMMARY', '합계만', '팀 합계에만 들어가고 내 점수는 안 보여요.'],
  ['HIDDEN', '숨김', '내 퀴즈 결과는 팀 합계에서도 빠져요.'],
]
const shareText = computed(() => SHARE.find(([v]) => v === team.value?.myShareLevel)?.[2] ?? '')
const headline = computed(() => {
  const s = summary.value
  if (!s) return `${team.value?.memberCount ?? 0}명이 함께 공부하고 있어요.`
  if (s.totalsHidden) return '이번 주 팀 합계는 인원이 적어 숨겼어요.'
  const rate = s.reviewDoneRate == null ? '-' : `${s.reviewDoneRate}%`
  return `이번 주에 팀 퀴즈 ${s.quizCount}개를 풀었어요. 복습 완료율은 ${rate}예요.`
})
const goal = computed(
  () => goals.value.find((g) => g.status === 'ONGOING') ?? goals.value[0] ?? null,
)
const road = computed(() =>
  Array.from({ length: goal.value?.memberCount ?? 0 }, (_, k) => {
    const done = k < goal.value.achievedMemberCount
    return {
      flex: k ? 1 : 0,
      line: done ? '#FF5C1A' : '#C0CDCF',
      fill: done ? '#FF5C1A' : '#fff',
      ring: done ? '#FF5C1A' : '#C0CDCF',
    }
  }),
)

async function load() {
  failed.value = ''
  try {
    team.value = await fetchTeam(id.value)
  } catch (e) {
    failed.value = errorMessage(e)
    return
  }
  const quiet = (promise, pick) => promise.then(pick).catch(() => {})
  quiet(fetchTeamStatus(id.value), (r) => (summary.value = r.summary))
  quiet(fetchTeamProjects(id.value), (r) => (projects.value = r.items ?? r))
  quiet(fetchTeamAnalyses(id.value), (r) => (analyses.value = r.items ?? r))
  quiet(fetchTeamChallenges(id.value), (r) => (goals.value = r.items ?? r))
}
watch(id, load, { immediate: true })

async function share(level) {
  try {
    const next = await updateShareLevel(id.value, level)
    team.value = { ...team.value, myShareLevel: next.shareLevel }
  } catch (e) {
    say(errorMessage(e))
  }
}

async function addProject() {
  if (!source.value.trim() || adding.value) return
  adding.value = true
  try {
    const created = await createTeamProject(id.value, source.value.trim())
    router.push(`/teams/${id.value}/projects/${created.id}`)
  } catch (e) {
    say(errorDetails(e)?.sourceUrl ?? errorMessage(e))
  } finally {
    adding.value = false
  }
}

async function copyCode() {
  try {
    await navigator.clipboard.writeText(team.value.inviteCode)
    say('초대 코드를 복사했어요')
  } catch {
    say('복사하지 못했어요')
  }
}

async function out() {
  const ok = await askConfirm(`${team.value.name} 팀에서 나갈까요?`, { confirmLabel: '나가기' })
  if (!ok) return
  try {
    await leaveTeam(id.value)
    router.push('/teams')
  } catch (e) {
    say(errorMessage(e))
  }
}
</script>

<template>
  <DcShell current="projects" tab="팀">
    <div class="pg">
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <p v-else-if="!team" role="status">불러오는 중</p>
      <template v-else>
        <div class="r">
          <div class="g" style="flex: 1 1 340px">
            <h1>{{ team.name }}</h1>
            <p>{{ team.description }}</p>
          </div>
          <RouterLink class="b wt" :to="`/teams/${id}/manage`" data-action="manage"
            >팀 관리</RouterLink
          >
          <RouterLink
            v-if="projects.length"
            class="b wt big"
            :to="`/teams/${id}/projects/${projects[0].id}`"
            >팀 프로젝트</RouterLink
          >
          <form v-else class="r" style="gap: 8px" @submit.prevent="addProject">
            <label class="sr" for="tp">팀 저장소 주소</label>
            <input
              id="tp"
              v-model="source"
              class="in"
              placeholder="팀 GitHub 저장소 주소"
              style="background: #fff; width: 300px"
            />
            <button class="b wt big" :disabled="adding">팀 프로젝트 만들기</button>
          </form>
        </div>
        <section class="r" style="background: #ff5c1a; border-radius: 28px; padding: 22px 30px">
          <p class="g" style="flex: 1 1 320px; font-size: 22px; font-weight: 800">{{ headline }}</p>
          <RouterLink class="b ik big" data-action="open-status" :to="`/teams/${id}/status`"
            >팀 현황 보기<DcArrow
          /></RouterLink>
        </section>
        <div
          class="cols"
          style="
            flex: 1;
            display: grid;
            grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
            gap: 20px;
          "
        >
          <section class="w c" style="gap: 4px">
            <h2>멤버 {{ team.memberCount }}명</h2>
            <ul>
              <li v-for="m in team.members" :key="m.userId" class="li">
                <span
                  aria-hidden="true"
                  style="
                    flex: none;
                    width: 48px;
                    height: 48px;
                    border-radius: 50%;
                    display: grid;
                    place-items: center;
                    font-weight: 800;
                    background: #dce4ff;
                    color: #14308f;
                  "
                  >{{ m.nickname.slice(0, 1) }}</span
                >
                <span class="g"
                  ><strong style="font-size: 19px">{{ m.nickname }}</strong
                  ><br /><span class="s mu">{{ monthDay(m.joinedAt) }} 가입</span></span
                >
                <span v-if="m.role === 'OWNER'" class="t k">팀장</span>
                <span v-else class="t">팀원</span>
                <span v-if="m.userId === auth.user?.id" class="t">나</span>
                <span class="t">{{ levelLabel(m.level) }}</span>
              </li>
            </ul>
            <div class="r">
              <button type="button" class="lk" @click="out">팀 나가기</button>
              <span class="g"></span>
              <button v-if="team.inviteCode" type="button" class="lk mono" @click="copyCode">
                초대 코드 {{ team.inviteCode }} 복사
              </button>
            </div>
          </section>
          <div class="c" style="gap: 16px">
            <section class="w c">
              <h2>내 공개 범위</h2>
              <DcSeg
                label="내 공개 범위"
                :options="SHARE"
                :model-value="team.myShareLevel"
                @update:model-value="share"
              />
              <p aria-live="polite">{{ shareText }}</p>
            </section>
            <section v-if="goal" class="w c">
              <h2>팀 목표</h2>
              <p>
                {{ goal.title }} · 정답률 {{ goal.targetRate }}% 이상,
                {{ monthDay(goal.endDate) }}까지
              </p>
              <div class="r">
                <div
                  role="img"
                  aria-label="목표를 이룬 사람"
                  style="display: flex; align-items: center; flex: 1"
                >
                  <template v-for="(k, i) in road" :key="i">
                    <span :style="`flex:${k.flex};height:10px;background:${k.line}`"></span>
                    <span
                      :style="`flex:none;width:28px;height:28px;border-radius:50%;box-sizing:border-box;background:${k.fill};border:5px solid ${k.ring}`"
                    ></span>
                  </template>
                </div>
                <strong>{{ goal.memberCount }}명 중 {{ goal.achievedMemberCount }}명 달성</strong>
              </div>
            </section>
            <section class="w c g" style="gap: 4px">
              <h2>공유한 분석</h2>
              <ul v-if="analyses.length">
                <li v-for="a in analyses" :key="a.analysisId">
                  <RouterLink class="li" :to="`/analyses/${a.analysisId}?team=${id}`">
                    <span class="g"
                      ><strong>{{ a.title || a.projectName }}</strong
                      ><br /><span class="s mu"
                        >{{ a.sharedBy?.nickname }} ·
                        {{ a.contentOpen ? '자세히 공유' : '요약 공유' }}</span
                      ></span
                    >
                    <DcArrow />
                  </RouterLink>
                </li>
              </ul>
              <p v-else class="mu">아직 공유한 분석이 없어요.</p>
            </section>
          </div>
        </div>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
