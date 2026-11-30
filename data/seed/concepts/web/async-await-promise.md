---
name: async/await와 Promise
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Statements/async_function
---

## summary

Promise는 나중에 끝나는 작업(서버 요청 등)의 결과를 나타내는 객체이고, async/await는 그 결과를 동기 코드처럼 순서대로 기다리게 해 주는 문법이다.

## body

## 핵심
- `async` 함수는 항상 Promise를 반환한다.
- `await`는 Promise가 끝날 때까지 그 함수의 실행을 멈추고 결과값을 꺼낸다.
- 실패(reject)는 `try/catch`로 잡는다.

## AI 코드에서 보이는 모습
Vue 컴포넌트와 Pinia 액션에서 API를 호출할 때 거의 항상 쓰인다.

## 주의
- `await`를 빼먹으면 값 대신 Promise 객체를 쓰게 된다.
- 서로 독립된 요청을 하나씩 await하면 느리다. `Promise.all`로 동시에 보낸다.

## summary-beginner

async/await는 카페에서 진동벨을 받고 기다리다가 벨이 울리면 음식을 받는 것처럼, 시간이 걸리는 작업이 끝날 때까지 기다린 뒤 다음 줄로 넘어가게 해 주는 문법이에요.

## summary-junior

`async function`은 항상 Promise를 반환하고, 그 안의 `await`는 Promise가 해결될 때까지 함수 실행을 멈췄다가 결과값을 받아 이어서 실행한다. 실패는 `try/catch`로 잡는다.

## summary-senior

async/await는 Promise 체인을 동기 코드 모양으로 바꿔 읽기 쉽게 해 주지만, await를 줄줄이 쓰면 서로 독립인 작업까지 차례로 기다리게 되므로 동시성은 직접 설계해야 한다.

## body-beginner

카페에서 주문하면 진동벨을 받죠. 음식이 나올 때까지 계산대 앞에 서 있지 않고, 벨이 울리면 받으러 가요. Promise가 이 진동벨이고, `await`는 "벨이 울릴 때까지 여기서 기다렸다가 음식을 받아 다음 일을 하자"는 뜻이에요. 덕분에 서버 응답을 기다리는 코드도 위에서 아래로 읽히게 쓸 수 있어요.

`await`는 앞에 `async`를 붙인 함수 안에서만 쓸 수 있어요. 바깥에서 쓰면 문법 오류가 나요.

## 용어
- Promise: 지금은 없지만 나중에 생길 결과를 담는 상자예요. 결과가 나오면 "해결"됐다고 해요.
- async 함수: 앞에 `async`를 붙인 함수예요. 무엇을 return하든 결과가 Promise에 담겨 나가요.
- await: Promise의 결과가 나올 때까지 그 async 함수를 잠깐 멈추게 해요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 서버에 데이터를 요청하는 함수(`loadUser`, `fetchList` 같은 이름)를 보면 거의 항상 async/await가 쓰여 있어요. 화면이 무엇을 기다리는지 알고 싶으면 `await`가 붙은 줄부터 찾아보세요.

## body-junior

## 핵심
- `async function`의 반환값은 항상 Promise다. `return 1`은 `return Promise.resolve(1)`과 같다.
- `await`는 Promise가 해결될 때까지 async 함수를 멈추고, 해결되면 그 값을 받아 실행을 이어 간다. Promise가 아닌 값을 await하면 해결된 Promise로 바뀐다.
- `await`는 async 함수 본문 안에서만 쓸 수 있다. 바깥에서 쓰면 `SyntaxError`다.

## 순서
1. async 함수를 부르면 첫 `await` 전까지의 코드는 동기적으로 실행된다.
2. `await`를 만나면 함수가 멈추고 기다리던 Promise가 해결되기를 기다린다.
3. 해결되면 다음 줄부터 이어서 실행되고, 마지막 return 값이 함수가 반환한 Promise의 결과가 된다.

await가 하나도 없는 async 함수는 끝까지 동기적으로 돈다. 반대로 await가 있으면 함수는 항상 비동기로 끝난다. 그래서 async 함수의 결과를 쓰는 쪽도 `await`나 `.then`으로 받아야 한다.

## 주의
- 실패한 Promise는 `try { await ... } catch (e) { ... }`로 잡는다. `.catch()`·`.then()` 체인은 이 모양으로 바꿔 쓸 수 있다.
- `const a = await f(); const b = await g();`라고 쓰면 `g`는 `f`가 끝난 뒤에야 시작한다. 서로 독립이면 둘을 먼저 시작하거나 `Promise.all`로 묶는다.
- `return` 뒤에 꼭 `await`를 붙이지 않아도 반환값은 Promise로 감싸진다.

## body-senior

async/await는 Promise를 대신하는 새 모델이 아니라 그 위에 얹은 문법이다. 문서도 이것을 제너레이터와 Promise를 묶은 것에 빗댄다. 얻는 것은 가독성이다. `.catch()`로 대체 데이터를 받고 `.then()`으로 가공하던 체인을 함수 하나와 try/catch로 쓸 수 있다. 대가는 실행 순서가 코드 모양에 숨는다는 점이다.

### 동시성 선택지
- 차례로 await: 두 번째 작업은 첫 작업이 끝난 뒤에야 시작한다. 2초·1초 작업이면 모두 3초가 걸린다.
- 먼저 시작하고 나중에 await: 두 작업은 동시에 돌지만 await는 여전히 차례대로라, 빨리 끝난 결과도 느린 작업을 기다린다. 2초가 걸린다.
- `Promise.all`: 같은 2초가 걸리고 결과를 배열로 한 번에 받는다.
- Promise마다 `.then`을 따로 달기: 먼저 끝난 것부터 처리한다.

### 위험
- await가 없는 async 함수는 동기적으로 실행된다. `async`를 붙였다고 무거운 계산이 비동기가 되지는 않는다.
- 독립 요청을 습관처럼 차례로 await하는 코드는 AI가 쓴 코드에서 흔한 성능 문제이니 리뷰 때 먼저 본다.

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
