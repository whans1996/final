<script setup>
// 팀장 전용 초대 코드 상자 (F-20a AC14·AC15). 코드 복사, 초대 링크(`/teams?code=`) 복사, 재발급(확인은 부모가 한다).
// 만료 날짜와, 지났으면 "만료됨" 표시를 보인다 (WP-3 AC26. 만료된 코드로는 가입할 수 없고 재발급하면 7일 뒤로 다시 정해진다).
import { computed, ref } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { formatDateTime, isExpired } from './teamLabels'

const props = defineProps({
  code: { type: String, required: true },
  expiresAt: { type: String, default: null },
  busy: { type: Boolean, default: false },
})

const expired = computed(() => isExpired(props.expiresAt))

const emit = defineEmits(['regenerate'])

const COPIED = '복사했어요'
const COPY_FAILED = '복사하지 못했어요. 코드를 직접 복사해 주세요.'

const copyResult = ref('')

async function copy(text) {
  try {
    if (!navigator.clipboard?.writeText) throw new Error('clipboard unavailable')
    await navigator.clipboard.writeText(text)
    copyResult.value = COPIED
  } catch {
    copyResult.value = COPY_FAILED
  }
}

const copyCode = () => copy(props.code)
const copyLink = () => copy(`${window.location.origin}/teams?code=${props.code}`)
</script>

<template>
  <!-- 팀장에게만 보이는 상자: 멤버 카드 안의 한 단계 짙은 판 -->
  <section
    class="flex flex-col gap-3 rounded-md border-2 border-b-[5px] border-primary bg-primary-soft p-5"
    aria-label="초대 코드"
  >
    <div class="flex flex-wrap items-center gap-3">
      <span class="font-semibold">초대 코드</span>
      <code
        class="font-mono text-lg font-bold tracking-[0.15em] select-all"
        data-role="invite-code"
        >{{ code }}</code
      >
      <BaseBadge v-if="expired" tone="danger" data-role="invite-expired">만료됨</BaseBadge>
    </div>
    <p v-if="expiresAt" class="m-0 text-sm text-text-muted" data-role="invite-expires">
      {{ formatDateTime(expiresAt) }}까지 쓸 수 있어요{{
        expired ? ' — 재발급하면 새 코드가 7일 동안 유효해요.' : '.'
      }}
    </p>
    <div class="flex flex-wrap gap-2">
      <BaseButton variant="secondary" size="sm" data-action="copy-code" @click="copyCode">
        코드 복사
      </BaseButton>
      <BaseButton variant="secondary" size="sm" data-action="copy-link" @click="copyLink">
        초대 링크 복사
      </BaseButton>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="regenerate"
        :disabled="busy"
        @click="emit('regenerate')"
      >
        재발급
      </BaseButton>
    </div>
    <p v-if="copyResult" class="m-0 text-sm text-text-muted" role="status" data-role="copy-result">
      {{ copyResult }}
    </p>
  </section>
</template>
