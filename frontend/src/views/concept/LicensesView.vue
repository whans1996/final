<script setup>
// 참고 문서와 라이선스 (#291, 09 DS-01 카드 작성 규칙 ⑥). 공개 화면.
// 목록 정본은 data/datasets.json DS-01이고 빌드 때 Vite 가상 모듈로 들어온다 (scripts/referenceSources.mjs).
// 바탕 오픈데이터(DS-10 NCS 능력단위, K-2a AC16)도 같은 모듈의 openData로 받는다.
// 사용한 소프트웨어·글꼴 절(WP-3 AC11)은 src/content/ossLicenses.js에서 온다.
import sources, { openData } from 'virtual:reference-sources'
import { OSS_GROUP_LABELS, OSS_LICENSES } from '@/content/ossLicenses'

const ossGroups = Object.entries(OSS_GROUP_LABELS).map(([group, label]) => ({
  group,
  label,
  items: OSS_LICENSES.filter((item) => item.group === group),
}))

const LINK = '[overflow-wrap:anywhere]'
</script>

<template>
  <section class="mx-auto flex max-w-[720px] flex-col gap-4 py-8">
    <h1>참고 문서와 라이선스</h1>

    <div data-role="intro" class="flex flex-col gap-2 text-text-muted">
      <p class="m-0">
        <RouterLink to="/concepts">개념 카드</RouterLink>의 설명은 아래 공식 문서를 참고해 새로 쓴
        글입니다. 기본 카드는 팀이 AI(Claude Code)와 함께 공식 문서를 읽고 새로 쓴 글입니다. 원문
        문장을 그대로 옮기지 않도록 검사기로 막고, 저작권 위험이 큰 출처(Oracle Java·MDN·MySQL
        문서)의 카드는 원문 문장·예제를 옮기지 않고 다시 쓴 뒤 원문과 대조해 검수했습니다. 출처
        링크는 더 읽을 곳입니다. 코드 분석 중 AI가 만든 카드 초안은 관리자가 검토한 뒤 공개하고,
        직접 인용은 한두 문장만 따옴표와 출처를 붙여 씁니다.
      </p>
      <p class="m-0">
        예제 코드는 개념에 맞게 새로 쓰고, 원문 예제를 거의 그대로 가져온 곳에는 카드 안에 "Adapted
        from …(라이선스)"를 적습니다. 카드마다 참고한 문서는 카드 상세의 "출처"에서 볼 수 있습니다.
        문서마다 허락하는 범위가 달라 아래 "쓰는 방식"을 지킵니다.
      </p>
    </div>

    <ul class="m-0 flex list-none flex-col gap-3 p-0">
      <li
        v-for="source in sources"
        :key="source.url"
        data-role="reference-source"
        class="rounded-md border border-border bg-surface p-4"
      >
        <a
          data-role="doc"
          :href="source.url"
          target="_blank"
          rel="noopener noreferrer"
          :class="['font-semibold', LINK]"
          >{{ source.name }}</a
        >
        <dl class="m-0 mt-2 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
          <dt class="text-text-muted">라이선스</dt>
          <dd class="m-0">
            <a
              data-role="license"
              :href="source.licenseUrl"
              target="_blank"
              rel="noopener noreferrer"
              :class="LINK"
              >{{ source.license }}</a
            >
          </dd>
          <dt class="text-text-muted">쓰는 방식</dt>
          <dd data-role="use" class="m-0">{{ source.use }}</dd>
        </dl>
      </li>
    </ul>

    <h2 class="mt-4 mb-0 text-lg">바탕 오픈데이터</h2>
    <p class="m-0 text-text-muted">
      개념 카드는 아래 공공데이터의 능력단위에 연결되어 있습니다. 카드 목록의 "능력단위로 찾기"와
      카드 상세의 "NCS 능력단위"가 이 데이터를 씁니다.
    </p>
    <ul class="m-0 flex list-none flex-col gap-3 p-0">
      <li
        v-for="data in openData"
        :key="data.url"
        data-role="open-data"
        class="rounded-md border border-border bg-surface p-4"
      >
        <a
          data-role="open-data-link"
          :href="data.url"
          target="_blank"
          rel="noopener noreferrer"
          :class="['font-semibold', LINK]"
          >{{ data.name }}</a
        >
        <dl class="m-0 mt-2 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
          <dt class="text-text-muted">제공</dt>
          <dd class="m-0">{{ data.provider }}, 공공데이터포털</dd>
          <dt class="text-text-muted">라이선스</dt>
          <dd class="m-0">{{ data.license }}</dd>
        </dl>
      </li>
    </ul>

    <h2 class="mt-4 mb-0 text-lg" data-role="oss-heading">사용한 소프트웨어·글꼴</h2>
    <p class="m-0 text-text-muted">
      바이브노트는 아래 오픈소스 소프트웨어와 글꼴로 만들었습니다. 이 저장소의 코드에는 따로
      라이선스를 부여하지 않았습니다 (학습 프로젝트, 모든 권리 보유).
    </p>
    <section
      v-for="group in ossGroups"
      :key="group.group"
      class="flex flex-col gap-2"
      :data-oss-group="group.group"
    >
      <h3 class="m-0 text-base">{{ group.label }}</h3>
      <ul class="m-0 flex list-none flex-col gap-1 p-0 text-sm">
        <li
          v-for="item in group.items"
          :key="item.name"
          data-role="oss"
          class="flex flex-wrap gap-x-3 border-b border-border py-1"
        >
          <a
            data-role="oss-name"
            :href="item.url"
            target="_blank"
            rel="noopener noreferrer"
            :class="['font-semibold', LINK]"
            >{{ item.name }}</a
          >
          <span data-role="oss-license" class="text-text-muted">{{ item.license }}</span>
        </li>
      </ul>
    </section>
  </section>
</template>
