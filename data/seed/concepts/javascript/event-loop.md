---
name: 이벤트 루프와 마이크로태스크
category: javascript
difficulty: SENIOR
reference: https://developer.mozilla.org/ko/docs/Web/API/HTML_DOM_API/Microtask_guide
---

## summary

이벤트 루프는 태스크 큐에 쌓인 작업(스크립트, 이벤트 콜백, `setTimeout` 콜백)을 차례로 실행하고, 각 태스크가 끝나 스택이 비면 Promise 콜백 같은 마이크로태스크를 모두 먼저 처리한다. 비동기 코드의 실행 순서를 이해하려면 이 구분이 필요하다.

## body

## 핵심
- 태스크는 스크립트 실행, 이벤트 발생, `setTimeout`·`setInterval` 시간 도래 때 태스크 큐에 들어간다.
- 마이크로태스크는 실행 컨텍스트 스택이 비었을 때, 다음 태스크보다 먼저 실행된다.
- Promise의 `then`·`catch` 콜백과 `MutationObserver` 콜백은 마이크로태스크로 실행된다. `queueMicrotask(fn)`으로 직접 넣을 수도 있다.
- 마이크로태스크가 다른 마이크로태스크를 넣으면, 그것도 다음 태스크 전에 같은 순회에서 처리된다.

## 주의
- `setTimeout(fn, 0)`이 Promise 콜백보다 먼저 실행된다고 생각하면 안 된다. 마이크로태스크가 먼저다.
- 마이크로태스크 안에서 마이크로태스크를 계속 넣으면 큐가 비지 않아 이벤트 루프가 다음 태스크로 넘어가지 못한다.
- 함수 안에서 `queueMicrotask`를 불러도 그 함수가 끝난 직후가 아니라 스택 전체가 빌 때 실행된다.

## summary-beginner

이벤트 루프는 은행 창구 직원이에요. 번호표 손님(태스크)을 한 명씩 받는데, 손님 한 명이 끝날 때마다 "급한 짧은 일(마이크로태스크)" 목록을 먼저 다 처리해요.

## summary-junior

이벤트 루프는 태스크 큐(`setTimeout` 콜백, 이벤트 처리기)에서 하나씩 실행하고, 스택이 빌 때마다 마이크로태스크 큐(Promise `then`, `queueMicrotask`)를 비운다.

## summary-senior

마이크로태스크는 태스크 사이에 끼어드는 짧은 작업으로 실행 순서를 일관되게 맞추고 작업을 모으게 해 준다. 대신 큐가 빌 때까지 다음 태스크를 막으므로 남용하면 루프가 멈춘다.

## body-beginner

은행 창구를 떠올려 보세요. 손님은 번호표를 뽑고 줄을 서요. 이 줄이 태스크 큐예요. 창구 직원(이벤트 루프)은 손님을 한 명씩 처리하는데, 한 명을 끝낼 때마다 옆에 붙은 "급한 메모" 묶음을 먼저 다 처리하고 다음 손님을 불러요. 이 급한 메모가 마이크로태스크예요.

그래서 `setTimeout(..., 0)`으로 "0초 뒤에 해 줘"라고 해도, 이미 붙어 있는 급한 메모(Promise 콜백)가 먼저 처리돼요.

## 용어
- 태스크: 큐에서 차례를 기다리는 큰 작업 (스크립트 실행, 클릭 처리, 타이머 콜백)
- 마이크로태스크: 지금 작업이 끝나자마자 처리하는 짧은 작업 (Promise의 `then` 콜백 등)
- 큐: 먼저 들어온 것부터 꺼내는 대기 줄
- 실행 컨텍스트 스택: 지금 실행 중인 함수들이 쌓인 곳. 이게 비어야 다음 일을 꺼내요

## 언제 보게 되나
AI가 쓴 코드의 `await`, `.then()`, `setTimeout` 출력 순서가 예상과 다를 때 이 개념이 필요해요. 콘솔 로그 순서가 이상하면 어느 것이 태스크이고 어느 것이 마이크로태스크인지 나눠 보세요.

## body-junior

