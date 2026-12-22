<script setup>
// 시안(12-23) Intro: 30초·2분 소개와 기술 선택
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { downloadPortfolio, fetchPitch, requestPitch, saveScript } from '@/api/pitches'
import { errorMessage } from '@/api/http'
import { saveBlob } from '@/utils/pitchFormat'
import DcShell from '../../chrome/DcShell.vue'
import { useToast } from '../../chrome/useToast'
import { useProject } from './useProject'

const { loading, error, analysisId, load } = useProject()
const { toast, say } = useToast()

const pitch = ref(null)
const editing = ref([false, false])
const draft = ref(['', ''])
const failed = ref('')
let alive = true

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const script = computed(() => pitch.value?.editedScript ?? pitch.value?.content ?? null)
const cards = computed(() =>
  [
    ['30초', script.value?.shortScript],
    ['2분', script.value?.longScript],
  ].map(([h, x]) => ({ h, x: x ?? '' })),
)
const choices = computed(() =>
  (pitch.value?.content?.techChoices ?? []).map((c) => {
    const e = [c.evidence ?? []].flat()[0]
    return {
      name: c.name,
      role: c.role,
      alt: [c.alternatives ?? []].flat().join(', '),
      give: c.tradeoff,
      at: e?.path ? `${e.path.split('/').pop()}:${e.startLine}` : '',
    }
  }),
)

async function read() {
  if (!analysisId.value) return
  failed.value = ''
  try {
    let result = await fetchPitch(analysisId.value)
    pitch.value = result
    while (alive && result.status === 'PENDING') {
      await sleep(2000)
      result = await fetchPitch(analysisId.value)
      pitch.value = result
    }
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
watch(analysisId, read)

async function make() {
  try {
    await requestPitch(analysisId.value)
    await read()
  } catch (e) {
    failed.value = errorMessage(e)
  }
}

async function edit(i) {
  if (!editing.value[i]) {
    draft.value[i] = cards.value[i].x
    editing.value[i] = true
    return
  }
  const next = [cards.value[0].x, cards.value[1].x]
  next[i] = draft.value[i]
  try {
    await saveScript(analysisId.value, { shortScript: next[0], longScript: next[1] })
    editing.value[i] = false
    say('저장했어요')
    await read()
  } catch (e) {
    say(errorMessage(e))
  }
}

async function copy(text) {
  try {
    await navigator.clipboard.writeText(text)
    say('복사했어요')
  } catch {
    say('복사하지 못했어요')
  }
}

async function download() {
  try {
    const { blob, filename } = await downloadPortfolio(analysisId.value)
    saveBlob(blob, filename)
    say(`${filename}로 내보냈어요`)
  } catch (e) {
    say(errorMessage(e))
  }
}

onBeforeUnmount(() => (alive = false))
</script>

<template>
  <DcShell current="prep" tab="소개·기술 선택">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="error || failed" class="er" role="alert">
        {{ error || failed }}
        <button type="button" class="lk" @click="error ? load() : read()">다시 시도</button>
      </p>
      <template v-else>
        <div class="r">
          <h1 class="g">이 프로젝트를 소개해 주세요</h1>
          <span class="ai">AI 초안</span>
          <button v-if="script" type="button" class="b wt" @click="download">
            Markdown 내보내기
          </button>
        </div>
        <div
          v-if="!script"
          class="c"
          style="flex: 1; align-items: center; justify-content: center; text-align: center"
        >
          <RouterLink v-if="!analysisId" class="b or big" to="/analyses/new">분석 요청</RouterLink>
          <p v-else-if="!pitch || pitch.status === 'PENDING'" role="status">
            {{ pitch ? '소개를 만들고 있어요' : '불러오는 중' }}
          </p>
          <template v-else>
            <h2 style="font-size: 32px; font-weight: 900">아직 소개가 없어요</h2>
            <p v-if="pitch.errorMessage" class="er">{{ pitch.errorMessage }}</p>
            <button type="button" class="b or big" @click="make">소개 만들기</button>
          </template>
        </div>
        <template v-else>
          <div
            class="cols"
            style="display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.5fr); gap: 20px"
          >
            <section v-for="(t, i) in cards" :key="t.h" class="w c">
              <div class="r">
                <h2 class="g">{{ t.h }}</h2>
                <span class="s mu">{{ (editing[i] ? draft[i] : t.x).length }}자</span>
              </div>
              <textarea
                v-if="editing[i]"
                v-model="draft[i]"
                class="ta"
                :aria-label="`${t.h} 소개`"
                style="flex: 1; min-height: 200px"
              ></textarea>
              <p v-else style="font-size: 19px; line-height: 1.75; flex: 1">{{ t.x }}</p>
              <div class="r" style="gap: 8px">
                <button type="button" class="b" @click="edit(i)">
                  {{ editing[i] ? '저장하기' : '고치기' }}
                </button>
                <button type="button" class="b" @click="copy(t.x)">복사</button>
              </div>
            </section>
          </div>
          <section class="d g">
            <h2>기술 선택</h2>
            <ul>
              <li
                v-for="c in choices"
                :key="c.name"
                class="li"
                style="border-color: #c0cdcf; flex-wrap: wrap"
              >
                <strong style="font-size: 20px; width: 180px">{{ c.name }}</strong>
                <span style="flex: 1 1 170px"
                  ><span class="s mu">역할</span><br />{{ c.role }}</span
                >
                <span style="flex: 1 1 170px"><span class="s mu">대안</span><br />{{ c.alt }}</span>
                <span style="flex: 1 1 170px"
                  ><span class="s mu">포기한 것</span><br />{{ c.give }}</span
                >
                <span class="mono s">{{ c.at }}</span>
              </li>
            </ul>
          </section>
        </template>
      </template>
      <div class="r" style="justify-content: flex-end">
        <RouterLink
          class="lk"
          :to="`/projects/${$route.params.id}/interview/manage?tab=pitch`"
          data-action="manage"
          >지난 기록 관리</RouterLink
        >
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
