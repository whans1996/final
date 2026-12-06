<script setup>
// 관리자 설명 신고·수준 지표 (WP-6 F4 AC26). 수준별 표(설명 묶음 수·이유별 "틀렸어요" 신고·수준 안 맞음 비율)와
// 수준 전환 방향 표, 기간 선택(7·30·90일). 신고가 하나도 없으면 "아직 신고가 없어요"를 보인다.
import { computed, onMounted, ref } from 'vue'
import { fetchExplanationReportStats } from '@/api/adminExplanationReports'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { LEVELS } from '@/utils/authValidation'
import { REPORT_REASONS } from '@/utils/explanationParagraphs'
import AsyncState from '@/components/common/AsyncState.vue'

const PERIODS = [7, 30, 90]

const days = ref(30)
const stats = ref(null)
const loading = ref(true)
const error = ref('')
const latest = useLatestRequest()

const labelOf = (level) => LEVELS.find((l) => l.value === level)?.label ?? level
const totalReports = computed(() =>
  (stats.value?.levels ?? []).reduce(
    (sum, l) => sum + REPORT_REASONS.reduce((s, r) => s + (l.reports?.[r.value] ?? 0), 0),
    0,
  ),
)
const percent = (rate) => `${Math.round(rate * 1000) / 10}%`

const CELL = 'border-b border-border p-2 text-left align-top'

async function load() {
  const request = latest.begin()
  loading.value = true
  error.value = ''
  try {
    const result = await fetchExplanationReportStats(days.value, { signal: request.signal })
    if (request.isCurrent()) stats.value = result
  } catch (e) {
    if (request.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

function choose(period) {
  if (period === days.value) return
  days.value = period
  load()
}

onMounted(load)
</script>

<template>
  <div class="flex flex-col gap-6">
    <header class="flex flex-col gap-2">
      <h1 class="m-0">설명 신고·수준 지표</h1>
      <p class="text-sm text-text-muted">
        수준별로 만든 설명 묶음과 "틀렸어요" 신고를 봅니다. 수준 안 맞음 비율은 "수준이 안 맞아요"
        신고가 하나라도 있는 묶음의 비율이에요.
      </p>
      <div class="flex flex-wrap gap-2" role="group" aria-label="기간">
        <button
          v-for="period in PERIODS"
          :key="period"
          type="button"
          class="cursor-pointer rounded-full border px-3 py-1 text-sm font-semibold"
          :class="
            period === days
              ? 'border-primary bg-primary-soft text-primary'
              : 'border-border bg-surface text-text hover:bg-bg'
          "
          :aria-pressed="period === days ? 'true' : 'false'"
          :data-days="period"
          @click="choose(period)"
        >
          {{ period }}일
        </button>
      </div>
    </header>

    <AsyncState :loading="loading" :error="error" @retry="load">
      <template v-if="stats">
        <p v-if="totalReports === 0" class="text-text-muted" data-state="no-reports">
          아직 신고가 없어요
        </p>

        <section class="flex flex-col gap-2" data-section="level-stats">
          <h2 class="m-0 text-base">수준별</h2>
          <div class="overflow-x-auto">
            <table class="w-full border-collapse text-sm">
              <thead>
                <tr>
                  <th scope="col" :class="CELL" class="font-semibold text-text-muted">수준</th>
                  <th scope="col" :class="CELL" class="font-semibold text-text-muted">설명 묶음</th>
                  <th
                    v-for="reason in REPORT_REASONS"
                    :key="reason.value"
                    scope="col"
                    :class="CELL"
                    class="font-semibold text-text-muted"
                  >
                    {{ reason.label }}
                  </th>
                  <th scope="col" :class="CELL" class="font-semibold text-text-muted">
                    수준 안 맞음 비율
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in stats.levels" :key="row.level" :data-level="row.level">
                  <th scope="row" :class="CELL" class="font-semibold">{{ labelOf(row.level) }}</th>
                  <td :class="CELL">{{ row.explanationSets }}</td>
                  <td v-for="reason in REPORT_REASONS" :key="reason.value" :class="CELL">
                    {{ row.reports?.[reason.value] ?? 0 }}
                  </td>
                  <td :class="CELL" data-cell="mismatch-rate">
                    {{ percent(row.levelMismatchRate) }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="mt-6 flex flex-col gap-2" data-section="switch-stats">
          <h2 class="m-0 text-base">수준 전환 방향</h2>
          <p v-if="!stats.switches.length" class="text-sm text-text-muted">
            이 기간에 만든 수준 전환이 없어요
          </p>
          <div v-else class="overflow-x-auto">
            <table class="w-full border-collapse text-sm">
              <thead>
                <tr>
                  <th scope="col" :class="CELL" class="font-semibold text-text-muted">원래 수준</th>
                  <th scope="col" :class="CELL" class="font-semibold text-text-muted">만든 수준</th>
                  <th scope="col" :class="CELL" class="font-semibold text-text-muted">완료 수</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="s in stats.switches" :key="`${s.from}-${s.to}`" data-switch>
                  <td :class="CELL">{{ labelOf(s.from) }}</td>
                  <td :class="CELL">{{ labelOf(s.to) }}</td>
                  <td :class="CELL">{{ s.count }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>
    </AsyncState>
  </div>
</template>
