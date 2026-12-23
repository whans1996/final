<script setup>
// AS-1 AC5: 실행·배포 구성 (개요 탭과 새 요약 화면이 같이 쓴다)
import { RouterLink } from 'vue-router'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import FilePath from '@/components/analysis/FilePath.vue'

defineProps({
  /** [{ fileId, path, kind, facts: [{ label, value, line }] }] */
  configs: { type: Array, default: () => [] },
  /** (fileId, line?) → 그 파일을 여는 route 위치 */
  fileLink: { type: Function, required: true },
})

const DEPLOY_KINDS = {
  DOCKERFILE: 'Dockerfile',
  COMPOSE: 'Docker Compose',
  WORKFLOW: 'GitHub Actions',
}
</script>

<template>
  <!-- AS-1 AC5: 설정 파일에 적힌 그대로다. AI 글이 아니라 근거 줄로 바로 간다 -->
  <section
    v-if="configs?.length"
    data-section="deploy-config"
    data-testid="deploy-config"
    class="flex flex-col gap-2"
  >
    <h2 class="m-0 flex flex-wrap items-baseline gap-2 text-base">
      실행·배포 구성
      <EvidenceMark kind="code" class="text-sm font-normal" />
    </h2>
    <ul class="m-0 flex list-none flex-col gap-3 ps-0 text-sm">
      <li
        v-for="config in configs"
        :key="config.fileId"
        class="flex min-w-0 flex-col gap-1"
        :data-deploy-kind="config.kind"
      >
        <p class="m-0 flex min-w-0 flex-wrap items-center gap-x-2">
          <span class="font-semibold">{{ DEPLOY_KINDS[config.kind] ?? config.kind }}</span>
          <RouterLink :to="fileLink(config.fileId)" class="min-w-0 font-mono wrap-anywhere"
            ><FilePath :path="config.path"
          /></RouterLink>
        </p>
        <dl v-if="config.facts.length" class="m-0 flex flex-col gap-0.5">
          <div
            v-for="fact in config.facts"
            :key="`${fact.line}-${fact.label}-${fact.value}`"
            class="flex min-w-0 flex-wrap gap-x-2"
          >
            <dt class="text-text-muted">{{ fact.label }}</dt>
            <dd class="m-0 min-w-0 wrap-anywhere">
              {{ fact.value }}
              <RouterLink
                :to="fileLink(config.fileId, fact.line)"
                class="font-mono text-xs"
                :aria-label="`L${fact.line} · ${config.path} ${fact.line}번째 줄 보기`"
                >L{{ fact.line }}</RouterLink
              >
            </dd>
          </div>
        </dl>
        <p v-else class="m-0 text-text-muted">파일은 읽었지만 구성을 해석하지 못했어요.</p>
      </li>
    </ul>
  </section>
</template>
