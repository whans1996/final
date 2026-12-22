<template>
  <DcShell current="projects" tab="내프로젝트">
    <div class="pg">
      <p v-if="d.wait" class="mu" role="status">{{ d.wait }}</p>
      <div class="r">
        <h1 class="g">{{ d.name }}</h1>
        <RouterLink class="b wt" :to="L['Teams']">팀 이해 보기</RouterLink
        ><RouterLink class="b wt" :to="d.interviewTo">면접 준비</RouterLink>
        <RouterLink class="b wt" :to="`/projects/${$route.params.id}/manage`" data-action="manage"
          >프로젝트 관리</RouterLink
        >
      </div>
      <template v-if="d.nc"
        ><section style="background: #ff5c1a; border-radius: 28px; padding: 22px 28px" class="r">
          <div class="g" style="flex: 1 1 320px">
            <h2 style="font-size: 28px; font-weight: 900">새 커밋이 있어요</h2>
            <p style="font-weight: 700">{{ d.commit }}</p>
          </div>
          <button type="button" class="b ik big" @click="d.latest($event)">
            최신 커밋 분석<svg
              aria-hidden="true"
              width="22"
              height="22"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="3"
              stroke-linecap="round"
              stroke-linejoin="round"
              style="flex: none"
            >
              <path d="M4 12H20M14 6l6 6-6 6"></path>
            </svg>
          </button></section></template
      ><template v-if="d.rn"
        ><RouterLink class="w r" :to="d.runTo" style="text-decoration: none"
          ><strong class="g" style="font-size: 22px">새 버전을 분석하고 있어요</strong
          ><svg
            aria-hidden="true"
            width="22"
            height="22"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="3"
            stroke-linecap="round"
            stroke-linejoin="round"
            style="flex: none"
          >
            <path d="M4 12H20M14 6l6 6-6 6"></path></svg></RouterLink
      ></template>
      <section class="w">
        <div class="r" style="margin-bottom: 14px">
          <h2 class="g">설명할 수 있는 기능 {{ d.n }}</h2>
          <button type="button" class="b" @click="d.map($event)">지도 열기</button>
        </div>
        <DcRouteTable v-if="d.rt.length" :rows="d.rt" />
        <p v-else class="mu">분석이 끝나면 기능마다 지나는 파일이 여기에 보여요.</p>
      </section>
      <div
        class="cols"
        :style="`flex:0 0 auto;display:grid;grid-template-columns:${d.cs.length ? 'minmax(0,1.2fr) minmax(0,1fr)' : 'minmax(0,1fr)'};gap:20px`"
      >
        <section class="w c" style="gap: 4px">
          <h2>분석 버전</h2>
          <ul>
            <template v-for="(v, vIndex) in d.vs" :key="vIndex"
              ><li>
                <button
                  type="button"
                  class="li"
                  @click="v.go($event)"
                  style="
                    border-left: 0;
                    border-right: 0;
                    border-bottom: 0;
                    background: none;
                    width: 100%;
                    text-align: left;
                  "
                >
                  <span class="t k">{{ v.v }}</span><span class="g"
                    ><strong>{{ v.t }}</strong
                    ><br /><span class="s mu">{{ v.s }}</span></span
                  ><span class="s" style="font-weight: 700">{{ v.b }}</span>
                </button>
              </li></template
            >
          </ul>
        </section>
        <section v-if="d.cs.length" class="w c">
          <template v-for="g in d.cs" :key="g.t">
            <h2>{{ g.t }}</h2>
            <div class="r" style="gap: 8px">
              <RouterLink
                v-for="c in g.list"
                :key="c.id"
                class="b"
                :to="`/concepts/${c.id}`"
                style="min-height: 44px; padding: 0 16px; font-size: 16px"
                >{{ c.name }}</RouterLink
              >
            </div>
          </template>
        </section>
      </div>
    </div>
  </DcShell>
</template>

<script setup>
// 프로젝트 상세 (UX-16 시안 12-23 Project): 새 커밋 알림, 지도 열기, 분석 버전.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchAnalysisConcepts } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { fetchLatestCommit, fetchProject } from '@/api/projects'
import { formatDate } from '@/utils/dateFormat'
import DcRouteTable from '../chrome/DcRouteTable.vue'
import DcShell from '../chrome/DcShell.vue'
import { routeRows, useFlowRoutes } from '../chrome/useFlowRoutes'
import { L } from '../links'

const route = useRoute()
const router = useRouter()
const project = ref(null)
const commit = ref(null)
const concepts = ref([])
const error = ref('')

watch(
  () => route.params.id,
  async (id) => {
    if (!id) return
    project.value = null
    commit.value = null
    concepts.value = []
    error.value = ''
    try {
      project.value = await fetchProject(id)
    } catch (e) {
      error.value = errorMessage(e)
      return
    }
    const done = project.value.analyses.find((a) => a.status === 'DONE')
    if (done) {
      fetchAnalysisConcepts(done.id)
        .then((res) => (concepts.value = res.items))
        .catch(() => {})
    }
    if (project.value.sourceUrl) {
      fetchLatestCommit(id)
        .then((res) => (commit.value = res))
        .catch(() => {})
    }
  },
  { immediate: true },
)

const doneId = computed(() => project.value?.analyses.find((a) => a.status === 'DONE')?.id ?? null)
const flows = useFlowRoutes(doneId)

const d = computed(() => {
  const p = project.value
  const analyses = p?.analyses ?? []
  const versions = p?.versions ?? []
  const running = analyses.find((a) => !['DONE', 'FAILED'].includes(a.status))
  const latest = analyses.find((a) => a.status === 'DONE')
  const done = flows.value.filter((f) => f.explained).length
  const c = commit.value
  return {
    wait: error.value || (p ? '' : '불러오는 중'),
    name: p?.name ?? '',
    interviewTo: p ? `/projects/${p.id}/interview` : '/interview',
    nc: c?.status === 'NEW_COMMIT' && !running,
    commit: [c?.latest?.message, c?.latest?.committedAt && formatDate(c.latest.committedAt)]
      .filter(Boolean)
      .join(' · '),
    rn: !!running,
    runTo: running ? `/analyses/${running.id}` : '',
    latest: () => router.push({ path: '/analyses/new', query: { projectId: p.id } }),
    map: () => router.push(latest ? `/analyses/${latest.id}/map` : '/analyses/new'),
    rt: routeRows(flows.value),
    cs: [
      { t: '이 코드에 쓰인 개념', code: true },
      { t: '코드 위치를 확인하지 못한 개념', code: false },
    ]
      .map((g) => ({
        t: g.t,
        list: [
          ...new Map(
            concepts.value
              .filter((x) => (x.grade === 'CODE') === g.code)
              .map((x) => [x.concept.id, x.concept]),
          ).values(),
        ].slice(0, 8),
      }))
      .filter((g) => g.list.length),
    n: flows.value.length ? `${done} / ${flows.value.length}` : '',
    vs: analyses.map((a) => ({
      v: `v${versions.find((x) => x.id === a.versionId)?.number ?? 1}`,
      t: versions.find((x) => x.id === a.versionId)?.commitMessage || a.title || p.name,
      s: formatDate(a.createdAt),
      b:
        a.status === 'FAILED'
          ? '실패'
          : a.status !== 'DONE'
            ? '분석 중'
            : a.id === latest?.id
              ? '지도 열기'
              : '보기',
      go: () => router.push(a.id === latest?.id ? `/analyses/${a.id}/map` : `/analyses/${a.id}`),
    })),
  }
})
</script>
