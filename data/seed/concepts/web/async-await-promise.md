---
name: async/await와 Promise
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_promises
---

## summary

Promise는 비동기 작업이 돌려주는 객체로, 콜백을 함수에 넘기는 대신 이 객체에 `then`·`catch`로 붙인다. async/await는 Promise 위에 얹은 문법으로, 비동기 코드를 동기 코드처럼 읽히게 써 준다.

## body

## 핵심
- `then()`은 원래와 다른 새 Promise를 돌려주므로 단계를 이어 붙여 체인을 만들 수 있다.
- `catch(f)`는 `then(null, f)`의 줄임이라, 모든 단계의 오류 처리가 같으면 체인 끝에 하나만 단다.
- async 함수 안에서는 `await` 뒤의 실패를 `try/catch`로 잡는다.
- 여러 작업을 동시에 돌리는 조합 도구로 `Promise.all`·`Promise.allSettled`·`Promise.any`·`Promise.race`가 있다.

## AI 코드에서 보이는 모습
Vue 컴포넌트나 Pinia 액션에서 API를 부르는 코드를 읽을 때는 `await`가 붙은 줄부터 따라가 보면 흐름이 잡힌다.

## 주의
- `await`는 빠뜨리기 쉽고, 이 실수는 Promise를 값처럼 쓰다가 타입이 어긋날 때에야 드러난다.
- `then` 콜백 안에서 시작한 Promise를 `return`하지 않으면 그 결과를 추적할 수 없는 '떠 있는(floating)' Promise가 된다.
- `Promise.all`은 하나라도 거부되면 바로 거부되므로, 모든 작업이 끝나기를 기다려야 하면 `Promise.allSettled`를 쓴다.

## summary-beginner

Promise는 카페 진동벨처럼 "결과가 나오면 알려 줄게" 하고 먼저 건네받는 객체예요. async/await를 쓰면 그 결과를 기다리는 코드를 평범한 동기 코드처럼 위에서 아래로 쓸 수 있어요.

## summary-junior

`then(성공 콜백, 실패 콜백)`은 새 Promise를 반환해 단계를 체인으로 잇게 하고, 오류는 체인 끝의 `catch`가 모은다. async 함수에서는 같은 흐름을 `await`와 `try/catch`로 쓴다.

## summary-senior

async/await는 Promise 위에 얹은 문법이라 기존 Promise 함수를 거의 그대로 쓰면서 동기 코드처럼 읽히게 해 주지만, `await`를 빠뜨려도 타입이 어긋나기 전까지 드러나지 않는다는 대가가 있다.

## body-beginner

카페에서 주문하면 진동벨을 받죠. 음식이 나올 때까지 계산대 앞에 서 있지 않고, 벨이 울리면 받으러 가요. Promise가 이 진동벨이에요. 시간이 걸리는 함수는 결과 대신 Promise를 돌려주고, 우리는 거기에 "성공하면 이걸 해 줘", "실패하면 저걸 해 줘" 하는 콜백을 붙여요.

`async`/`await`를 쓰면 같은 일을 `await` 키워드만 빼면 동기 코드와 똑같아 보이는 모양으로 쓸 수 있어요. 그리고 `await`가 기다리는 동안 프로그램 전체가 멈추지는 않아요. 그 값이 필요한 부분만 기다리고, 다른 비동기 작업은 계속 돌아가요.

## 용어
- Promise: 비동기 작업이 돌려주는 객체예요. 여기에 콜백을 붙여 결과를 받아요.
- then·catch: Promise에 성공 콜백과 실패 콜백을 붙이는 메서드예요.
- await: Promise 앞에 붙여 그 결과가 나올 때까지 기다리게 하는 키워드예요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 서버에 데이터를 요청하는 함수를 읽을 때, `await`가 붙은 줄부터 찾아보면 화면이 무엇을 기다리는지 알 수 있어요. `.then(...).catch(...)`로 이어 쓴 코드를 만나도 겁먹지 마세요. 같은 일을 다른 모양으로 쓴 것이라고 생각하면 돼요.

## body-junior

## 핵심
- `then(successCallback, failureCallback)`은 원래와 다른 새 Promise를 반환하므로, 단계마다 `then`을 이어 체인을 만든다.
- `then` 콜백이 Promise를 반환하면 그 Promise가 끝날 때까지 기다렸다가, 다음 콜백에는 Promise가 아니라 이행 값이 넘어간다.
- async 함수에서는 같은 체인을 줄마다 `await`를 붙여 쓰고, 오류는 `try/catch`로 잡는다.

## 순서
1. `then`에 넘긴 함수는 이미 해결된 Promise라도 동기적으로 호출되지 않는다. `Promise.resolve().then(() => console.log(2)); console.log(1);`은 1, 2 순서로 찍힌다.
2. `setTimeout`으로 만든 `wait(0)`의 `then`보다 `Promise.resolve()` 뒤의 `then` 체인이 먼저 찍힌다.
3. `catch` 뒤에 이어 붙인 `then`은 앞에서 오류가 났든 아니든 실행된다.

`then` 콜백을 항상 비동기로 부르는 것은, 이미 해결됐는지에 따라 실행 순서가 달라지는 놀라움을 막기 위해서다.

## 주의
- `then` 콜백에서 `fetch(url)`을 시작하고 `return`을 빠뜨리면 다음 `then`은 `undefined`를 받고, 그 요청이 성공했는지도 알 수 없다.
- 경합이 있으면 더 나쁘다. 마지막 핸들러의 Promise를 반환하지 않으면 다음 `then`이 일찍 불려 덜 채워진 값을 읽는다.
- 단순한 체인은 중첩하지 말고 평평하게 두는 편이 좋다.

## body-senior

async/await는 Promise를 대신하는 새 모델이 아니라 그 위에 얹은 문법이다. 그래서 Promise를 돌려주는 기존 함수를 거의 고치지 않고 옮겨 갈 수 있고, 동시성 의미도 일반 Promise 체인과 같다. 얻는 것은 동기 코드와의 대칭으로, 체인 끝 `catch`가 하던 일을 `try/catch` 하나로 쓴다. Promise 체인 끝의 `catch()`는 던진 예외와 프로그래밍 오류까지 잡으므로, async/await 없이 `try/catch`를 쓸 일은 거의 없다.

### 동시성 선택지
- `Promise.all`: 결과를 배열로 받지만, 하나가 거부되면 즉시 거부되고 나머지 작업의 결과는 반환값으로 얻을 수 없다.
- `Promise.allSettled`: 모든 작업이 끝날 때까지 기다린 뒤 이행된다.
- 순차 조합: `reduce`로 `then`을 잇거나 `for...of` 안에서 `await`해 앞 결과를 다음 함수에 넘긴다.

### 위험
- `Promise.all`이 일찍 거부된 뒤에도 남은 작업은 계속 돌아, 예상치 못한 상태가 남을 수 있다.
- 처리되지 않은 거부를 받는 rejection 이벤트 핸들러는 컨텍스트마다 전역이라, 출처와 상관없이 모든 오류가 같은 핸들러로 간다.
- `setTimeout` 같은 콜백 API는 가장 낮은 층에서 한 번 Promise로 감싸고, 그 뒤로는 직접 부르지 않는 편이 안전하다.

## example

```js
async function loadDashboard(userId) {
  try {
    const [profile, stats] = await Promise.all([
      api.get("/api/users/" + userId),
      api.get("/api/users/" + userId + "/stats"),
    ]);
    return { profile: profile.data, stats: stats.data };
  } catch (error) {
    console.error("대시보드 로딩 실패", error);
    throw error;
  }
}
```
