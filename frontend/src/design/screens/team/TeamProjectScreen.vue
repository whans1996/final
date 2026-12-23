<script setup>
import { askConfirm } from '@/composables/useConfirmDialog'
// 시안(12-23) TeamProject: 발표 때 위험한 부분 (폴더 × 영역 이해도)
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  fetchTeam,
  fetchTeamAuthors,
  fetchTeamHeatmap,
  fetchTeamProject,
  joinTeamProject,
  leaveTeamProject,
  updateShareDetail,
} from '@/api/teams'
import { errorMessage } from '@/api/http'
import DcShell from '../../chrome/DcShell.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const { toast, say } = useToast()
const teamId = computed(() => Number(route.params.id))
const projectId = computed(() => Number(route.params.projectId))

const AREAS = [
  ['FE', '프론트엔드'],
  ['BE', '백엔드'],
  ['NETWORK', '통신·네트워크'],
  ['CS', 'CS'],
  ['DB', '데이터베이스'],
]

const team = ref(null)
const project = ref(null)
const heat = ref(null)
const authors = ref(null)
const failed = ref('')

const me = computed(
  () => project.value?.members.find((m) => m.userId === project.value.me.userId) ?? null,
)
const moduleOf = computed(() =>
  Object.fromEntries((authors.value?.modules ?? []).map((m) => [m.module, m])),
)
const paint = (rate) =>
  rate === 0
    ? ['#10262E', '#fff']
    : rate < 0.5
      ? ['#FFD9C7', '#10262E']
      : rate < 0.75
        ? ['#DCE4FF', '#10262E']
        : ['#B9C9FF', '#10262E']
const table = computed(() => {
  const cells = heat.value?.cells ?? []
  const modules = [...new Set(cells.map((c) => c.module))]
  return modules.map((module) => ({
    module,
    info: moduleOf.value[module],
    cells: AREAS.map(([area]) => {
      const cell = cells.find((c) => c.module === module && c.area === area)
      if (!cell?.total || cell.understood == null) return null
      const rate = cell.understood / cell.total
      const [bg, color] = paint(rate)
      return { pct: Math.round(rate * 100), n: `${cell.understood}/${cell.total}`, bg, color }
    }),
  }))
})
const weakest = computed(() => {
  const sums = AREAS.map(([area, name]) => {
    const cells = (heat.value?.cells ?? []).filter(
      (c) => c.area === area && c.total && c.understood != null,
    )
    const total = cells.reduce((n, c) => n + c.total, 0)
    const got = cells.reduce((n, c) => n + c.understood, 0)
    const low = [...cells].sort((a, b) => a.understood / a.total - b.understood / b.total)[0]
    return { name, rate: total ? got / total : null, low }
  }).filter((a) => a.rate != null)
  return sums.sort((a, b) => a.rate - b.rate)[0] ?? null
})
const busFactor = computed(
  () => (authors.value?.modules ?? []).filter((m) => m.busFactorOne).length,
)

async function load() {
  failed.value = ''
  try {
    project.value = await fetchTeamProject(teamId.value, projectId.value)
  } catch (e) {
    failed.value = errorMessage(e)
    return
  }
  const quiet = (promise, pick) => promise.then(pick).catch(() => {})
  quiet(fetchTeam(teamId.value), (r) => (team.value = r))
  quiet(fetchTeamHeatmap(teamId.value, projectId.value), (r) => (heat.value = r))
  quiet(fetchTeamAuthors(teamId.value, projectId.value), (r) => (authors.value = r))
}
watch([teamId, projectId], load, { immediate: true })

const linking = ref(false)
async function link() {
  if (linking.value) return
  const joined = project.value.me.participating
  const ok = await askConfirm(
    joined
      ? '연결을 해제할까요? 이 저장소의 내 분석이 팀 화면에서 빠져요.'
      : '내 분석을 연결할까요? 이 저장소의 내 최신 분석(비공개 포함)의 수준·버전·퀴즈 결과가 내 공개 범위대로 팀에 보여요',
    { confirmLabel: joined ? '연결 해제' : '연결하기', danger: joined },
  )
  if (!ok) return
  linking.value = true
  try {
    if (joined) await leaveTeamProject(teamId.value, projectId.value)
    else await joinTeamProject(teamId.value, projectId.value)
    await load()
  } catch (e) {
    say(errorMessage(e))
  } finally {
    linking.value = false
  }
}

