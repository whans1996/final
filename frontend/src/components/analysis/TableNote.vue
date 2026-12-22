<script setup>
// AS-1 AC4: JPA 엔티티 단계의 테이블. 코드(@Table)에 적힌 이름만 보이고, 없으면 짐작하지 않고 확인하지 못했다고 쓴다.
defineProps({
  /** { name: string | null } */
  table: { type: Object, required: true },
})
</script>

<template>
  <p
    class="m-0 text-sm text-text-muted wrap-anywhere"
    data-role="entity-table"
    data-testid="entity-table"
  >
    <template v-if="table.name">
      테이블 <code class="font-mono font-semibold text-text">{{ table.name }}</code> · 코드에 적힌
      이름
    </template>
    <template v-else>테이블 이름은 코드에서 확인하지 못했어요</template>
  </p>
</template>
