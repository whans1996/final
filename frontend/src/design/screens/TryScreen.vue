<script setup>
// 시안(12-23) Try: 샘플 흐름 체험은 배우기 화면의 비회원 모습이다. 첫 공개 샘플의 흐름으로 보낸다
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchFlowUnits } from '@/api/analyses'
import { fetchSamples } from '@/api/samples'
import DcShell from '../chrome/DcShell.vue'

const route = useRoute()
const router = useRouter()
const state = ref('loading')

onMounted(async () => {
  try {
    const id = Number(route.query.analysis) || (await fetchSamples())[0]?.analysisId
    let unit = Number(route.query.unit)
    if (id && !unit) unit = (await fetchFlowUnits(id)).units?.find((u) => u.stepCount > 0)?.id
    if (!id || !unit) {
      state.value = 'empty'
      return
    }
    await router.replace({ path: `/analyses/${id}/learn/${unit}`, query: { sample: '1' } })
  } catch {
    state.value = 'error'
  }
})
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <h1>샘플 기능 따라가 보기</h1>
      <section class="w c">
        <p v-if="state === 'loading'" role="status">불러오는 중</p>
        <template v-else>
          <p v-if="state === 'error'" class="er" role="alert">샘플을 불러오지 못했어요.</p>
          <p v-else>아직 체험할 샘플이 없어요.</p>
          <p class="r">
            <RouterLink class="b or" to="/signup">가입하고 내 코드 분석하기</RouterLink>
            <RouterLink class="b" to="/">처음으로</RouterLink>
          </p>
        </template>
      </section>
    </div>
  </DcShell>
</template>
