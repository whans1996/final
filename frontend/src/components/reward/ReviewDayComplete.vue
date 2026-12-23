<script setup>
// 오늘 복습을 모두 마쳤을 때 오늘 묶음 위에 보이는 배너 (U-1c AC8). 동작 줄이기여도 그대로 보인다 (AC11).
</script>

<template>
  <p
    class="mb-3 flex items-center gap-2 rounded-md border border-success bg-success-soft px-4 py-3 font-semibold break-words text-text"
    role="status"
    data-message="today-done"
  >
    <span aria-hidden="true">🎉</span>
    <span class="min-w-0">오늘 복습을 모두 마쳤어요</span>
  </p>
</template>
