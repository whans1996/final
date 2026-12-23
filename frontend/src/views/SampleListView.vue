<script setup>
// 샘플 체험 목록 (WP-4 AC16·AC17). 로그인 없이 미리 만든 공개 분석을 고르고, /analyses/{id}?sample=1로 간다.
// UX-18 시안 samples: 샘플마다 표지판이 붙은 눌리는 칸 하나. 칸을 가리키거나 포커스하면 표지판이 "?"에서 "!"로 바뀐다.
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ChevronRight } from 'lucide-vue-next'
import { fetchSamples } from '@/api/samples'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import SectionTabs from '@/components/common/SectionTabs.vue'
import RowList from '@/components/common/RowList.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from '@/views/landing/links'
import WaySign from '@/components/way/WaySign.vue'

const auth = useAuthStore()
const samples = ref([])
const loading = ref(true)
const loadError = ref('')

const levelLabel = (value) => LEVELS.find((l) => l.value === value)?.label ?? value

// 포인터가 올라가 있거나 포커스한 샘플 id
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
  <section class="mx-auto flex w-full max-w-[60rem] flex-col gap-5 pt-6 pb-10 sm:gap-6 sm:pt-8">
    <div class="flex flex-col gap-2">
      <SectionTabs v-if="auth.isLoggedIn" section="projects" class="min-w-0 pt-0!" />
      <h1 class="m-0 text-xl leading-tight font-black tracking-[-0.03em]">
        어떤 길을 먼저 걸어 볼까요?
      </h1>
      <p class="m-0 text-base break-keep text-text-muted">
        미리 분석해 둔 프로젝트로 설명 → 개념 카드 → 퀴즈를 차례로 둘러봐요.
      </p>
    </div>
    <RowList
      v-if="loading || loadError || samples.length === 0"
      :loading="loading"
      :error="loadError"
      :empty="samples.length === 0"
      empty-message="준비된 샘플이 없어요"
      class="py-2! text-lg font-bold text-text!"
      @retry="load"
    />
    <ul v-else class="m-0 flex list-none flex-col gap-4 p-0">
      <li v-for="sample in samples" :key="sample.analysisId" class="min-w-0">
        <RouterLink
          :to="{
            name: 'analysis-overview',
            params: { id: sample.analysisId },
            query: { sample: '1' },
          }"
          class="press flex items-center gap-4 rounded-md bg-surface p-5 text-text no-underline [--edge:var(--vn-edge)] [--line:var(--vn-edge)] hover:bg-code-bg focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary sm:gap-5 sm:px-6"
          :data-sample-id="sample.analysisId"
          @pointerenter="activate(sample.analysisId)"
          @pointerleave="deactivate(sample.analysisId)"
          @focus="activate(sample.analysisId)"
          @blur="deactivate(sample.analysisId)"
        >
          <WaySign :known="active === sample.analysisId" :size="52" data-role="sample-sign" />
          <span class="flex min-w-0 flex-1 flex-col gap-1.5">
            <strong class="text-lg leading-snug font-bold wrap-anywhere">{{ sample.title }}</strong>
            <span class="flex flex-wrap items-center gap-x-2.5 gap-y-1.5 text-sm text-text-muted">
              <span class="rounded-[8px] bg-surface-2 px-2 py-0.5 font-bold text-text">{{
                levelLabel(sample.level)
              }}</span>
              <span
                >파일 {{ sample.fileCount }} · 개념 {{ sample.conceptCount }} · 퀴즈
                {{ sample.quizQuestionCount }}</span
              >
            </span>
          </span>
          <ChevronRight class="size-6 shrink-0" aria-hidden="true" />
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
    <p class="m-0 text-sm text-text-muted">
      샘플은 가입하지 않아도 볼 수 있어요. 퀴즈 결과는 저장하지 않아요.
    </p>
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
