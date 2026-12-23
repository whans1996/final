<script setup>
// 샘플 체험 목록 (WP-4 AC16·AC17). 로그인 없이 미리 만든 공개 분석을 고르고, /analyses/{id}?sample=1로 간다.
// NU-1e AC-E6 (Q-Home-Analyze 보드 "샘플"): 샘플마다 카드(640 이상 2열, 1024 이상 3열) 위에 미니 코드 지도(QCodeMap3D)를 둔다.
// 포인터를 올리거나 포커스하면 요청 점이 맨 위 층에서 맨 아래 층으로 0.5초에 내려간다("누를 때" 연출, 반복 없음).
// 동작 줄이기면 점이 바로 그 층에 있다(QCodeMap3D). 지도는 장식(aria-hidden)이고 읽을 글은 제목·수준·개수다.
// 샘플 응답에 층 정보가 없어 지도는 모든 샘플이 같은 일반 층(요청이 지나는 길)을 보인다.
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchSamples } from '@/api/samples'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import SectionTabs from '@/components/common/SectionTabs.vue'
import RowList from '@/components/common/RowList.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from '@/views/landing/links'
import QCodeMap3D from '@/components/motion/QCodeMap3D.vue'

const auth = useAuthStore()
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
  <section class="flex flex-col gap-5 pt-6 pb-8 sm:gap-6 sm:pt-7">
    <div class="flex flex-col gap-2">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <h1 class="m-0 text-xl font-black sm:text-2xl">샘플 체험</h1>
        <SectionTabs v-if="auth.isLoggedIn" section="projects" class="min-w-0 pt-0!" />
      </div>
      <p class="m-0 text-text-muted">
        미리 분석해 둔 프로젝트로 설명 → 개념 카드 → 퀴즈를 차례로 둘러봐요. 퀴즈 결과는 저장하지
        않아요.
      </p>
    </div>
    <RowList
      v-if="loading || loadError || samples.length === 0"
      :loading="loading"
      :error="loadError"
      :empty="samples.length === 0"
      empty-message="준비된 샘플이 없어요"
      class="rounded-md bg-surface p-5! text-lg font-bold text-text! sm:p-7!"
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
          class="flex h-full flex-col overflow-hidden rounded-md bg-surface text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary transition-shadow hover:ring-2 hover:ring-rail"
          :data-sample-id="sample.analysisId"
          @pointerenter="activate(sample.analysisId)"
          @pointerleave="deactivate(sample.analysisId)"
          @focus="activate(sample.analysisId)"
          @blur="deactivate(sample.analysisId)"
        >
          <span
            class="block overflow-hidden bg-surface-2"
            data-role="sample-map"
            :data-active="active === sample.analysisId ? 'true' : undefined"
          >
            <QCodeMap3D
              :layers="MAP_LAYERS"
              :current="active === sample.analysisId ? AT_BOTTOM : AT_TOP"
              :size="110"
              :gap="36"
            />
          </span>
          <span class="flex flex-col gap-1.5 p-5 sm:p-7">
            <strong class="text-lg wrap-anywhere">{{ sample.title }}</strong>
            <span class="text-sm text-text-muted">
              {{ levelLabel(sample.level) }} · 파일 {{ sample.fileCount }} · 개념
              {{ sample.conceptCount }} · 퀴즈 {{ sample.quizQuestionCount }}
            </span>
          </span>
        </RouterLink>
      </li>
    </ul>
    <!-- UX-1 (배포 점검 12-18): 샘플이 아직 없으면(운영 SAMPLE_ANALYSIS_IDS 전) 빈 화면에서 끝나지 않게
         랜딩에 넣어 둔 예시 분석으로 잇는다. 랜딩은 비회원 전용이라 비회원에게만 보인다 -->
    <BaseButton
      v-if="!loading && !loadError && samples.length === 0 && !auth.isLoggedIn"
      :to="{ path: '/', hash: '#sample' }"
      class="self-start"
      data-action="landing-sample"
    >
      예시 분석 결과 둘러보기
    </BaseButton>
    <BaseButton
      :to="auth.isLoggedIn ? { name: 'analysis-new' } : SIGNUP_TO"
      variant="secondary"
      class="self-start"
      data-action="sample-cta"
    >
      {{ auth.isLoggedIn ? '내 코드로 분석하기' : '가입하고 내 코드로 분석하기' }}
    </BaseButton>
  </section>
</template>
