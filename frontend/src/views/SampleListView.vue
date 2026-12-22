<script setup>
// 샘플 체험 목록 (WP-4 AC16·AC17). 로그인 없이 미리 만든 공개 분석을 고르고, /analyses/{id}?sample=1로 간다.
// NU-1e AC-E6 (Q-Home-Analyze 보드 "샘플"): 샘플마다 카드(640 이상 2열, 1024 이상 3열) 위에 미니 코드 지도(QCodeMap3D)를 둔다.
// UX-16: 랜딩에 있던 샘플 투어·샘플 분석 결과(LandingSampleWay, #sample)를 목록 위에 둔다.
// 포인터를 올리거나 포커스하면 요청 점이 맨 위 층에서 맨 아래 층으로 0.5초에 내려간다("누를 때" 연출, 반복 없음).
// 동작 줄이기면 점이 바로 그 층에 있다(QCodeMap3D). 지도는 장식(aria-hidden)이고 읽을 글은 제목·수준·개수다.
// 샘플 응답에 층 정보가 없어 지도는 모든 샘플이 같은 일반 층(요청이 지나는 길)을 보인다.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchSamples } from '@/api/samples'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import RowList from '@/components/common/RowList.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import QCodeMap3D from '@/components/motion/QCodeMap3D.vue'
import LandingSampleWay from '@/views/landing/LandingSampleWay.vue'

const auth = useAuthStore()
const route = useRoute()
const still = computed(() => route.query.motion === 'off')
const samples = ref([])
const loading = ref(true)
const loadError = ref('')

const levelLabel = (value) => LEVELS.find((l) => l.value === value)?.label ?? value

const MAP_LAYERS = [
  { name: '필터·설정', files: [] },
  { name: '컨트롤러', files: [] },
  { name: '서비스', files: [] },
  { name: '저장소·DB', files: [] },
]
const AT_TOP = { layer: 0 }
const AT_BOTTOM = { layer: MAP_LAYERS.length - 1 }
// 포인터가 올라가 있거나 포커스한 샘플 id. 그 카드의 요청 점만 맨 아래 층으로 간다
const active = ref(null)
const activate = (id) => (active.value = id)
const deactivate = (id) => {
  if (active.value === id) active.value = null
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    samples.value = await fetchSamples()
  } catch (error) {
    samples.value = []
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="mx-auto flex max-w-[1080px] flex-col gap-5 py-8">
    <div class="flex flex-col gap-2">
      <h1 class="m-0">샘플 체험</h1>
      <p class="m-0 text-text-muted">
        미리 분석해 둔 프로젝트로 설명 → 개념 카드 → 퀴즈를 차례로 둘러봐요. 퀴즈 결과는 저장하지
        않아요.
      </p>
    </div>
    <LandingSampleWay :still="still" />

    <h2 class="m-0 mt-10 text-xl">미리 분석한 프로젝트</h2>
    <RowList
      framed
      v-if="loading || loadError || samples.length === 0"
      :loading="loading"
      :error="loadError"
      :empty="samples.length === 0"
      empty-message="준비된 샘플이 없어요"
      @retry="load"
    />
    <ul v-else class="m-0 grid list-none grid-cols-1 gap-5 p-0 sm:grid-cols-2 lg:grid-cols-3">
      <li v-for="sample in samples" :key="sample.analysisId" class="min-w-0">
        <RouterLink
          :to="{
            name: 'analysis-overview',
            params: { id: sample.analysisId },
            query: { sample: '1' },
          }"
          class="flex h-full flex-col overflow-hidden rounded-md border border-border bg-surface text-text no-underline shadow-1 transition-colors hover:border-evidence focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary dark:bg-surface-raised"
          :data-sample-id="sample.analysisId"
          @pointerenter="activate(sample.analysisId)"
          @pointerleave="deactivate(sample.analysisId)"
          @focus="activate(sample.analysisId)"
          @blur="deactivate(sample.analysisId)"
        >
          <span
            class="block overflow-hidden border-b border-border bg-surface-2"
            data-role="sample-map"
            :data-active="active === sample.analysisId ? 'true' : undefined"
          >
            <QCodeMap3D
              :layers="MAP_LAYERS"
              :current="active === sample.analysisId ? AT_BOTTOM : AT_TOP"
              :size="110"
              :gap="24"
            />
          </span>
          <span class="flex flex-col gap-1.5 px-5 pt-4 pb-5">
            <strong class="text-lg wrap-anywhere">{{ sample.title }}</strong>
            <span class="font-mono text-sm text-text-muted">
              {{ levelLabel(sample.level) }} · 파일 {{ sample.fileCount }} · 개념
              {{ sample.conceptCount }} · 퀴즈 {{ sample.quizQuestionCount }}
            </span>
          </span>
        </RouterLink>
      </li>
    </ul>
    <!-- UX-1 (배포 점검 12-18): 샘플이 아직 없으면(운영 SAMPLE_ANALYSIS_IDS 전) 빈 화면에서 끝나지 않게
         위에 있는 예시 분석 절(#sample)로 잇는다 -->
    <BaseButton
      v-if="!loading && !loadError && samples.length === 0"
      :to="{ path: '/samples', hash: '#sample' }"
      class="self-start"
      data-action="landing-sample"
    >
      예시 분석 결과 둘러보기
    </BaseButton>
    <BaseButton
      :to="auth.isLoggedIn ? { name: 'analysis-new' } : { name: 'signup' }"
      variant="secondary"
      class="self-start"
      data-action="sample-cta"
    >
      {{ auth.isLoggedIn ? '내 코드로 분석하기' : '가입하고 내 코드로 분석하기' }}
    </BaseButton>
  </section>
</template>
