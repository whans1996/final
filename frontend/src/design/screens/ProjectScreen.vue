<template>
  <DcShell current="projects" tab="내프로젝트">
    <div class="pg">
      <p v-if="d.wait" class="mu" role="status">{{ d.wait }}</p>
      <div class="r">
        <h1 class="g">{{ d.name }}</h1>
        <RouterLink class="b wt" :to="L['Teams']">팀 이해 보기</RouterLink
        ><RouterLink class="b wt" :to="d.interviewTo">면접 준비</RouterLink>
      </div>
      <template v-if="d.nc"
        ><section style="background: #ff5c1a; border-radius: 28px; padding: 26px 30px" class="r">
          <div class="g" style="flex: 1 1 320px">
            <h2 style="font-size: 32px; font-weight: 900">새 커밋이 있어요</h2>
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
      <div
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
          gap: 20px;
        "
      >
        <button
          type="button"
          class="w"
          @click="d.map($event)"
          style="
            border: 0;
            text-align: left;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            gap: 18px;
          "
        >
          <span style="flex: 1; display: grid; align-items: center; width: 100%"
            ><svg
              aria-hidden="true"
              viewBox="0 0 320 124"
              width="100%"
              height="250"
              fill="none"
              stroke-linecap="round"
              stroke-width="8"
            >
              <path
                d="M10 112C60 112 60 108 110 108H200C240 108 250 92 310 92"
                :stroke="d.mc.m3"
              ></path>
              <path d="M10 78C60 78 60 98 110 98H200C240 98 250 82 310 82" :stroke="d.mc.m2"></path>
              <path d="M10 60C60 60 60 42 110 42H310" :stroke="d.mc.m1"></path>
              <path d="M10 12C60 12 60 32 110 32H310" :stroke="d.mc.m0"></path></svg></span
          ><span class="r" style="width: 100%"
            ><strong class="g" style="font-size: 24px; font-weight: 900">지도 열기</strong
            ><strong style="font-size: 30px; font-weight: 900">{{ d.n }}</strong></span
          >
        </button>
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
                  <span class="t k">{{ v.v }}</span
                  ><span class="g"
                    ><strong>{{ v.t }}</strong
                    ><br /><span class="s mu">{{ v.s }}</span></span
                  ><span class="s" style="font-weight: 700">{{ v.b }}</span>
                </button>
              </li></template
            >
          </ul>
        </section>
      </div>
    </div>
  </DcShell>
</template>

<script setup>
// 프로젝트 상세 (UX-16 시안 12-23 Project): 새 커밋 알림, 지도 열기, 분석 버전.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchFlowUnits } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { fetchLatestCommit, fetchProject } from '@/api/projects'
import { formatDate } from '@/utils/dateFormat'
import DcShell from '../chrome/DcShell.vue'
import { L } from '../links'

const route = useRoute()
const router = useRouter()
const project = ref(null)
const commit = ref(null)
const units = ref([])
const error = ref('')

watch(
  () => route.params.id,
  async (id) => {
    if (!id) return
    project.value = null
    commit.value = null
    units.value = []
    error.value = ''
    try {
      project.value = await fetchProject(id)
    } catch (e) {
      error.value = errorMessage(e)
      return
    }
    const done = project.value.analyses.find((a) => a.status === 'DONE')
    if (done) {
      fetchFlowUnits(done.id)
        .then((res) => (units.value = res.units))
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

const d = computed(() => {
  const p = project.value
  const analyses = p?.analyses ?? []
  const versions = p?.versions ?? []
  const running = analyses.find((a) => !['DONE', 'FAILED'].includes(a.status))
  const latest = analyses.find((a) => a.status === 'DONE')
  const done = units.value.filter((u) => u.nextStage === 'DONE').length
  const color = (i) =>
    units.value[i]?.nextStage === 'DONE'
      ? '#10262E'
      : i === done && units.value[i]
        ? '#FF5C1A'
        : '#C0CDCF'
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
    mc: { m0: color(0), m1: color(1), m2: color(2), m3: color(3) },
    n: units.value.length ? `${done} / ${units.value.length}` : '',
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
