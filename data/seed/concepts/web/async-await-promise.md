---
name: async/await와 Promise
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_promises
---

## summary

Promise는 아직 끝나지 않은 작업의 결과를 나중에 받기로 한 약속을 값으로 만든 객체다. 결과를 쓸 코드는 `then`·`catch`로 붙이고, async/await는 같은 일을 위에서 아래로 읽히는 모양으로 쓰게 해 주는 문법이다.

## body

## 핵심
- Promise는 대기(pending)에서 시작해 이행(fulfilled)이나 거부(rejected) 중 한 번만 결정되고, 결정된 뒤에는 바뀌지 않는다.
- `then`은 호출할 때마다 새 Promise를 돌려준다. 콜백이 값을 반환하면 그 값으로, Promise를 반환하면 그 Promise가 끝난 결과로 다음 단계가 이어진다.
- `catch(f)`는 `then(undefined, f)`와 같다. 체인 끝에 하나만 두면 앞 단계 어디서 난 거부든 받는다.
- async 함수는 항상 Promise를 돌려준다. 함수 안에서 `return`한 값은 이행 값이, 던진 예외는 거부 이유가 된다.
- `await`는 그 async 함수의 실행만 멈추고, 프로그램 전체를 멈추지 않는다.

## 주의
- `await`를 빠뜨리면 결과 대신 Promise 객체를 다루게 된다. 예제의 `forgotAwait`처럼 속성이 `undefined`로 나와도 오류가 나지 않아 늦게 발견된다.
- `then` 콜백 안에서 새 비동기 작업을 시작했다면 그 Promise를 `return`해야 다음 단계가 기다린다.
- 서로 기다릴 필요가 없는 요청을 `await`로 하나씩 부르면 시간이 더해진다. 동시에 시작하려면 `Promise.all`을 쓴다.

## summary-beginner

Promise는 "결과가 나오면 알려 줄게" 하고 먼저 받아 두는 교환권이에요. async/await를 쓰면 교환권을 받은 뒤 결과가 올 때까지 기다리는 코드를 평소처럼 한 줄씩 쓸 수 있어요.

## summary-junior

`then`은 새 Promise를 돌려주어 단계를 잇게 하고, 거부는 체인 끝 `catch`가 받는다. async 함수에서는 같은 흐름을 `await`와 `try/catch`로 쓰고, 독립된 요청은 `Promise.all`로 동시에 시작한다.

## summary-senior

Promise는 비동기 결과를 넘기고 조합할 수 있는 값으로 만들어, 콜백을 남의 함수에 맡기던 방식의 불확실성을 줄였다. async/await는 그 위의 문법일 뿐이라 의미는 같고, 대신 순차 대기와 빠뜨린 await가 코드 모양만으로는 잘 보이지 않는다.

## body-beginner

빵집에서 케이크를 주문하면 교환권을 받아요. 케이크가 다 될 때까지 계산대 앞에 서 있지 않고, 다른 볼일을 보다가 "다 됐어요" 연락이 오면 찾으러 가요. Promise가 이 교환권이에요. 서버에서 데이터를 받아 오는 함수는 데이터 대신 교환권을 먼저 돌려줘요.

교환권에는 두 가지 결말이 있어요. 케이크를 받는 경우(이행)와 "재료가 떨어졌어요" 연락을 받는 경우(거부)예요. `then`에는 받았을 때 할 일을, `catch`에는 못 받았을 때 할 일을 적어 둬요.

`async`가 붙은 함수 안에서는 교환권 앞에 `await`를 붙여 "결과가 나올 때까지 여기서 기다릴게"라고 쓸 수 있어요. 이렇게 하면 `then`을 여러 번 잇지 않아도 위에서 아래로 읽히는 코드가 돼요. 기다리는 동안에도 화면은 멈추지 않아요. 그 함수만 잠깐 쉬는 거예요.

## 용어
- 비동기: 시간이 걸리는 일을 맡겨 두고, 끝나기를 기다리지 않고 다음 일을 하는 방식이에요
- Promise: 비동기 작업의 결과를 나중에 받을 수 있게 해 주는 객체예요
- 이행·거부: Promise가 성공으로 끝나는 것과 실패로 끝나는 것이에요
- then·catch: 이행했을 때와 거부됐을 때 할 일을 붙이는 메서드예요
- async·await: 기다리는 코드를 위에서 아래로 쓰게 해 주는 키워드예요

## 언제 보게 되나
Vue 컴포넌트나 Pinia 스토어에서 서버 API를 부르는 함수를 열면 `await`가 붙은 줄이 있어요. 그 줄을 차례로 따라가면 화면이 무엇을 기다리는지 보여요.

## body-junior

## 핵심
- 예제 1번 `loadConceptsUrl`은 `then`을 두 번 이었다. 첫 `then` 콜백이 두 번째 `api.get`의 Promise를 `return`하므로, 다음 `then`은 그 요청이 끝난 결과를 받는다.
- 2번 `loadConceptsUrlAsync`는 같은 흐름을 `await`로 썼다. 체인 끝 `catch`가 하던 일을 `try/catch`가 맡는다.
- 3번 `loadDashboard`는 프로필과 복습 계획을 `Promise.all`로 동시에 요청한다. 결과 배열의 순서는 끝난 순서가 아니라 넘긴 순서다.
- 배지처럼 실패해도 화면을 띄울 수 있는 부가 정보는 `Promise.allSettled`로 받는다. 각 결과는 `{ status: "fulfilled", value }`나 `{ status: "rejected", reason }` 모양이다.

