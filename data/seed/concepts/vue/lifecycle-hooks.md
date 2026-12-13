---
name: 생명주기 훅 (onMounted·onUnmounted)
category: vue
difficulty: JUNIOR
reference: https://ko.vuejs.org/api/composition-api-lifecycle
prereq: 반응성 (ref·reactive)
---

## summary

생명주기 훅은 컴포넌트가 화면에 붙을 때, 갱신될 때, 사라질 때 실행할 코드를 등록하는 함수다. 첫 데이터 로딩과 정리(cleanup)에 쓴다.

## body

## 핵심
- `onMounted`: DOM이 그려진 뒤 실행된다. 첫 API 호출, DOM 측정, 외부 라이브러리 초기화.
- `onUnmounted`(`onBeforeUnmount`): 컴포넌트가 사라질 때 실행된다. 타이머, 이벤트 리스너, `EventSource`, 구독을 정리한다.
- `onUpdated`: 반응형 상태 변경으로 다시 그린 뒤 실행된다. 상태를 바꾸면 무한 갱신에 빠질 수 있어 드물게 쓴다.
- `<script setup>` 본문 자체가 예전의 `created` 시점이다.

## 주의
- `setInterval`, `window.addEventListener`를 등록하고 정리하지 않으면 페이지를 떠난 뒤에도 계속 실행된다(메모리 누수, 중복 요청).
- 훅은 setup 시점에 동기적으로 등록해야 한다. `await` 뒤에서 등록하면 연결되지 않는다.

## summary-beginner

생명주기 훅은 컴포넌트가 화면에 붙은 뒤, 다시 그려진 뒤, 사라진 뒤에 "이때 이 일을 해 줘" 하고 미리 맡겨 두는 알람이에요.

## summary-junior

`onMounted`·`onUpdated`·`onUnmounted` 등은 setup 단계에서 동기적으로 호출해 마운트·DOM 업데이트·언마운트 시점에 실행될 콜백을 등록한다.

## summary-senior

훅을 setup 시점의 동기 등록으로 묶어 인스턴스와 정확히 연결하는 대신, 비동기 흐름 중에는 등록할 수 없다는 제약을 둔다. 대부분의 훅은 SSR에서 호출되지 않는다.

## body-beginner

이사 과정에 비유해 볼게요. 짐을 다 들여놓은 뒤에야 가구 위치를 재고 인터넷을 연결할 수 있죠. 이사를 나갈 때는 전기와 가스를 꼭 끊어야 하고요. 컴포넌트도 비슷해요. 화면에 다 붙은 뒤(`onMounted`)에야 그려진 요소를 만질 수 있고, 사라진 뒤(`onUnmounted`)에는 켜 두었던 타이머나 이벤트 리스너를 정리해야 해요. 정리하지 않으면 화면을 떠난 뒤에도 계속 돌아가요.

## 용어
- 마운트: 컴포넌트의 DOM이 만들어져 부모 안에 들어간 상태
- 언마운트: 컴포넌트가 화면에서 빠진 상태
- 콜백: 나중에 불러 달라고 넘겨 두는 함수

## 언제 보게 되나
AI가 만든 Vue 코드에서 `onMounted(() => { ... })` 안에서 DOM을 만지거나, `setInterval`을 켜고 `onUnmounted`에서 `clearInterval`로 끄는 모습을 볼 수 있어요. 짝이 맞는지 꼭 확인해 보세요.

## body-junior

## 핵심
- `onMounted`: 모든 동기 자식이 마운트되고 자기 DOM 트리가 부모 컨테이너에 삽입된 뒤 호출된다. 렌더링된 DOM이나 템플릿 ref에 접근하는 부수 효과를 둔다.
- `onUpdated`: 반응형 상태 변경으로 DOM 트리가 업데이트된 뒤 호출된다.
- `onUnmounted`: 모든 자식이 언마운트되고 렌더 효과·setup 중 만든 computed·watcher가 멈춘 뒤 호출된다. 타이머·DOM 리스너·서버 연결을 정리한다.
- `onBeforeMount`·`onBeforeUpdate`·`onBeforeUnmount`는 각각 그 직전에 불린다. `onBeforeUnmount` 시점의 인스턴스는 아직 완전히 동작한다.

## 순서
1. setup 단계에서 훅을 동기적으로 등록한다. 이 페이지의 모든 API가 이 규칙을 따른다.
2. `onBeforeMount`(반응형 상태 설정은 끝났고 DOM 노드는 아직 없음) → `onMounted`.
3. 상태가 바뀌면 `onBeforeUpdate` → `onUpdated`. 부모의 updated는 자식 훅 뒤에 호출된다.
4. 제거될 때 `onBeforeUnmount` → `onUnmounted`.

## 주의
- `onUpdated` 안에서 컴포넌트 상태를 바꾸면 무한 업데이트 루프가 날 수 있다. 상태를 바꿔야 하면 `onBeforeUpdate`가 안전하다.
- 여러 상태 변경이 한 렌더 사이클로 묶이므로, 특정 변경 직후의 DOM이 필요하면 `nextTick()`을 쓴다.

## body-senior

## 설계 의도
훅을 setup 단계에서 동기적으로만 호출하게 한 것은 등록 시점에 어떤 인스턴스의 훅인지 확정하기 위해서다. 대신 `await` 이후처럼 setup 흐름을 벗어난 곳에서는 등록을 기대할 수 없다.

## SSR과 클라이언트 분리
마운트·업데이트·언마운트 계열 훅은 서버 사이드 렌더링 중에 호출되지 않는다. 그래서 `onMounted`는 DOM 코드를 클라이언트로 한정하는 경계로 쓰인다. 서버에서 미리 데이터를 가져와야 하면 SSR 중에만 호출되는 `onServerPrefetch`에 Promise를 반환하는 함수를 등록한다. 서버 렌더러는 그 Promise가 해결될 때까지 기다린다. 클라이언트에서 동적으로 렌더링된 경우를 위해 `onMounted`에서 데이터가 비었는지 확인하는 패턴이 함께 쓰인다.

## 오류 경계
`onErrorCaptured`는 하위 컴포넌트에서 전파된 오류를 받는다. 여러 훅이 있으면 아래에서 위로 버블링되며, `false`를 반환하면 위쪽 훅과 `app.config.errorHandler`로 더 전파되지 않는다.

## 위험
- 오류 상태를 보여 줄 때 오류를 낸 원래 콘텐츠를 다시 렌더링하면 무한 렌더 루프에 빠진다.
- 앱 루트 컨테이너가 문서 안에 있을 때만 `onMounted` 시점의 DOM이 문서 안에 있다고 보장된다.
- 비동기 컴포넌트나 `<Suspense>` 트리 안의 자식은 부모 마운트 조건에 포함되지 않는다.

## example

```vue
<script setup>
import { ref, onMounted, onUnmounted } from "vue";

const props = defineProps({ analysisId: Number });
const status = ref(null);
let timer = null;

async function refresh() {
  status.value = await fetchAnalysisStatus(props.analysisId);
  if (status.value.status === "DONE" || status.value.status === "FAILED") {
    clearInterval(timer);
  }
}

onMounted(() => {
  refresh();
  timer = setInterval(refresh, 3000);   // 3초마다 진행률 조회
});

onUnmounted(() => clearInterval(timer)); // 화면을 떠나면 멈춘다
</script>
```