async function detail(event) {
  try {
    await updateShareDetail(teamId.value, event.target.checked)
    team.value = await fetchTeam(teamId.value)
    await load()
  } catch (e) {
    event.target.checked = !event.target.checked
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
      <p v-else-if="!project" role="status">불러오는 중</p>
      <template v-else>
        <div class="r">
          <div class="g" style="flex: 1 1 300px">
            <h1>발표 때 위험한 부분</h1>
            <p>{{ team?.name }}, {{ project.name }}</p>
          </div>
          <RouterLink
            class="b wt big"
            :to="`/teams/${$route.params.id}/projects/${$route.params.projectId}/manage`"
            data-action="manage"
            >담당·작성자 설정</RouterLink
          >
          <RouterLink
            v-if="project.me.analysisId"
            class="b wt big"
            :to="`/analyses/${project.me.analysisId}/map`"
            >내 코드 지도 보기</RouterLink
          >
          <RouterLink
            v-else
            class="b wt big"
            :to="{ path: '/analyses/new', query: { sourceUrl: project.sourceUrl } }"
            >이 저장소 분석하기</RouterLink
          >
        </div>
        <section class="w" style="flex: 1; overflow-x: auto; padding: 16px">
          <table
            v-if="table.length"
            style="
              width: 100%;
              height: 100%;
              border-collapse: separate;
              border-spacing: 6px;
              font-size: 16px;
              min-width: 840px;
            "
          >
            <caption class="sr">
              폴더와 영역마다 이해한 사람 비율
            </caption>
            <tr>
              <th></th>
              <th v-for="[area, label] in AREAS" :key="area" scope="col" style="padding: 6px">
                {{ label }}
              </th>
              <th></th>
            </tr>
            <tr v-for="row in table" :key="row.module">
              <th scope="row" style="text-align: left; width: 190px; overflow-wrap: anywhere">
                <span class="mono">{{ row.module }}</span>
                <template v-if="row.info?.onlyAuthorsKnow">
                  <br /><span class="t k" style="margin-top: 4px; min-height: 26px; font-size: 13px"
                    >만든 사람만 아는 모듈</span
                  >
                </template>
              </th>
              <template v-for="(cell, i) in row.cells" :key="i">
                <td v-if="!cell" style="text-align: center" class="mu">-</td>
                <td
                  v-else
                  :style="`border-radius:20px;text-align:center;padding:12px 6px;background:${cell.bg};color:${cell.color}`"
                >
                  <strong style="font-size: 26px; font-weight: 900">{{ cell.pct }}%</strong>
                  <span class="s">{{ cell.n }}</span>
                </td>
              </template>
              <td style="width: 150px">
                <RouterLink
                  v-if="row.info?.askUserIds?.length"
                  class="b"
                  style="padding: 0 14px; font-size: 15px"
                  :to="{
                    path: `/teams/${teamId}/status`,
                    query: {
                      tab: 'questions',
                      project: projectId,
                      ask: row.info.askUserIds[0],
                      path: row.module,
                    },
                  }"
                  >만든 사람에게 질문</RouterLink
                >
              </td>
            </tr>
          </table>
          <p v-else class="mu" style="padding: 20px">
            {{
              heat?.hidden
                ? '인원이 적어 팀 합계를 숨겼어요.'
                : '아직 보여 줄 이해도가 없어요. 팀원이 분석하고 퀴즈를 풀면 채워져요.'
            }}
          </p>
        </section>
        <div class="cols" style="display: grid; grid-template-columns: 1fr 1fr 1.2fr; gap: 20px">
          <section
            class="r"
            style="background: #10262e; color: #fff; border-radius: 28px; padding: 22px 28px"
          >
            <p class="big1" style="font-size: 64px">{{ authors ? busFactor : '-' }}</p>
            <p class="g">
              <strong>한 사람만 아는 폴더</strong><br /><span class="s"
                >한 명만 빠져도 설명 못 하는 폴더 수예요.</span
              >
            </p>
          </section>
          <section class="w c" style="justify-content: center; gap: 4px">
            <span class="s">가장 약한 계층</span>
            <strong style="font-size: 28px; font-weight: 900">{{ weakest?.name ?? '-' }}</strong>
            <span v-if="weakest?.low" class="s"
              >{{ weakest.low.module }} {{ weakest.low.understood }}/{{ weakest.low.total }}명</span
            >
          </section>
          <section class="w c" style="justify-content: center; gap: 8px">
            <div class="r">
              <span class="g"
                ><strong
                  >내 분석 {{ me?.analysis ? `v${me.analysis.versionNumber}` : '없음' }}</strong
                ></span
              >
              <button type="button" class="b" :disabled="linking" @click="link">
                {{ project.me.participating ? '연결 해제' : '내 분석 연결' }}
              </button>
            </div>
            <label class="ck"
              >자세히 공유<input
                type="checkbox"
                role="switch"
                :checked="team?.myShareLevel === 'DETAIL'"
                @change="detail"
            /></label>
          </section>
        </div>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
