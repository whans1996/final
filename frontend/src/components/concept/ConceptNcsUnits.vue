<script setup>
// K-2a AC15 카드 상세의 NCS 능력단위: 칩(이름·수준)을 누르면 그 능력단위로 거른 카드 목록으로 간다.
// 바탕 데이터 출처(DS-10)를 함께 적는다. 절 제목·테두리는 상세 화면이 단다.
defineProps({
  /** 상세 응답 ncsUnits: { code, name, level, subClass }[] (코드 순) */
  units: { type: Array, required: true },
})
</script>

<template>
  <div>
    <ul class="m-0 flex list-none flex-wrap gap-2 p-0">
      <li v-for="unit in units" :key="unit.code">
        <RouterLink
          :to="{ path: '/concepts', query: { ncsUnit: unit.code } }"
          data-role="ncs-unit"
          :title="unit.subClass"
          class="inline-flex min-h-11 items-center gap-1.5 rounded-sm border-2 border-border bg-bg px-4 py-1 text-[15px] font-semibold text-text no-underline hover:bg-primary-soft"
        >
          {{ unit.name }}
          <span class="text-xs text-text-muted">수준 {{ unit.level }}</span>
        </RouterLink>
      </li>
    </ul>
    <p class="mt-2 mb-0 text-sm text-text-muted">출처: 한국산업인력공단 NCS, 공공데이터포털</p>
  </div>
</template>
