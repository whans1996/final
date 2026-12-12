<script setup>
// 샘플 체험 목록 (WP-4 AC16·AC17). 로그인 없이 미리 만든 공개 분석을 고르고, /analyses/{id}?sample=1로 간다.
import { onMounted, ref } from 'vue'
import { fetchSamples } from '@/api/samples'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import RowList from '@/components/common/RowList.vue'
import RowItem from '@/components/common/RowItem.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const auth = useAuthStore()
const samples = ref([])
const loading = ref(true)
const loadError = ref('')

const levelLabel = (value) => LEVELS.find((l) => l.value === value)?.label ?? value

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
  <section class="mx-auto flex max-w-3xl flex-col gap-4 py-8">
    <div class="flex flex-col gap-2">
      <h1 class="m-0">샘플 체험</h1>
      <p class="m-0 text-text-muted">
        미리 분석해 둔 프로젝트로 설명 → 개념 카드 → 퀴즈를 차례로 둘러봐요. 퀴즈 결과는 저장하지
        않아요.
      </p>
    </div>
    <RowList
      :loading="loading"
      :error="loadError"
      :empty="samples.length === 0"
      empty-message="준비된 샘플이 없어요"
      @retry="load"
    >
      <RowItem
        v-for="sample in samples"
        :key="sample.analysisId"
        :to="{
          name: 'analysis-detail',
          params: { id: sample.analysisId },
          query: { sample: '1' },
        }"
        :data-sample-id="sample.analysisId"
      >
        <span class="flex flex-col gap-0.5">
          <strong class="wrap-anywhere">{{ sample.title }}</strong>
          <span class="font-mono text-sm text-text-muted">
            {{ levelLabel(sample.level) }} · 파일 {{ sample.fileCount }} · 개념
            {{ sample.conceptCount }} · 퀴즈 {{ sample.quizQuestionCount }}
          </span>
        </span>
      </RowItem>
    </RowList>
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
