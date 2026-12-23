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
import ReportTabs from '@/components/admin/ReportTabs.vue'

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

// 시안 Q-Settings-Admin 표: 둥근 1px 선 상자, 머리 줄은 surface-2 바탕의 작은 글자 (NU-1h AC-H3)
const CELL = 'border-t border-border px-5 py-3 text-left whitespace-nowrap align-middle'
const HEAD = 'px-5 py-3 text-left text-sm font-semibold whitespace-nowrap text-text-muted'
const TABLE_BOX = 'overflow-x-auto rounded-md bg-surface px-2 py-2 sm:px-3'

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
    <!-- NU-1h AC-H3: 신고 3종이 같은 탭 머리를 쓴다 (탭 = RouterLink, 라우트 그대로) -->
    <ReportTabs />
    <header class="flex flex-col gap-3">
      <h2 class="m-0 text-lg font-bold">설명 신고·수준 지표</h2>
      <p class="m-0 max-w-[52em] text-text-muted">
        수준별로 만든 설명 묶음과 "틀렸어요" 신고를 봐요. 수준 안 맞음 비율은 "수준이 안 맞아요"
        신고가 하나라도 있는 묶음의 비율이에요.
      </p>
      <div
        class="flex w-max max-w-full gap-0.5 overflow-x-auto rounded-full bg-field p-1"
        role="group"
        aria-label="기간"
      >
        <button
          v-for="period in PERIODS"
          :key="period"
          type="button"
          class="min-h-11 cursor-pointer rounded-full border-0 bg-transparent px-5 text-sm font-semibold text-text transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-pressed:bg-ink aria-pressed:text-bg"
          :aria-pressed="period === days ? 'true' : 'false'"
          :data-days="period"
          @click="choose(period)"
        >
          <span class="font-num">{{ period }}</span>일
        </button>
      </div>
    </header>

    <AsyncState :loading="loading" :error="error" @retry="load">
      <template v-if="stats">
        <p v-if="totalReports === 0" class="text-text-muted" data-state="no-reports">
          아직 신고가 없어요
        </p>

        <section class="flex flex-col gap-3" data-section="level-stats">
          <h3 class="m-0 text-lg font-bold">수준별</h3>
          <div :class="TABLE_BOX">
            <table class="w-full border-collapse text-sm">
              <thead>
                <tr>
                  <th scope="col" :class="HEAD">수준</th>
                  <th scope="col" :class="HEAD">설명 묶음</th>
                  <th
                    v-for="reason in REPORT_REASONS"
                    :key="reason.value"
                    scope="col"
                    :class="HEAD"
                  >
                    {{ reason.label }}
                  </th>
                  <th scope="col" :class="HEAD">수준 안 맞음 비율</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in stats.levels" :key="row.level" :data-level="row.level">
                  <th scope="row" :class="CELL" class="text-base font-bold">
                    {{ labelOf(row.level) }}
                  </th>
                  <td :class="CELL" class="font-num">{{ row.explanationSets }}</td>
                  <td
                    v-for="reason in REPORT_REASONS"
                    :key="reason.value"
                    :class="CELL"
                    class="font-num"
                  >
                    {{ row.reports?.[reason.value] ?? 0 }}
                  </td>
                  <td :class="CELL" data-cell="mismatch-rate">
                    <span class="flex items-center gap-3">
                      <!-- 비율 막대 (장식, 움직이지 않는다. 글자가 값을 말한다) -->
                      <span
                        class="h-2 min-w-16 flex-1 overflow-hidden rounded-full bg-surface-2"
                        aria-hidden="true"
                      >
                        <span
                          class="block h-full rounded-full bg-primary"
                          :style="{
                            width: `${Math.min(100, Math.round(row.levelMismatchRate * 100))}%`,
                          }"
                        />
                      </span>
                      <span class="min-w-11 text-right font-num">{{
                        percent(row.levelMismatchRate)
                      }}</span>
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="mt-2 flex flex-col gap-3" data-section="switch-stats">
          <h3 class="m-0 text-lg font-bold">수준 전환 방향</h3>
          <p v-if="!stats.switches.length" class="text-sm text-text-muted">
            이 기간에 만든 수준 전환이 없어요
          </p>
          <div v-else :class="TABLE_BOX">
            <table class="w-full border-collapse text-sm">
              <thead>
                <tr>
                  <th scope="col" :class="HEAD">원래 수준</th>
                  <th scope="col" :class="HEAD">만든 수준</th>
                  <th scope="col" :class="HEAD">완료 수</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="s in stats.switches" :key="`${s.from}-${s.to}`" data-switch>
                  <td :class="CELL">{{ labelOf(s.from) }}</td>
                  <td :class="CELL">{{ labelOf(s.to) }}</td>
                  <td :class="CELL" class="font-num">{{ s.count }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>
    </AsyncState>
  </div>
</template>
