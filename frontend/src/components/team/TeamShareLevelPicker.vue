<script setup>
// SC-23 팀 상세 "내 공개 범위" (WP-1 T1 AC12·AC14). 라디오 3개(자세히·합계만·숨김)가 각 뜻을 한 줄로 보이고,
// 고르면 바로 PUT한 뒤 저장 결과를 알린다. 실패하면 이전 값으로 되돌리고 서버 메시지를 보인다.
// 부모가 팀을 바꾸면 :key로 새로 만든다 (늦게 온 응답이 다른 팀 화면에 쓰이지 않게).
import { ref, useId } from 'vue'
import { updateShareLevel } from '@/api/teams'
import { errorMessage } from '@/api/http'
import { SHARE_LEVELS, shareLevelLabel } from '@/components/team/teamLabels'

const props = defineProps({
  teamId: { type: Number, required: true },
  level: { type: String, default: 'SUMMARY' },
})

const emit = defineEmits(['saved'])

const name = useId()
const current = ref(props.level)
const saving = ref(false)
const status = ref('')
const error = ref('')

async function choose(next) {
  if (next === current.value || saving.value) return
  const previous = current.value
  current.value = next
  saving.value = true
  status.value = ''
  error.value = ''
  try {
    const result = await updateShareLevel(props.teamId, next)
    current.value = result.shareLevel
    status.value = `내 공개 범위를 '${shareLevelLabel(result.shareLevel)}'로 저장했어요.`
    emit('saved', result.shareLevel)
  } catch (e) {
    current.value = previous
    error.value = errorMessage(e)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section
    class="flex min-w-0 flex-col gap-3 rounded-md bg-surface p-5 sm:p-6"
    data-section="share-level"
  >
    <fieldset class="m-0 flex min-w-0 flex-col gap-3 border-0 p-0" :disabled="saving">
      <legend class="mb-3 p-0 text-lg font-bold">내 공개 범위</legend>
      <!-- UX-18: 세 칸 가운데 하나를 고르고, 고른 것의 뜻만 아래에 보인다 (나머지 뜻은 낭독기용) -->
      <div class="flex rounded-sm border-2 border-card-line">
        <label
          v-for="option in SHARE_LEVELS"
          :key="option.value"
          class="flex min-h-12 flex-1 cursor-pointer items-center justify-center rounded-[14px] px-2 text-center text-sm font-bold whitespace-nowrap has-checked:bg-primary-soft has-checked:text-primary has-checked:ring-2 has-checked:ring-primary has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
          :data-share-level="option.value"
        >
          <input
            type="radio"
            class="sr-only"
            :name="name"
            :value="option.value"
            :checked="current === option.value"
            @change="choose(option.value)"
          />
          {{ option.label }}
          <span class="sr-only" data-role="desc">{{ option.desc }}</span>
        </label>
      </div>
      <p class="m-0" aria-hidden="true">
        {{ SHARE_LEVELS.find((o) => o.value === current)?.desc }}
      </p>
      <p class="m-0 text-sm text-text-muted">
        닉네임·학습 수준·담당 폴더는 팀에 늘 보여요. 여기서는 퀴즈 결과를 어디까지 보일지 골라요.
      </p>
    </fieldset>
    <p class="m-0 text-sm text-success empty:hidden" role="status" data-role="share-level-status">
      {{ status }}
    </p>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="share-level">
      {{ error }}
    </p>
  </section>
</template>
