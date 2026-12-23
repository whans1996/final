<script setup>
// 희망 직무와 맞춰 보기 (WP-9 AC37, L6). 직무와 이어지는 파일을 자소서에 나온 것(문장 번호)과 안 나온 것(관련 카드)으로 나눠 보인다.
// jobMatch가 null이면 희망 직무가 없는 것이라 설정으로 안내한다.
import { RouterLink } from 'vue-router'

defineProps({
  jobMatch: { type: Object, default: null },
})
</script>

<template>
  <section
    class="flex flex-col gap-4 rounded-md bg-surface-2 p-5 sm:p-7"
    data-section="job-match"
    aria-labelledby="job-match-title"
  >
    <template v-if="jobMatch">
      <h3 id="job-match-title" class="m-0 text-lg font-bold">
        희망 직무 {{ jobMatch.job.name }}와 맞춰 보기
      </h3>
      <div>
        <h4 class="m-0 text-sm font-semibold">자소서에 나온 파일</h4>
        <ul v-if="jobMatch.mentioned.length" class="m-0 list-none p-0" data-list="mentioned">
          <li
            v-for="m in jobMatch.mentioned"
            :key="m.path"
            class="border-b border-border py-2 text-sm"
          >
            <code class="font-mono wrap-anywhere">{{ m.path }}</code>
            <span class="text-text-muted"> · 문장 {{ m.sentenceNos.join(', ') }}번</span>
          </li>
        </ul>
        <p v-else class="m-0 text-sm text-text-muted" data-empty="mentioned">
          직무와 이어지는 파일이 자소서에 아직 나오지 않았어요.
        </p>
      </div>
      <div>
        <h4 class="m-0 text-sm font-semibold">자소서에 안 나온 파일</h4>
        <ul v-if="jobMatch.notMentioned.length" class="m-0 list-none p-0" data-list="not-mentioned">
          <li
            v-for="n in jobMatch.notMentioned"
            :key="n.path"
            class="flex flex-wrap items-baseline gap-x-2 border-b border-border py-2 text-sm"
          >
            <code class="font-mono wrap-anywhere">{{ n.path }}</code>
            <RouterLink
              v-for="c in n.concepts"
              :key="c.id"
              :to="{ name: 'concept-detail', params: { id: c.id } }"
              data-link="concept"
              >{{ c.name }}</RouterLink
            >
          </li>
        </ul>
        <p v-else class="m-0 text-sm text-text-muted" data-empty="not-mentioned">
          직무와 이어지는 파일을 모두 자소서에서 다뤘어요.
        </p>
      </div>
    </template>
    <p v-else class="m-0 text-sm text-text-muted" data-empty="no-job">
      희망 직무를 정하면 직무와 맞춰 볼 수 있어요.
      <RouterLink :to="{ name: 'my-settings' }" data-link="settings">설정으로 가기</RouterLink>
    </p>
  </section>
</template>