## 순서
1. `then` 콜백은 Promise가 이미 이행된 상태여도 그 자리에서 바로 불리지 않고, 지금 실행 중인 코드가 끝난 뒤 불린다.
2. async 함수는 첫 `await`까지는 동기로 실행되고, 그다음은 기다리던 Promise가 결정된 뒤 이어진다.
3. `Promise.all`은 모두 이행되면 이행하고, 하나라도 거부되면 그 이유로 바로 거부된다.

1번처럼 콜백을 항상 나중에 부르는 이유는, 이미 끝난 Promise인지 아닌지에 따라 실행 순서가 달라지지 않게 하려는 것이다.

## 그 밖의 조합
- `Promise.any`: 처음으로 이행한 결과를 쓴다. 모두 거부되면 거부된다.
- `Promise.race`: 이행이든 거부든 가장 먼저 결정된 결과를 따른다.

## body-senior

## 설계 의도
콜백을 다른 함수에 넘기는 방식에서는 그 콜백이 한 번만, 제때 불릴지를 넘긴 쪽이 통제할 수 없었다. Promise는 결과를 값으로 돌려받게 해서 이 통제를 호출한 쪽으로 되돌린다. 한 번만 결정되고, 콜백은 항상 비동기로 불리며, 결과를 다른 함수에 넘기거나 `Promise.all`로 합칠 수 있다. async/await는 이 모델을 바꾸지 않고 문법만 얹었으므로 기존 Promise 함수를 그대로 `await`할 수 있다.

## 대가
- `await`가 줄마다 있으면 독립된 요청도 하나씩 기다리는 순차 실행이 되기 쉽다. 코드는 짧아 보여도 응답 시간은 요청 시간의 합이 된다.
- Promise 자체에는 취소가 없다. `Promise.all`이 먼저 거부해도 나머지 요청은 계속 진행되고, 결과만 버려진다. 실제로 멈추려면 요청 쪽에 취소 수단(fetch의 `AbortController` 등)을 따로 넘겨야 한다.

## 다른 선택지
- 하나라도 실패하면 화면 전체가 의미 없을 때는 `Promise.all`, 부분 결과라도 보여 줄 수 있으면 `Promise.allSettled`가 맞다.
- 앞 결과가 다음 요청의 입력이면(예제 1·2번) 순차 실행이 필요하다. 이 경우 `for...of` 안에서 `await`하는 편이 `reduce`로 체인을 엮는 것보다 읽기 쉽다.
- `setTimeout` 같은 콜백 API는 예제의 `wait`처럼 가장 아래 층에서 한 번만 Promise로 감싸고, 위에서는 감싼 함수만 쓰기를 권한다.

## 위험
거부를 어디서도 받지 않으면 브라우저는 `unhandledrejection` 이벤트로만 알린다. 이 처리기는 전역이라 어느 화면에서 난 거부인지 구분하기 어렵다. 체인은 `return`하거나 `await`해서 끝까지 호출자에게 이어 주는 편이 좋다.

## example

```js
// 서버 대신 쓰는 가짜 API: 10ms 뒤 응답한다
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const api = {
  async get(url) {
    await wait(10);
    if (url.endsWith("/badges")) throw new Error("배지 서버 점검 중");
    return { data: { url } };
  },
};

// 1) then 체인: 다음 요청의 Promise를 return해야 다음 then이 기다린다
function loadConceptsUrl(analysisId) {
  return api
    .get(`/api/analyses/${analysisId}`)
    .then((res) => api.get(`${res.data.url}/concepts`))
    .then((res) => res.data.url)
    .catch((e) => `실패: ${e.message}`);
}

// 2) 같은 흐름을 async/await로
async function loadConceptsUrlAsync(analysisId) {
  try {
    const analysis = await api.get(`/api/analyses/${analysisId}`);
    const concepts = await api.get(`${analysis.data.url}/concepts`);
    return concepts.data.url;
  } catch (e) {
    return `실패: ${e.message}`;
  }
}

// 3) 서로 기다릴 필요 없는 요청은 동시에 시작한다
async function loadDashboard(userId) {
  const [profile, plan] = await Promise.all([
    api.get(`/api/users/${userId}`),
    api.get(`/api/users/${userId}/review-plan`),
  ]);
  const [badges] = await Promise.allSettled([api.get(`/api/users/${userId}/badges`)]);
  return {
    profile: profile.data.url,
    plan: plan.data.url,
    badges: badges.status === "fulfilled" ? badges.value.data : badges.reason.message,
  };
}

// 4) await를 빠뜨리면 Promise 객체의 속성을 읽는다
async function forgotAwait() {
  const res = api.get("/api/quizzes/today");
  return res.data;
}

loadConceptsUrl(5).then(console.log); // /api/analyses/5/concepts
loadConceptsUrlAsync(5).then(console.log); // /api/analyses/5/concepts
loadDashboard(1).then(console.log);
// { profile: '/api/users/1', plan: '/api/users/1/review-plan', badges: '배지 서버 점검 중' }
forgotAwait().then(console.log); // undefined
```