## 핵심
- 태스크 큐는 들어온 순서대로 처리된다. 루프의 한 주기가 시작될 때 이미 큐에 있던 태스크만 그 주기에 실행된다.
- 마이크로태스크 큐는 각 태스크가 끝나고 다른 JavaScript 코드가 실행되지 않을 때 처리된다. 한 주기 안에서 여러 번 처리될 수 있다.
- `queueMicrotask(callback)`의 콜백은 매개변수를 받지 않고 반환값도 없다. `Window`와 `Worker`에서 쓸 수 있다.
- `queueMicrotask` 콜백에서 던진 예외는 거부된 Promise가 아니라 일반 예외로 보고된다.

## 순서
```js
console.log("1 시작");
setTimeout(() => console.log("4 타임아웃"), 0);
queueMicrotask(() => console.log("3 마이크로태스크"));
console.log("2 끝");
```
1. 스크립트 자체가 태스크로 실행되며 "1 시작", "2 끝"을 찍는다.
2. 스크립트가 끝나 스택이 비면 마이크로태스크 큐를 비운다: "3 마이크로태스크".
3. 다음 주기에 타이머 태스크가 실행된다: "4 타임아웃".

이 순서인 이유는 마이크로태스크 처리가 "현재 태스크가 끝난 직후, 다음 태스크 전"에 묶여 있기 때문이다.

## 주의
- 마이크로태스크에서 `queueMicrotask`를 재귀로 부르면 다음 태스크로 영영 넘어가지 못할 수 있다.

## body-senior

## 설계 의도
마이크로태스크는 현재 작업이 끝난 직후, 다른 이벤트 처리나 타이머보다 먼저 실행할 짧은 작업을 위한 큐다. 태스크와 나눈 덕분에 Promise 콜백은 항상 같은 시점에 실행되고, 프레임워크는 같은 주기의 여러 변경을 모아 한 번에 처리할 수 있다.

## 쓰는 경우
- 실행 순서 맞추기: 캐시가 있으면 동기로, 없으면 `fetch` Promise로 처리하는 함수는 호출 조건에 따라 이벤트 순서가 달라진다. 동기 분기를 `queueMicrotask`로 감싸면 두 분기 모두 마이크로태스크에서 끝나 순서가 같아진다.
- 작업 모으기: 같은 주기에 여러 번 호출된 메시지를 배열에 쌓고, 첫 호출 때만 마이크로태스크를 예약해 한 번에 보낸다.

## 다른 선택지
- 빈 Promise를 만들어 `then`으로 흉내 내기: 동작은 비슷하지만 Promise 생성·정리 비용이 들고, 예외가 거부된 Promise로 감싸진다. `queueMicrotask`는 그 부담이 없다.
- `setTimeout`: 다음 태스크로 미뤄도 될 때 쓴다.

## 위험
대부분의 앱 코드는 마이크로태스크를 직접 다룰 일이 없고, 다른 방법이 없거나 라이브러리를 만들 때 쓰는 도구다. 마이크로태스크가 계속 마이크로태스크를 추가하면 큐가 비지 않아 이벤트 루프가 그 처리에서 벗어나지 못한다.

## example

```js
function log(msg) {
  console.log(msg);
}

// 같은 주기의 여러 호출을 마이크로태스크 하나로 모아 보낸다
const pending = [];
function sendMessage(message) {
  pending.push(message);
  if (pending.length === 1) {
    queueMicrotask(() => {
      const batch = JSON.stringify(pending.splice(0));
      log("6 보냄: " + batch);
    });
  }
}

function doWork() {
  queueMicrotask(() => log("5 doWork가 넣은 마이크로태스크"));
  log("2 doWork 실행");
}

log("1 주 프로그램 시작");
setTimeout(() => log("7 타임아웃 태스크"), 0);
Promise.resolve().then(() => log("4 Promise then"));
doWork();
sendMessage("a");
sendMessage("b"); // 이미 예약되어 있으니 배열에만 쌓인다
log("3 주 프로그램 끝");

// 출력 순서
// 1 주 프로그램 시작
// 2 doWork 실행
// 3 주 프로그램 끝
// 4 Promise then
// 5 doWork가 넣은 마이크로태스크
// 6 보냄: ["a","b"]
// 7 타임아웃 태스크
```
