<template>
  <RunScreen
    v-if="d.running"
    :analysis-id="d.id"
    :status="d.status"
    :analysis="d.analysis"
    :notice="notice"
    @cancelled="d.cancelled"
  />
  <DcShell v-else current="projects" tab="내프로젝트">
    <div v-if="d.wait" class="pg">
      <p class="mu" role="status">{{ d.wait }}</p>
    </div>
    <!-- 남의 분석(공유·공개·샘플): 시안 Shared·Sample -->
    <div v-else-if="d.viewer" class="pg">
      <div class="r">
        <div class="g" style="flex: 1 1 340px">
          <h1>{{ d.ti }}</h1>
          <p v-if="d.owner">{{ d.owner }} 님의 분석</p>
        </div>
        <DcSeg
          label="설명 수준"
          :options="d.segs.map((g) => [g.t, g.t])"
          :model-value="d.segs.find((g) => g.on)?.t"
          @update:model-value="(t) => d.segs.find((g) => g.t === t).go()"
        />
      </div>
      <p
        aria-live="polite"
        style="font-size: clamp(22px, 2.2vw, 32px); font-weight: 900; letter-spacing: -0.04em"
      >
        {{ d.ov }}
      </p>
      <section class="w">
        <DcRouteTable v-if="rows.length" :rows="rows" plain />
        <ol v-else-if="d.fl.length">
          <li v-for="f in d.fl" :key="f.n">
            <RouterLink class="li" :to="f.to">
              <strong class="g" style="font-size: 20px">{{ f.t }}</strong><span class="s mu">{{
                f.s
              }}</span>
            </RouterLink>
          </li>
        </ol>
        <p v-else class="mu">아직 기능이 없어요.</p>
      </section>
      <StackDepth :rows="depths" />
      <section class="d r" style="justify-content: space-around">
        <p v-for="[n, t] in counts" :key="t" style="text-align: center; min-width: 90px">
          <strong style="font-size: 34px; font-weight: 900">{{ n }}</strong><br />{{ t }}
        </p>
      </section>
      <div class="r">
        <p class="d g" style="padding: 16px 24px; flex: 1 1 300px">
          만든 사람이 공개한 설명과 코드만 보여요. 배운 기록은 내 분석에서만 남아요.
        </p>
        <RouterLink class="b or big" :to="d.sample ? '/try' : '/analyses/new'">
          {{ d.sample ? '샘플 기능 따라가 보기' : '내 코드로도 해 보기' }}
          <DcArrow />
        </RouterLink>
      </div>
    </div>
    <div v-else class="pg" data-message="done">
      <div class="r" style="align-items: flex-start">
        <div class="g" style="flex: 1 1 420px">
          <h1 aria-live="polite" style="font-size: clamp(30px, 3.6vw, 52px)">{{ d.ov }}</h1>
          <p class="r" style="margin-top: 14px; gap: 8px">
            <span class="ai">AI 설명</span
            ><span v-for="x in d.stack" :key="x" class="t" style="background: #fff">{{ x }}</span>
          </p>
        </div>
        <div
          role="group"
          aria-label="설명 수준"
          style="
            display: inline-flex;
            gap: 4px;
            background: #fff;
            border-radius: 26px;
            padding: 4px;
            width: fit-content;
            max-width: 100%;
            overflow-x: auto;
            flex: none;
          "
          data-scroll
        >
          <template v-for="(g, gIndex) in d.segs" :key="gIndex"
            ><button
              type="button"
              @click="g.go($event)"
              :aria-pressed="g.on"
              :data-level="gIndex"
              :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;white-space:nowrap;background:${g.bg};color:${g.fg}`"
            >
              {{ g.t }}
            </button></template
          >
        </div>
        <p v-if="ctx.levelStore.actionError" class="er" role="alert">
          {{ ctx.levelStore.actionError }}
        </p>
        <button type="button" class="b wt" @click="d.mng($event)" :aria-expanded="d.op">
          관리·공유
        </button>
        <RouterLink
          v-if="!ctx.sample"
          class="b wt"
          :to="`/analyses/${$route.params.id}/tools`"
          data-action="tools"
          >분석 도구</RouterLink
        >
      </div>
      <template v-if="d.op"
        ><section class="drop w r" style="gap: 16px 26px">
          <div class="g r" style="flex: 1 1 300px">
            <label class="sr" for="tt">제목</label
            ><input
              id="tt"
              class="in"
              :value="d.ti"
              @input="d.onTi($event)"
              style="flex: 1; width: auto; min-width: 160px"
            /><button type="button" class="b" @click="d.saveT($event)">저장하기</button>
          </div>
          <p>
            <strong>공유 범위: {{ d.scope }}</strong>
          </p>
          <label class="ck"
            >공개<input
              type="checkbox"
              role="switch"
              :checked="d.pub"
              @change="d.onPub($event)" /></label
          ><button type="button" class="b" @click="d.link($event)">{{ d.linkT }}</button
          ><button type="button" class="b" @click="d.del($event)">삭제</button>
        </section></template
      >
      <div
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
          gap: 20px;
        "
      >
        <section class="w c" style="gap: 6px">
          <h2>대표 기능 {{ d.fn }}개</h2>
          <p v-if="d.flowNote" class="s mu">{{ d.flowNote }}</p>
          <template v-if="d.canMake">
            <p data-message="flow-pick">
              궁금한 파일을 1~5개 직접 골라도 학습 묶음을 만들 수 있어요.
            </p>
            <RouterLink
              class="b"
              style="align-self: flex-start"
              :to="`${d.mapTo}?tab=files`"
              data-action="pick-files"
              data-testid="pick-files"
              >직접 고르기</RouterLink
            >
          </template>
          <button
            v-if="d.canMake"
            type="button"
            class="b or"
            style="align-self: flex-start"
            @click="d.make($event)"
          >
            기능 정리하기
          </button>
          <ol>
            <template v-for="(f, fIndex) in d.fl" :key="fIndex"
              ><li>
                <button
                  type="button"
                  class="li"
                  data-top-flow
                  @click="f.go($event)"
                  style="
                    border-left: 0;
                    border-right: 0;
                    border-bottom: 0;
                    background: none;
                    width: 100%;
                    text-align: left;
                  "
                >
                  <span
                    :style="`flex:none;width:44px;height:44px;border-radius:22px;display:grid;place-items:center;font-weight:900;background:${f.bg};color:${f.fg}`"
                    >{{ f.n }}</span><span class="g"
                    ><strong style="font-size: 21px">{{ f.t }}</strong
                    ><br /><span class="s mu">{{ f.s }}</span></span
                  ><span class="s" style="font-weight: 700">{{ f.st }}</span>
                </button>
              </li></template
            >
          </ol>
        </section>
        <div class="c" style="gap: 20px">
          <section class="d g r" style="justify-content: space-around">
            <p style="text-align: center">
              <strong class="big1" style="font-size: 54px">{{ d.apis }}개</strong><br />API
            </p>
            <p style="text-align: center">
              <strong class="big1" style="font-size: 54px">{{ d.files }}개</strong><br />파일
            </p>
            <p style="text-align: center">
              <strong class="big1" style="font-size: 54px">{{ d.concepts }}개</strong><br />개념
            </p>
          </section>
          <template v-if="d.gd"
            ><p class="d" style="font-size: 19px; font-weight: 700">{{ d.gt }}</p></template
          >
          <StackDepth :rows="depths" />
          <div v-if="ctx.analysis.value?.deployConfigs?.length" class="w legacy">
            <DeployConfigs :configs="ctx.analysis.value.deployConfigs" :file-link="fileLink" />
          </div>
          <div class="r" style="gap: 10px">
            <RouterLink class="b wt big" :to="`/analyses/${id}/quiz`" data-action="open-quiz"
              >확인 퀴즈</RouterLink
            >
            <RouterLink class="b wt big" :to="d.mapTo" style="flex: 1">지도 보기</RouterLink
            ><button type="button" class="b or big" @click="d.nxGo($event)" style="flex: 1 1 auto">
              {{ d.nxT }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </DcShell>
</template>

<script setup>
// 분석 결과 한눈에 (UX-16 시안 12-23 Overview). 데이터는 분석 방 공통 상태(useAnalysisRoom)를 그대로 쓴다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  createShareLink,
  deleteAnalysis,
  fetchAnalysisConcepts,
  updateAnalysis,
  updateVisibility,
} from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import { provideAnalysisRoom } from '@/composables/useAnalysisRoom'
import { comparePrediction } from '@/utils/analysisPrediction'
import { LEVELS } from '@/utils/authValidation'
import { journeyAction } from '@/utils/journeyNext'
import DeployConfigs from '@/components/analysis/DeployConfigs.vue'
import DcShell from '../chrome/DcShell.vue'
import DcArrow from '../chrome/DcArrow.vue'
import StackDepth from '../chrome/StackDepth.vue'
import DcRouteTable from '../chrome/DcRouteTable.vue'
import DcSeg from '../chrome/DcSeg.vue'
import { routeRows, useFlowRoutes } from '../chrome/useFlowRoutes'
import RunScreen from './RunScreen.vue'
import { useCompletionNotice } from '@/composables/useCompletionNotice'

const route = useRoute()
const router = useRouter()
const ctx = provideAnalysisRoom()
const id = computed(() => Number(route.params.id))
// 구성 파일과 그 줄은 분석 도구의 파일 탭에서 연다
const fileLink = (fileId, line) => ({
  path: `/analyses/${id.value}/tools`,
  query: { view: 'files', file: String(fileId), ...(line ? { lines: String(line) } : {}) },
})

const conceptCount = ref(null)
// 권한은 분석 화면의 "끝나면 알림 받기"를 누를 때만 묻는다 (WP-4 AC11)
const notice = useCompletionNotice()
watch(
  () => ctx.status.value?.status,
  (status) => {
    if (status === 'DONE') notice.notify('분석이 끝났어요', '왜이코드에서 결과를 확인해 주세요')
    if (status === 'FAILED') notice.notify('분석하지 못했어요', '왜이코드에서 이유를 확인해 주세요')
  },
)
const open = ref(false)
const title = ref('')
const isPublic = ref(false)
const note = ref('')
const linkText = ref('링크 복사')

// 고른 수준의 설명이 아직 없으면 만들어지는 동안 기억해 두었다가 다 되면 바꾼다
const wantedLevel = ref(null)
watch(
  () => wantedLevel.value && ctx.levelStore.entry(wantedLevel.value)?.status,
  (status) => {
    if (status === 'DONE') ctx.selectLevel(wantedLevel.value)
    if (status === 'DONE' || status === 'FAILED') wantedLevel.value = null
  },
)

watch(
  () => ctx.isDone.value,
  (done) => {
    if (!done) return
    fetchAnalysisConcepts(id.value)
      .then((res) => (conceptCount.value = (res.items ?? res.concepts ?? res).length))
      .catch(() => {})
  },
  { immediate: true },
)
watch(
  () => ctx.analysis.value,
  (a) => {
    if (!a) return
    title.value = a.title ?? a.project?.name ?? a.projectName ?? ''
    isPublic.value = !!a.isPublic
  },
  { immediate: true },
)

async function run(task, done) {
  note.value = ''
  try {
    await task()
    note.value = done
  } catch (e) {
    note.value = errorMessage(e)
  }
}
const saveTitle = () =>
  run(async () => {
    await updateAnalysis(id.value, { title: title.value.trim() })
    ctx.loadDetail?.()
  }, '저장했어요')
// 공개로 켜기는 남에게 보일 파일·가린 값을 먼저 확인하는 분석 도구에서 한다
async function togglePublic(event) {
  const box = event.target
  if (box.checked) {
    box.checked = false
    return router.push({ path: `/analyses/${id.value}/tools`, query: { view: 'manage' } })
  }
  const ok = await askConfirm('공개를 끌까요? 남이 더는 이 분석을 볼 수 없어요.', {
    confirmLabel: '공개 끄기',
  })
  if (ok) {
    await run(async () => {
      await updateVisibility(id.value, false)
      isPublic.value = false
    }, '공유 범위를 바꿨어요')
  }
  box.checked = isPublic.value
}
const copyLink = () =>
  run(async () => {
    const link = await createShareLink(id.value, 7)
    await navigator.clipboard.writeText(`${window.location.origin}/shared#${link.token}`)
    linkText.value = '복사했어요'
  }, '7일 동안 쓸 수 있는 링크예요')
