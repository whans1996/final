<template>
  <DcShell current="projects" tab="분석요청">
    <div class="pg">
      <div class="r">
        <div class="g" style="flex: 1 1 340px">
          <h1 role="status">{{ d.say }}</h1>
          <p>{{ d.pct }}% · {{ d.eta }}</p>
        </div>
        <button type="button" class="b wt" @click="d.later($event)">끝나면 알림 받기</button
        ><button type="button" class="b wt" @click="d.stop($event)">분석 취소</button>
      </div>
      <ol aria-label="분석 단계" style="display: flex; position: relative" class="run">
        <template v-for="(s, sIndex) in d.st" :key="sIndex"
          ><li
            style="
              flex: 1;
              position: relative;
              display: flex;
              flex-direction: column;
              align-items: center;
              gap: 10px;
              text-align: center;
            "
          >
            <span
              aria-hidden="true"
              :style="`position:absolute;left:-50%;width:100%;top:17px;height:10px;background:${s.ln};opacity:${s.lo}`"
            ></span
            ><span
              :style="`position:relative;z-index:1;width:44px;height:44px;border-radius:22px;box-sizing:border-box;border:6px solid ${s.bd};background:${s.bg}`"
            ></span
            ><strong style="font-size: 16px; white-space: nowrap">{{ s.t }}</strong>
          </li></template
        >
      </ol>
      <div
        class="cols"
        style="
          flex: 1;
          display: grid;
          grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr);
          gap: 20px;
        "
      >
        <section class="d c" style="justify-content: center; gap: 22px">
          <h2>먼저 찾은 것</h2>
          <template v-if="d.p0"
            ><p style="font-size: 19px">코드를 읽으면 여기에 하나씩 보여요.</p></template
          ><template v-if="d.p1"
            ><p
              class="drop"
              style="
                font-size: clamp(24px, 2.2vw, 32px);
                font-weight: 900;
                letter-spacing: -0.04em;
                line-height: 1.4;
              "
            >
              {{ d.oneLiner }}
            </p></template
          ><template v-if="d.p2"
            ><p class="drop r" style="gap: 8px">
              <span v-for="x in d.stack" :key="x" class="t" style="background: #fff">{{ x }}</span>
            </p></template
          ><template v-if="d.p3"
            ><ol
              class="drop"
              aria-label="찾은 계층"
              style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px"
            >
              <li
                v-for="x in d.layers"
                :key="x"
                style="
                  background: #fff;
                  border-radius: 20px;
                  padding: 20px 8px;
                  display: grid;
                  place-items: center;
                  text-align: center;
                  font-weight: 800;
                "
              >
                {{ x }}
              </li>
            </ol></template
          >
        </section>
        <section class="w c">
          <h2>기다리는 동안 맞혀 보기</h2>
          <p style="font-size: 26px; font-weight: 900; letter-spacing: -0.035em; line-height: 1.35">
            이 프로젝트에 API가 몇 개일까요?
          </p>
          <template v-for="(o, oIndex) in d.opts" :key="oIndex"
            ><button
              type="button"
              class="b"
              @click="o.go($event)"
              :aria-pressed="o.on"
              :style="`min-height:60px;background:${o.bg};color:${o.fg}`"
            >
              {{ o.t }}
            </button></template
          >
          <p style="margin-top: auto">{{ d.note }}</p>
        </section>
      </div>
    </div>
  </DcShell>
</template>

<script setup>
// 분석하는 중 (UX-16 시안 12-23 A-Run). 진행은 상태를 2초마다 물어보고, 끝나면 부모(한눈에)가 결과를 그린다.
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { cancelAnalysis } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { askConfirm } from '@/composables/useConfirmDialog'
import { analysisSteps } from '@/utils/analysisSteps'
import { API_GUESSES, loadPrediction, savePrediction } from '@/utils/analysisPrediction'
import DcShell from '../chrome/DcShell.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** GET /analyses/{id}/status */
  status: { type: Object, default: null },
  /** GET /analyses/{id} (개요가 준비되기 전에는 overview가 없다) */
  analysis: { type: Object, default: null },
})
const emit = defineEmits(['cancelled'])
const router = useRouter()
const guess = ref(loadPrediction(props.analysisId))
const message = ref('')

async function stop() {
  const ok = await askConfirm('분석을 취소할까요? 지금까지 만든 설명은 남지 않아요.', {
    confirmLabel: '분석 취소',
  })
  if (!ok) return
  try {
    await cancelAnalysis(props.analysisId)
    emit('cancelled')
    router.push('/analyses')
  } catch (e) {
    message.value = errorMessage(e)
  }
}

const d = computed(() => {
  const s = props.status
  const a = props.analysis
  const failed = s?.status === 'FAILED'
  const steps = s ? analysisSteps(s) : []
  const overview = a?.overview
  const name = a?.project?.name ?? a?.title ?? '내 코드'
  const stack = (overview?.techStack ?? []).map((x) => (typeof x === 'string' ? x : x.name))
  const layers = (overview?.layers ?? []).map((x) => (typeof x === 'string' ? x : x.name))
  return {
    say: failed ? '분석하지 못했어요' : `${name}를 분석하고 있어요`,
    pct: Math.round(s?.progress ?? 0),
    eta: failed
      ? (s.errorMessage ?? '다시 요청해 주세요')
      : message.value || '다른 화면에 가 있어도 계속돼요',
    later: () => router.push('/dashboard'),
    stop,
    st: steps.map((x, i) => ({
      t: x.label,
      ln: x.state === 'pending' ? '#C0CDCF' : '#FF5C1A',
      lo: i ? 1 : 0,
      bg: x.state === 'done' ? '#FF5C1A' : '#fff',
      bd: x.state === 'done' ? '#FF5C1A' : x.state === 'pending' ? '#C0CDCF' : '#10262E',
    })),
    p0: !overview,
    p1: !!overview,
    p2: stack.length > 0,
    p3: layers.length > 0,
    oneLiner: overview?.oneLine ?? overview?.summary ?? '',
    stack,
    layers: layers.slice(0, 4),
    opts: API_GUESSES.map((g) => ({
      t: g.label,
      on: guess.value === g.value,
      go: () => {
        guess.value = g.value
        savePrediction(props.analysisId, g.value)
      },
      bg: guess.value === g.value ? '#1F46F0' : '#EDF2F1',
      fg: guess.value === g.value ? '#fff' : '#10262E',
    })),
    note: guess.value
      ? '분석이 끝나면 답을 알려 드려요.'
      : '고르면 분석이 끝난 뒤 답과 비교해 봐요.',
  }
})
</script>
