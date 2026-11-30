---
name: computed와 watch
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/essentials/computed
---

## summary

computed는 다른 상태로부터 계산되는 값을 캐시해 두는 반응형 값이고, watch는 상태가 바뀔 때 API 호출 같은 부수 효과를 실행한다.

## body

## 핵심
- computed: 의존하는 값이 바뀔 때만 다시 계산한다. 템플릿의 복잡한 식을 옮기기 좋다. 계산만 하고 상태를 바꾸지 않는다.
- watch: 특정 값을 지켜보다가 바뀌면 콜백을 실행한다. 검색어 변경 → 목록 재조회 같은 경우.
- `watch(..., { immediate: true })`로 처음에도 한 번 실행할 수 있다.

## 주의
- computed 안에서 API를 부르거나 다른 상태를 바꾸지 않는다.
- 계산으로 충분한 것을 watch + 별도 상태로 만들면 동기화 버그가 생긴다.

## summary-beginner

computed는 재료가 바뀔 때만 새로 계산해 두는 "자동 계산 칸"이고, watch는 값이 바뀌면 서버 요청 같은 일을 대신 해 주는 "알림 담당"이에요.

## summary-junior

`computed(getter)`는 반응형 의존성을 추적해 결과를 캐시하는 계산된 ref를 돌려준다. 상태 변화에 반응해 부수 효과를 실행하는 일은 watcher가 맡는다.

## summary-senior

computed는 getter를 순수 계산으로 제한하는 대신 의존성 기반 캐싱을 얻는다. 부수 효과를 watcher로 분리해 파생 값과 동작의 책임을 나눈 설계다.

## body-beginner

엑셀에서 합계 칸을 떠올려 보세요. 위 칸의 숫자가 바뀌면 합계가 저절로 다시 계산되고, 숫자가 그대로면 합계를 다시 계산하지 않아요. computed가 바로 이런 칸이에요. 템플릿에 `author.books.length > 0 ? '예' : '아니오'` 같은 긴 식을 여러 번 쓰는 대신, 이름 붙인 계산 하나로 빼 두는 거예요.

watch는 성격이 달라요. 무언가를 계산해 돌려주는 대신 "이 값이 바뀌면 이 일을 해 줘"라고 맡겨 두는 도구예요. 검색어가 바뀌면 목록을 다시 불러오는 일처럼 바깥에 영향을 주는 동작에 써요.

## 용어
- 반응형 의존성: 계산에 쓰여서 Vue가 변화를 지켜보는 값
- 캐시: 한 번 계산한 결과를 저장해 두고 다시 쓰는 것
- 부수 효과: 서버 요청, 다른 상태 변경, DOM 변경처럼 계산 밖으로 영향을 주는 일

## 언제 보게 되나
AI가 만든 Vue 코드에서 `const count = computed(() => list.value.length)`처럼 목록 개수나 필터 결과를 만들 때 자주 봐요.

## body-junior

## 핵심
- `computed()`는 getter 함수를 받아 계산된 ref를 반환한다. 스크립트에서는 `.value`로 읽고, 템플릿에서는 자동 언래핑되어 `.value` 없이 쓴다.
- 의존성은 자동으로 추적된다. getter 안에서 읽은 반응형 값이 바뀔 때만 다시 평가하고, 그 전에는 저장된 결과를 즉시 돌려준다.
- 기본은 getter 전용이라 값을 대입하면 런타임 경고가 난다. 꼭 필요하면 `computed({ get, set })`로 쓰기 가능한 계산된 속성을 만든다.
- 3.4 이상에서는 getter가 이전에 반환한 값을 인자로 받을 수 있다.

## 순서
1. 처음 접근할 때 getter가 실행되며 읽은 반응형 값을 의존성으로 기록한다.
2. 다시 접근하면 의존성이 그대로인 한 getter를 건너뛰고 캐시를 돌려준다.
3. 의존성이 바뀌면 다시 평가되고 이 값을 쓰는 바인딩이 업데이트된다.

이 순서 덕분에 비용이 큰 계산을 여러 곳에서 읽어도 한 번만 실행된다. 메서드 호출은 리렌더마다 매번 실행되므로 캐싱이 필요 없을 때만 쓴다.

## 주의
- `computed(() => Date.now())`는 `Date.now()`가 반응형 의존성이 아니라서 절대 업데이트되지 않는다.
- getter 안에서 다른 상태 변경, 비동기 요청, DOM 변경을 하지 않는다. 그런 일은 watcher로 옮긴다.
- 반환된 값을 직접 고치지 말고 그 값이 의존하는 원본 상태를 바꾼다.

## body-senior

## 설계 의도
computed는 "다른 값에서 이 값을 어떻게 도출하는가"를 선언적으로 적는 도구로 좁혀져 있다. getter를 순수하게 제한했기 때문에 의존성이 바뀌지 않으면 결과가 같다고 보고 캐시할 수 있다. 부수 효과는 watcher가 따로 맡아, 파생 상태와 동작이 한 함수에 섞이지 않는다.

## 다른 선택지와 기준
- 메서드: 결과는 같지만 리렌더마다 다시 실행된다. 큰 배열을 도는 계산이나 다른 computed가 의존하는 값이면 computed가 낫고, 캐싱이 필요 없으면 메서드로 충분하다.
- 쓰기 가능한 computed: 하나의 값을 여러 원본 상태로 나눠 써야 하는 드문 경우에 setter를 둔다. 기본으로는 읽기 전용을 유지하는 편이 흐름을 추적하기 쉽다.
- watcher: 상태 변화에 반응해 요청을 보내거나 DOM을 바꿔야 할 때 쓴다.

## 위험
- 반환값은 원본이 바뀔 때마다 새로 만들어지는 스냅샷이다. 스냅샷을 직접 바꾸면 다음 재계산에서 사라질 뿐 의미가 없다.
- 반응형이 아닌 값(`Date.now()` 등)에 기대는 getter는 갱신되지 않아 화면이 멈춘 것처럼 보인다.

## example

```vue
<script setup>
import { ref, computed, watch } from "vue";

const keyword = ref("");
const concepts = ref([]);

const count = computed(() => concepts.value.length);

watch(keyword, async (value) => {
  concepts.value = await fetchConcepts({ keyword: value });
});
</script>
```
