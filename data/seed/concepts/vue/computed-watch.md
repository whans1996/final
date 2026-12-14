---
name: computed와 watch
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/guide/essentials/watchers
prereq: 반응성 (ref·reactive)
---

## summary

computed는 파생 값을 선언적으로 계산하는 데 쓰고, DOM 변경이나 비동기 작업 결과로 다른 상태를 바꾸는 부수 효과는 상태 변화에 반응하는 watch(감시자)로 수행한다.

## body

## 핵심
- computed: 다른 반응형 상태에서 파생 값을 선언적으로 계산한다.
- watch: 반응형 상태가 바뀔 때마다 콜백을 실행해 부수 효과를 수행한다. 질문이 바뀌면 API를 불러 답을 가져오는 식이다.
- watch의 소스는 ref(계산된 ref 포함), 반응형 객체, getter 함수, 이들을 담은 배열이 될 수 있다.
- `immediate: true`로 콜백을 처음에 바로 한 번 실행할 수 있고, `watchEffect()`는 콜백에서 읽은 반응형 값을 자동으로 추적한다.

## 주의
- `watch(obj.count, ...)`처럼 반응형 객체의 속성을 바로 넘기면 숫자가 전달되어 동작하지 않는다. `() => obj.count` getter로 감싼다.
- watch는 기본으로 얕게 동작해 중첩 속성 변경에는 반응하지 않는다. `deep: true`로 바꿀 수 있지만 큰 데이터 구조에서는 모든 중첩 속성을 순회해 비용이 크다.
- 요청이 끝나기 전에 소스가 다시 바뀌면 오래된 값으로 콜백 로직이 실행된다. `onWatcherCleanup()`이나 `onCleanup`으로 이전 요청을 취소한다.

## summary-beginner

computed는 다른 값으로 새 값을 계산해 보여 주는 "자동 계산 칸"이고, watch는 값이 바뀌면 서버 요청 같은 일을 대신 해 주는 "알림 담당"이에요.

## summary-junior

`computed()`로 파생 값을 선언적으로 계산하고, 상태 변화에 반응하는 부수 효과는 `watch(source, callback, options)`나 의존성을 자동으로 추적하는 `watchEffect()`로 수행한다.

## summary-senior

computed는 파생 값 계산만 맡고 부수 효과는 감시자로 분리한다. watch는 의존성 추적과 부수 효과를 나눠 실행 시점을 정밀하게 제어하고, watchEffect는 둘을 합쳐 간결한 대신 의존성이 명시적이지 않다.

## body-beginner

엑셀 표에 빗대어 볼게요. 합계 칸은 다른 칸의 숫자로 값을 계산해 보여 주기만 해요. computed가 이런 칸이에요. 다른 반응형 값에서 새 값을 어떻게 계산하는지 선언적으로 적어 둬요.

그런데 값이 바뀌었을 때 계산 말고 다른 일을 해야 할 때가 있어요. 공식 문서 예제에서는 사용자가 입력한 질문에 물음표가 들어가면 서버에 요청을 보내 답을 받아 와요. 이런 일은 watch가 맡아요. 지켜보는 값이 바뀔 때마다 넘겨 둔 콜백을 실행해 줘요.

## 용어
- 반응형 상태: Vue가 변화를 지켜보는 값이에요. `ref()`나 `reactive()`로 만들어요.
- 부수 효과: DOM을 바꾸거나 비동기 작업 결과로 다른 상태를 바꾸는 것처럼, 값을 계산하는 것 말고 다른 일을 하는 것이에요.
- 선언적: 계산 순서를 일일이 시키지 않고 "이 값은 저 값들로 이렇게 만든다"는 관계만 적어 두는 방식이에요.
- 콜백: 값이 바뀌었을 때 실행해 달라고 watch에 넘기는 함수예요. 새 값과 이전 값을 받아요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 `watch(keyword, async (value) => ...)`처럼 검색어가 바뀌면 목록을 다시 불러오는 코드가 보이면 watch를 쓰는 거예요. 화면에 보여 줄 값을 계산하기만 하면 computed부터, 값이 바뀔 때 요청을 보내야 하면 watch를 떠올려 보세요.

## body-junior

## 핵심
- `watch(source, callback, options)`의 소스는 ref(계산된 ref 포함), 반응형 객체, getter 함수, 여러 소스의 배열이 될 수 있다. 콜백은 새 값과 이전 값을 받는다.
- 반응형 객체를 직접 넘기면 암묵적으로 깊은 감시자가 된다. getter가 객체를 반환하면 다른 객체를 반환할 때만 실행되며, `{ deep: true }`를 주면 깊게 감시한다.
- `immediate: true`는 콜백을 즉시 한 번 실행하고, `once: true`(3.4+)는 소스가 바뀔 때 한 번만 실행한다.
- `watchEffect()`는 콜백을 즉시 실행하면서, 동기 실행 중에 읽은 반응형 값을 의존성으로 자동 추적한다.

## 순서
1. 반응형 상태가 바뀌면 컴포넌트 업데이트와 감시자 콜백이 함께 트리거될 수 있다.
2. 감시자 콜백은 중복 호출을 막기 위해 배치 처리된다.
3. 기본으로 콜백은 상위 컴포넌트 업데이트 뒤, 소유 컴포넌트의 DOM 업데이트 전에 실행된다.

그래서 기본 콜백에서 소유 컴포넌트의 DOM을 읽으면 업데이트 전 상태다. 업데이트된 DOM이 필요하면 `flush: 'post'`나 `watchPostEffect()`를 쓴다.

## 주의
- `watch(obj.count, ...)`는 숫자를 넘기므로 동작하지 않는다. `() => obj.count`처럼 getter로 감싼다.
- 비동기 콜백을 쓰는 `watchEffect()`는 첫 `await` 전에 읽은 속성만 추적한다.

## body-senior

## 설계 의도
computed는 파생 값을 선언적으로 계산하는 역할로 두고, DOM 변경이나 비동기 결과에 따른 상태 변경 같은 부수 효과는 감시자로 나눴다. watch는 명시한 소스만 추적하고 소스가 실제로 바뀔 때만 콜백을 실행해, 의존성 추적과 부수 효과를 분리하고 실행 시점을 정밀하게 제어하게 한다. watchEffect는 둘을 한 단계로 합쳐 편리하고 간결한 대신 반응형 의존성이 명시적이지 않다.

## 다른 선택지와 기준
- 의존성이 여러 개이면 `watchEffect()`로 의존성 목록을 직접 관리하지 않아도 된다. 중첩 구조의 일부 속성만 쓴다면 실제로 읽은 속성만 추적하므로 깊은 감시자보다 효율적일 수 있다.
- `flush: 'sync'`는 배치 없이 변경마다 실행되므로 단순한 불리언 감시에만 쓰고, 배열처럼 동기적으로 여러 번 바뀌는 소스에는 피한다.

## 위험
- 깊은 감시는 모든 중첩 속성을 순회하므로 큰 데이터 구조에서 비용이 크다.
- `onWatcherCleanup()`(3.5+)은 콜백의 동기 실행 중에만 호출할 수 있어 `await` 뒤에서는 쓸 수 없다. 이때는 콜백 인자로 받은 `onCleanup`을 쓴다.
- 비동기 콜백 안에서 만든 감시자는 소유 컴포넌트에 바인딩되지 않으므로, 메모리 누수를 막으려면 반환된 핸들 함수로 직접 중단해야 한다.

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