async function remove() {
  if (!(await askConfirm('이 분석을 삭제할까요? 설명과 지도가 함께 지워져요.'))) return
  await run(async () => {
    await deleteAnalysis(id.value)
    router.push('/analyses')
  }, '')
}

const d = computed(() => {
  const analysis = ctx.analysis.value
  const status = ctx.status.value
  const running = !!status && !['DONE', 'FAILED'].includes(status.status)
  const failed = status?.status === 'FAILED'
  const base = { id: id.value, status, analysis, running: running || failed }
  base.cancelled = () => ctx.onCancelled?.()
  if (!analysis || !ctx.isDone.value) {
    return {
      ...base,
      wait: ctx.notFound.value ? '분석을 찾을 수 없어요' : ctx.loadError.value || '불러오는 중',
    }
  }
  const store = ctx.levelStore
  const view = store.overviewView(analysis.id)
  const overview = analysis.overview ?? {}
  const summary = (view.state === 'level' ? view.item.summary?.text : overview.summary) ?? ''
  const units = ctx.flowUnits.value
  const now = units.findIndex((u) => u.nextStage !== 'DONE')
  const STAGE = {
    READ: '읽기',
    CHECK: '확인',
    EXPLAIN: '직접 설명',
    INTERVIEW: '면접',
    DONE: '완료',
  }
  const next = ctx.journey.value?.next
  const action = next ? journeyAction(analysis.id, next) : null
  const prediction = comparePrediction(analysis.id, overview.apis?.length ?? 0)
  const stack = analysis.stackSummary
    ? analysis.stackSummary.split(/\s*[·,]\s*/)
    : (overview.techStack ?? [])
  const mine = ctx.mine.value && !ctx.guest.value
  return {
    ...base,
    wait: '',
    viewer: !ctx.mine.value,
    owner: analysis.owner?.nickname ?? '',
    sample: route.query.sample === '1',
    ov: summary.split(/(?<=[.!?。])\s+|\n/)[0] || title.value,
    stack: stack.slice(0, 6),
    segs: LEVELS.map((level) => {
      const on = (ctx.displayLevel.value ?? analysis.level) === level.value
      return {
        t: wantedLevel.value === level.value ? `${level.label} · 만드는 중` : level.label,
        on,
        bg: on ? '#10262E' : 'transparent',
        fg: on ? '#fff' : '#10262E',
        go: () => {
          const entry = store.entry(level.value)
          if (level.value === store.originalLevel || entry?.status === 'DONE') {
            wantedLevel.value = null
            ctx.selectLevel(level.value)
          } else {
            // 아직 없는 수준은 만들기를 요청하고, 다 되면 그 수준으로 바꾼다
            wantedLevel.value = level.value
            store.request(level.value)
          }
        },
      }
    }),
    mng: () => (mine ? (open.value = !open.value) : (note.value = '내 분석만 관리할 수 있어요')),
    op: open.value,
    ti: title.value,
    onTi: (event) => (title.value = event.target.value),
    saveT: saveTitle,
    scope: note.value || (isPublic.value ? '모두 공개' : '나만 보기'),
    pub: isPublic.value,
    onPub: togglePublic,
    link: copyLink,
    linkT: linkText.value,
    del: remove,
    fn: units.length,
    fl: units.slice(0, 5).map((u, i) => ({
      n: u.no,
      t: u.title,
      s: u.oneLine,
      st: STAGE[u.nextStage] ?? '',
      bg: u.nextStage === 'DONE' ? '#10262E' : i === now ? '#FF5C1A' : '#EDF2F1',
      fg: u.nextStage === 'DONE' ? '#fff' : '#10262E',
      go: () => router.push(`/analyses/${analysis.id}/learn/${u.id}`),
      to: {
        path: `/analyses/${analysis.id}/learn/${u.id}`,
        query: route.query.sample ? { sample: route.query.sample } : {},
      },
    })),
    flowNote: units.length
      ? ''
      : ctx.flowNone.value
        ? '아직 기능을 정리하지 않았어요'
        : '기능을 정리하는 중이에요',
    canMake: mine && ctx.flowNone.value,
    make: () => ctx.makeFlows(),
    apis: overview.apis?.length ?? 0,
    files: analysis.fileCount ?? 0,
    concepts: conceptCount.value ?? 0,
    gd: !!prediction,
    gt: prediction
      ? prediction.correct
        ? `예측이 맞았어요. API는 ${overview.apis?.length ?? 0}개예요`
        : `내 예측은 ${prediction.label}, 실제는 ${overview.apis?.length ?? 0}개예요`
      : '',
    mapTo: `/analyses/${analysis.id}/map`,
    nxT: action?.label ?? '지도에서 시작하기',
    nxGo: () => router.push(action?.to ?? `/analyses/${analysis.id}/map`),
  }
})

// 남의 분석에서 보여 주는 표. 진도 색 없이 파랑 한 가지
const viewedId = computed(() => (!ctx.mine.value && ctx.isDone.value ? id.value : null))
const viewed = useFlowRoutes(viewedId)
const rows = computed(() =>
  routeRows(viewed.value).map((r) => ({
    ...r,
    color: '#1F46F0',
    to: {
      path: r.to,
      query: route.query.sample ? { sample: route.query.sample } : {},
    },
  })),
)
const depths = computed(() => ctx.analysis.value?.stackDepths ?? [])
const counts = computed(() => [
  [d.value.apis, 'API'],
  [d.value.files, '파일'],
  [d.value.concepts, '개념'],
])
</script>
