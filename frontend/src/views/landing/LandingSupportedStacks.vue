<script setup>
// 랜딩 "분석할 수 있는 코드" 절 (WP-12b AC7, B4). 값은 utils/supportedStacks.js 한 곳에서 온다 (정본은 BE 분석기)
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'
import {
  MAX_ZIP_MB,
  PRIVATE_REPO_NOTE,
  REPO_HOSTS,
  STRUCTURE_STACKS,
  SUMMARY_ONLY,
  UNREAD_NOTE,
} from '@/utils/supportedStacks'

// UX-1 (AU-1 AC55): 파일 이름은 글자 나열 대신 칩으로 (표가 아니라 한눈에 훑는 목록)
const mono =
  'inline-flex items-center rounded-full border border-border bg-surface-2 px-2 py-0.5 font-mono text-xs text-text'
</script>

<template>
  <section class="flex flex-col gap-4" aria-labelledby="landing-stacks-title">
    <div class="flex flex-col gap-1">
      <h2 id="landing-stacks-title" class="m-0">분석할 수 있는 코드</h2>
      <p class="m-0 break-keep text-text-muted">
        Spring Boot·Vue·React 프로젝트는 파일 사이 연결과 실행 흐름까지 짚어 드려요.
      </p>
    </div>
    <RowList>
      <RowItem v-for="stack in STRUCTURE_STACKS" :key="stack.name" :data-stack="stack.name">
        <span class="flex flex-wrap items-baseline gap-x-3 gap-y-0.5">
          <span class="font-semibold">{{ stack.name }}</span>
          <span class="flex flex-wrap gap-1.5">
            <span v-for="file in stack.files" :key="file" :class="mono">{{ file }}</span>
          </span>
          <span class="text-sm text-text-muted">구조·흐름까지</span>
        </span>
      </RowItem>
      <RowItem data-role="summary-only">
        <span class="text-sm font-semibold text-text-muted">요약만</span>
        <span class="mt-1 flex flex-wrap gap-1.5">
          <span v-for="file in SUMMARY_ONLY" :key="file" :class="mono">{{ file }}</span>
        </span>
        <span class="mt-1 block text-sm text-text-muted">
          설정·SQL·문서는 내용만 설명해요. {{ UNREAD_NOTE }}
        </span>
      </RowItem>
      <RowItem data-role="sources">
        <span class="text-sm font-semibold text-text-muted">받는 방법</span>
        <span class="mt-1 block break-keep">
          공개 저장소 주소(<span v-for="(host, i) in REPO_HOSTS" :key="host"
            ><span v-if="i > 0">·</span><span :class="mono">{{ host }}</span></span
          >) 또는 ZIP {{ MAX_ZIP_MB }}MB 이하
        </span>
      </RowItem>
      <RowItem data-role="private">
        <span class="text-sm font-semibold text-text-muted">안 되는 것</span>
        <span class="mt-1 block break-keep">{{ PRIVATE_REPO_NOTE }}</span>
      </RowItem>
    </RowList>
  </section>
</template>
