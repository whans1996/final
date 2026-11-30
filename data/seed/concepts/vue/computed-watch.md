---
name: computed와 watch
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/essentials/computed
---

## summary

computed는 반응형 데이터로부터 값을 도출하고 의존성이 바뀔 때만 다시 계산하는 계산된 속성이고, 상태 변경에 반응해 부수 효과를 수행하는 일은 watcher가 맡는다.

## body

## 핵심
- computed: 의존하는 값이 바뀔 때만 다시 계산한다. 템플릿의 복잡한 식을 옮기기 좋다. 계산만 하고 상태를 바꾸지 않는다.
- 메서드로도 같은 결과를 얻지만, 메서드는 리렌더가 일어날 때마다 함수를 다시 실행한다.
- watch(watcher): 상태 변경에 반응해 부수 효과를 수행할 때 쓴다.

## 주의
- computed 안에서 API를 부르거나 다른 상태를 바꾸지 않는다.
- computed가 돌려준 값은 읽기 전용으로 다루고, 바꾸려면 그 값이 의존하는 원본 상태를 바꾼다.

## summary-beginner

computed는 재료가 바뀔 때만 새로 계산해 두는 "자동 계산 칸"이고, watch는 값이 바뀌면 서버 요청 같은 일을 대신 해 주는 "알림 담당"이에요.

## summary-junior

`computed(getter)`는 반응형 의존성을 추적해 결과를 캐시하는 계산된 ref를 돌려준다. getter는 부수 효과 없이 순수 계산만 하고, 상태 변경에 반응하는 부수 효과는 watcher로 수행한다.

## summary-senior

computed는 getter를 순수 계산으로 제한하는 대신 의존성 기반 캐싱을 얻는다. getter의 유일한 책임을 값 계산·반환으로 두고, 상태 변경에 반응하는 부수 효과는 watcher에 맡긴다.

## body-beginner

computed는 다른 값을 바탕으로 새 값을 도출하는 "계산된 속성"이에요. 엑셀의 합계 칸처럼, 재료가 되는 값이 바뀌면 결과도 따라 바뀐다고 생각하면 쉬워요. 재료가 그대로면 다시 계산하지 않고 이전에 계산한 결과를 바로 돌려줘요. 템플릿에 `author.books.length > 0 ? '예' : '아니오'` 같은 긴 식을 여러 번 쓰는 대신, 이름 붙인 계산 하나로 빼 두는 거예요.

watch는 값을 계산해 돌려주는 대신, 상태가 바뀌면 거기에 반응해 부수 효과를 수행하는 watcher예요. computed 안에서는 비동기 요청이나 다른 상태 변경을 하면 안 되고, 그런 일은 watcher에서 해요.

## 용어
- 반응형 의존성: computed가 계산에 쓰는 반응형 데이터예요. Vue가 자동으로 추적해서, 이 값이 바뀔 때만 다시 계산해요.
- 캐시: 의존성이 그대로인 동안 이전에 계산한 결과를 다시 돌려주는 것이에요.
- 부수 효과: 다른 상태 변경, 비동기 요청, DOM 변경처럼 값을 계산하는 것 말고 다른 일을 하는 것이에요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 `computed(() => list.value.length)` 같은 줄이 보이면, 무엇에 의존해 계산되는지부터 찾아보세요.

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
- getter 안에서 다른 상태 변경, 비동기 요청, DOM 변경을 하지 않는다. 상태 변경에 반응하는 부수 효과는 watcher로 수행한다.
- 반환된 값은 파생 상태라 읽기 전용으로 다루고, 새 계산이 필요하면 그 값이 의존하는 소스 상태를 업데이트한다.

## body-senior

## 설계 의도
computed는 "다른 값에서 이 값을 어떻게 도출하는가"를 선언적으로 적는 도구로 좁혀져 있다. getter를 순수하게 제한했기 때문에 의존성이 바뀌지 않으면 결과가 같다고 보고 캐시할 수 있다. getter의 유일한 책임은 값을 계산해 반환하는 것이고, 상태 변경에 반응하는 부수 효과는 watcher가 수행한다.

## 다른 선택지와 기준
- 메서드: 결과는 같지만 리렌더마다 다시 실행된다. 큰 배열을 도는 계산이나 다른 computed가 의존하는 값이면 computed가 낫고, 캐싱이 필요 없으면 메서드로 충분하다.
- 쓰기 가능한 computed: 하나의 값을 여러 원본 상태로 나눠 써야 하는 드문 경우에 setter를 둔다. 기본으로는 읽기 전용을 유지하는 편이 흐름을 추적하기 쉽다.
- watcher: getter에 둘 수 없는 부수 효과를 상태 변경에 반응해 수행해야 할 때 쓴다.

## 위험
- 반환값은 소스 상태가 바뀔 때마다 새로 생성되는 임시 스냅샷이다. 스냅샷을 변경하는 것은 의미가 없으므로 읽기 전용으로 다루고, 소스 상태를 업데이트해 새 계산을 일으킨다.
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
