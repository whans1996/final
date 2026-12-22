<script setup>
// 샘플 분석 목록. 고르면 시안의 Sample(남의 분석 한눈에)로 간다
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchSamples } from '@/api/samples'
import { errorMessage } from '@/api/http'
import { levelLabel } from '@/components/team/teamLabels'
import DcShell from '../chrome/DcShell.vue'

const samples = ref([])
const loading = ref(true)
const failed = ref('')

onMounted(async () => {
  try {
    samples.value = await fetchSamples()
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <DcShell current="projects">
    <div class="pg">
      <h1>샘플 분석</h1>
      <section class="w g">
        <p v-if="loading" role="status">불러오는 중</p>
        <p v-else-if="failed" class="er" role="alert">{{ failed }}</p>
        <p v-else-if="!samples.length">아직 준비된 샘플이 없어요.</p>
        <ul v-else>
          <li v-for="s in samples" :key="s.analysisId">
            <RouterLink
              class="li"
              :to="{ path: `/analyses/${s.analysisId}`, query: { sample: '1' } }"
              style="min-height: 96px"
            >
              <strong class="g" style="font-size: 22px">{{ s.title || s.projectName }}</strong>
              <span class="t">{{ levelLabel(s.level) }}</span>
              <span class="s mu">파일 {{ s.fileCount }} · 개념 {{ s.conceptCount }}</span>
            </RouterLink>
          </li>
        </ul>
      </section>
      <p class="r" style="justify-content: flex-end">
        <RouterLink class="b or big" to="/try">샘플 흐름 따라가 보기</RouterLink>
      </p>
    </div>
  </DcShell>
</template>
