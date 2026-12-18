<script setup>
// "Markdown 복사" (NU-3 AC36·AC37). 내보내기 버튼(PortfolioExportButton·AnalysisExportButton) 옆에 두고, 누르면 작은 확인 칸이 열린다:
// "저장소 링크 넣기"(체크 칸, 기본값은 includeLinks: ZIP·비공개·모름이면 꺼짐) → "복사"를 누르면 load()로 같은 API의 Markdown을 받아
// 링크를 끈 경우 저장소 주소 조각·링크를 빼고(utils/markdownCopy) 클립보드에 넣는다(utils/clipboard).
// 성공은 role=status "복사했어요. 노션에 붙여 넣으세요", 실패(클립보드 없음·권한 거부·받기 실패)는 role=alert로 이유와 내려받기 안내를 보인다.
import { nextTick, ref, useId } from 'vue'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import { copyText } from '@/utils/clipboard'
import { stripRepoLinks } from '@/utils/markdownCopy'

const props = defineProps({
  /** Markdown 글을 주는 함수 () => Promise<string> */
  load: { type: Function, required: true },
  /** 저장소 주소 (모르면 null: GitHub 주소를 저장소로 본다) */
  repoUrl: { type: String, default: null },
  /** "저장소 링크 넣기" 기본값 (공개된 저장소 주소 분석이면 true) */
  includeLinks: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
  /** 실패할 때 안내할 내려받기 버튼 이름 */
  downloadLabel: { type: String, default: 'Markdown 내보내기' },
})

const panelId = `copy-markdown-${useId()}`
const trigger = ref(null)
const open = ref(false)
const links = ref(props.includeLinks)
const copying = ref(false)
const status = ref('')
const failure = ref('')

function toggle() {
  if (open.value) return close()
  links.value = props.includeLinks
  status.value = ''
  failure.value = ''
  open.value = true
}

async function close() {
  open.value = false
  await nextTick()
  trigger.value?.$el?.focus?.()
}

async function copy() {
  copying.value = true
  status.value = ''
  failure.value = ''
  let markdown
  try {
    markdown = await props.load()
  } catch (e) {
    failure.value = errorMessage(e)
    copying.value = false
    return
  }
  try {
    await copyText(links.value ? markdown : stripRepoLinks(markdown, props.repoUrl))
    status.value = '복사했어요. 노션에 붙여 넣으세요'
    await close()
  } catch (e) {
    failure.value = `${e.message}. "${props.downloadLabel}" 버튼으로 파일을 내려받아 붙여 넣어 주세요.`
  } finally {
    copying.value = false
  }
}
</script>

<template>
  <div class="flex flex-col items-start gap-1" data-section="copy-markdown">
    <BaseButton
      ref="trigger"
      variant="secondary"
      size="sm"
      :disabled="disabled"
      :aria-expanded="String(open)"
      :aria-controls="open ? panelId : undefined"
      data-action="copy-markdown"
      @click="toggle"
    >
      Markdown 복사
    </BaseButton>
    <div
      v-if="open"
      :id="panelId"
      role="group"
      aria-label="Markdown 복사"
      class="flex flex-col gap-2 rounded-sm border border-border bg-surface p-3 shadow-1"
      data-role="copy-markdown-panel"
      @keydown.esc.stop="close"
    >
      <label class="inline-flex min-h-11 items-center gap-2 text-sm sm:min-h-0">
        <input v-model="links" type="checkbox" name="include-links" class="size-4" />
        저장소 링크 넣기
      </label>
      <p class="m-0 text-xs text-text-muted">끄면 저장소 주소와 코드 링크를 빼고 복사해요.</p>
      <div class="flex gap-2">
        <BaseButton
          size="sm"
          :loading="copying"
          loading-label="복사하는 중…"
          data-action="copy-markdown-confirm"
          @click="copy"
        >
          복사
        </BaseButton>
        <BaseButton size="sm" variant="ghost" data-action="copy-markdown-cancel" @click="close">
          닫기
        </BaseButton>
      </div>
    </div>
    <p role="status" class="m-0 text-sm text-text-muted" data-message="copy-markdown">
      {{ status }}
    </p>
    <p v-if="failure" role="alert" class="m-0 text-sm text-danger" data-error="copy-markdown">
      {{ failure }}
    </p>
  </div>
</template>
