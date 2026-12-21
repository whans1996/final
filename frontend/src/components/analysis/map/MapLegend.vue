<script setup>
// AU-1 AC21 지도 그림 범례: 선 견본과 뜻을 지도 위에 늘 보인다 (접지 않는다).
defineProps({
  // API 호출 선 견본도 보일지
  api: { type: Boolean, default: false },
  // UX-7 AC34: DB(MyBatis 매퍼) 선 견본도 보일지
  db: { type: Boolean, default: false },
  // UX-3 거꾸로 가는(오른쪽 층 → 왼쪽 층) 점선 견본도 보일지
  back: { type: Boolean, default: false },
})
</script>

<template>
  <div
    class="flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-text-muted"
    data-role="map-legend"
  >
    <span class="inline-flex items-center gap-1.5">
      <svg width="44" height="12" viewBox="0 0 44 12" aria-hidden="true">
        <defs>
          <marker
            id="legend-arrow"
            viewBox="0 0 10 10"
            refX="9"
            refY="5"
            markerWidth="8"
            markerHeight="8"
            orient="auto"
          >
            <path d="M0,0 L10,5 L0,10 z" class="fill-text-muted" />
          </marker>
        </defs>
        <line
          x1="2"
          y1="6"
          x2="38"
          y2="6"
          class="stroke-text-muted"
          stroke-width="2"
          marker-end="url(#legend-arrow)"
        />
      </svg>
      <span><b class="text-text">회색 A → B</b> = A가 B를 불러 씀(import)</span>
    </span>
    <span v-if="api" class="inline-flex items-center gap-1.5">
      <svg width="44" height="12" viewBox="0 0 44 12" aria-hidden="true">
        <line x1="2" y1="6" x2="40" y2="6" class="stroke-info" stroke-width="3" />
      </svg>
      <span><b class="text-info">하늘색 선</b> = 화면이 HTTP로 API를 부름</span>
    </span>
    <span v-if="db" class="inline-flex items-center gap-1.5" data-role="legend-db">
      <svg width="44" height="12" viewBox="0 0 44 12" aria-hidden="true">
        <line x1="2" y1="6" x2="40" y2="6" class="stroke-success" stroke-width="3" />
      </svg>
      <span><b class="text-success">민트 선</b> = 매퍼가 DB(SQL)를 씀</span>
    </span>
    <span v-if="back" class="inline-flex items-center gap-1.5" data-role="legend-back">
      <svg width="44" height="12" viewBox="0 0 44 12" aria-hidden="true">
        <line
          x1="2"
          y1="6"
          x2="40"
          y2="6"
          class="stroke-text-muted"
          stroke-width="2"
          stroke-dasharray="6 4"
        />
      </svg>
      <span>점선 = 오른쪽 층이 왼쪽 층을 부름 (예: 라우터 → 화면)</span>
    </span>
    <span class="inline-flex items-center gap-1.5" data-role="legend-way">
      <svg width="44" height="12" viewBox="0 0 44 12" aria-hidden="true">
        <line
          x1="3"
          y1="6"
          x2="40"
          y2="6"
          class="stroke-way"
          stroke-width="4"
          stroke-linecap="round"
          stroke-dasharray="1 8"
        />
      </svg>
      <span><b class="text-text">주황 발자국</b> = 고른 파일이 지나가는 길</span>
    </span>
    <span><b class="text-text">선 위 숫자</b> = 호출 수</span>
  </div>
</template>
