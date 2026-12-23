<script setup>
// UX-7 AC79 도움말 문서 "코드 지도 읽는 법". 공개 화면이고 API를 부르지 않는다.
// 층 이름은 지도·파일 탭과 같은 utils/layers.js LAYER_LABELS·LAYER_TECH를 쓴다 (UX-7 AC37).
// 선 색 뜻은 components/analysis/map/MapLegend.vue 범례와 같은 말로 쓴다 (파랑 HTTP · 초록 매퍼 DB · 회색 import).
// UX-18: 맨 위는 지도 방 "보는 법"과 같은 그림(CityGuide)이고 탭 이름도 지도 방과 같다.
import CityGuide from '@/components/analysis/map/CityGuide.vue'
import HelpHead from './HelpHead.vue'
import { LAYER_LABELS, LAYER_TECH } from '@/utils/layers'

// 요청이 지나가는 순서로 적는다 (화면 → … → 데이터 모양, 설정은 따로)
const LAYER_BODY = {
  vue: '사용자가 보는 화면 컴포넌트예요.',
  js: '화면이 함께 쓰는 함수·상태·API 호출 모음이에요.',
  controller: '화면이 보낸 요청을 처음 받는 서버의 입구예요.',
  service: '규칙을 확인하고 실제 일을 처리해요.',
  mapper: 'SQL로 DB에 읽고 써요.',
  domain: '주고받는 데이터가 어떤 칸을 가지는지 정해요.',
  config: '보안·연결 같은 앱 전체 설정이에요.',
}
const layers = Object.keys(LAYER_BODY).map((key) => ({
  key,
  label: LAYER_LABELS[key],
  tech: LAYER_TECH[key],
  body: LAYER_BODY[key],
}))

// 지도 방 탭과 같은 이름·순서 (views/analysis/rooms/MapRoom.vue)
const TABS = [
  {
    key: 'features',
    name: '지도',
    text: '흐름을 고르면 요청이 지나는 건물(파일 묶음)이 주황색으로 이어져요. 처음이라면 여기부터 보세요.',
  },
  { key: 'structure', name: '파일 연결', text: '파일끼리 서로 부르는 관계를 보여요.' },
  { key: 'files', name: '파일', text: '파일 하나를 골라 설명과 코드를 읽어요.' },
  { key: 'flows', name: '실행 흐름', text: 'API 하나가 처리되는 순서를 한 단계씩 재생해요.' },
  { key: 'guide', name: '보는 법', text: '위 그림처럼 지도의 표시가 무슨 뜻인지 알려 줘요.' },
]

const LINES = [
  { key: 'http', color: 'stroke-primary', name: '파란 선', text: '화면이 HTTP로 API를 불러요.' },
  { key: 'db', color: 'stroke-success', name: '초록 선', text: '매퍼가 DB(SQL)를 써요.' },
  {
    key: 'import',
    color: 'stroke-text-muted',
    name: '회색 선',
    text: 'A → B면 A가 B를 불러 써요(import).',
  },
]

const SECTION = 'flex flex-col gap-3 border-t-2 border-border py-7'
const TEXT = 'm-0 text-base leading-relaxed break-keep'
const BULLETS = 'm-0 flex list-none flex-col gap-2 ps-0'
</script>

<template>
  <section
    class="mx-auto flex w-full max-w-[60rem] flex-col gap-6 pt-6 pb-10 sm:pt-8"
    data-help-doc="map"
  >
    <HelpHead
      title="코드 지도 읽는 법"
      lead="파일은 하는 일로 나눈 구역의 건물이고, 요청이 지나는 차례는 길이에요."
    />

    <CityGuide :can-tour="false" />

    <div class="mt-2">
      <section aria-labelledby="map-tabs" :class="SECTION">
        <h2 id="map-tabs" class="m-0 text-lg font-bold">지도 방의 탭 다섯 개</h2>
        <ul class="m-0 grid list-none gap-x-8 gap-y-3 ps-0 sm:grid-cols-2" data-role="map-tabs">
          <li v-for="tab in TABS" :key="tab.key" :data-tab="tab.key" :class="TEXT">
            <b class="font-semibold">{{ tab.name }}</b><br /><span class="text-text-muted">{{
              tab.text
            }}</span>
          </li>
        </ul>
      </section>

      <section aria-labelledby="map-layers" :class="SECTION">
        <h2 id="map-layers" class="m-0 text-lg font-bold">층: 파일이 하는 일</h2>
        <p :class="TEXT">요청은 보통 왼쪽 층에서 오른쪽 층으로 흘러가요.</p>
        <ol class="m-0 flex list-none flex-col ps-0" data-role="layer-list">
          <li
            v-for="layer in layers"
            :key="layer.key"
            :data-layer="layer.key"
            class="relative flex flex-col gap-0.5 pb-4 ps-9 before:absolute before:top-2 before:bottom-[-0.5rem] before:left-[7px] before:w-1 before:bg-(--road-next-edge) last:pb-0 last:before:hidden after:absolute after:top-1.5 after:left-0 after:size-[18px] after:rounded-full after:border-4 after:border-(--sign-why) after:bg-bg"
          >
            <span>
              <b class="text-base font-semibold">{{ layer.label }}</b>
              <span class="ms-2 text-sm text-text-muted">{{ layer.tech }}</span>
            </span>
            <span class="text-base leading-relaxed text-text-muted">{{ layer.body }}</span>
          </li>
        </ol>
      </section>

      <section aria-labelledby="map-lines" :class="SECTION">
        <h2 id="map-lines" class="m-0 text-lg font-bold">"파일 연결"의 선 색</h2>
        <ul :class="BULLETS" data-role="line-list">
          <li
            v-for="line in LINES"
            :key="line.key"
            :data-line="line.key"
            class="flex items-center gap-3"
          >
            <svg width="44" height="12" viewBox="0 0 44 12" aria-hidden="true" class="shrink-0">
              <line x1="2" y1="6" x2="40" y2="6" :class="line.color" stroke-width="2" />
            </svg>
            <span class="text-base"
              ><b class="font-semibold">{{ line.name }}</b> = {{ line.text }}</span
            >
          </li>
        </ul>
        <p :class="TEXT">선 위 숫자는 호출 수예요. 점선은 오른쪽 층이 왼쪽 층을 부를 때예요.</p>
      </section>

      <section aria-labelledby="map-use" :class="SECTION">
        <h2 id="map-use" class="m-0 text-lg font-bold">"파일 연결"에서 할 수 있는 것</h2>
        <ul :class="BULLETS">
          <li data-tip="why">
            <b class="font-semibold">선 누르기</b> — "왜 연결됐나"가 열려 어떤 코드 줄 때문에
            이어졌는지 보여요.
          </li>
          <li data-tip="tour">
            <b class="font-semibold">지도 따라 읽기</b> — 요청이 지나가는 순서대로 파일을 한 단계씩
            짚어 줘요.
          </li>
          <li data-tip="list">
            <b class="font-semibold">목록 보기</b> — 그림 대신 층별 목록으로 파일과 연결을 글로
            읽어요. 좁은 화면에서는 이 보기가 기본이에요.
          </li>
          <li data-tip="file">
            <b class="font-semibold">파일 누르기</b> — 그 파일의 해설과 코드를 열어요.
          </li>
        </ul>
        <p :class="TEXT">
          모르는 말이 나오면 <RouterLink to="/help/glossary">용어 사전</RouterLink>을 보세요.
        </p>
      </section>
    </div>
  </section>
</template>
