<script setup>
// AU-1 AC16: "N개 파일은 제외했어요" 옆 "목록 보기". 펼칠 때 한 번만 불러 폴더별로 보인다 (주인만).
import { ref, watch } from 'vue'
import { fetchExcludedFiles } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  dropped: { type: Number, required: true },
  mine: { type: Boolean, default: false },
})

const open = ref(false)
const data = ref(null)
const loading = ref(false)
const error = ref('')

watch(open, async (value) => {
  if (!value || data.value || loading.value) return
  loading.value = true
  error.value = ''
  try {
    data.value = await fetchExcludedFiles(props.analysisId)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="flex flex-col gap-1">
    <p class="m-0 text-sm text-text-muted" data-message="dropped">
      상한을 넘거나 예제·시연 폴더라서 {{ dropped }}개 파일은 제외했어요
    </p>
    <BaseDisclosure v-if="mine" v-model:open="open" label="목록 보기" data-action="excluded-list">
      <p v-if="loading" class="m-0 text-sm text-text-muted" role="status">불러오는 중…</p>
      <p v-else-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
      <template v-else-if="data">
        <p v-if="data.shown === 0" class="m-0 text-sm text-text-muted" data-message="no-paths">
          이 분석은 제외한 파일 경로를 저장하지 않았어요. 다시 분석하면 목록을 볼 수 있어요.
        </p>
        <template v-else>
          <p v-if="data.shown < data.total" class="m-0 text-sm text-text-muted">
            {{ data.total }}개 중 앞 {{ data.shown }}개만 보여요
          </p>
          <ul class="m-0 flex list-none flex-col gap-2 p-0" data-list="excluded">
            <li v-for="group in data.groups" :key="group.folder" data-group>
              <p class="m-0 text-sm font-semibold">
                {{ group.folder || '(최상위)' }}
                <span class="text-text-muted">{{ group.count }}개</span>
              </p>
              <ul class="m-0 ps-4 text-sm text-text-muted">
                <li v-for="path in group.paths" :key="path" class="wrap-anywhere">{{ path }}</li>
              </ul>
            </li>
          </ul>
        </template>
      </template>
    </BaseDisclosure>
  </div>
</template>
