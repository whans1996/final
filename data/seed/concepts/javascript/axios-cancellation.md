---
name: axios 요청 취소 (AbortController·signal)
category: javascript
difficulty: SENIOR
reference: https://axios.rest/pages/advanced/cancellation
prereq: axios 오류 처리 (error.response·isAxiosError), 생명주기 훅 (onMounted·onUnmounted)
---

## summary

axios 요청은 `AbortController`의 `signal`을 설정에 넘기고 `abort()`를 불러 취소한다. 취소된 요청은 `CanceledError`(코드 `ERR_CANCELED`)로 거부되며, 검색어가 바뀌거나 화면을 떠날 때 이전 응답이 화면을 덮어쓰지 않게 하는 데 쓴다.

## body

## 핵심
- `const controller = new AbortController()`를 만들고 요청 설정에 `signal: controller.signal`을 넘긴다. `controller.abort()`를 부르면 진행 중인 요청이 끊기고 Promise가 거부된다.
- 취소로 생긴 오류는 `axios.isCancel(error)`가 참이다. 사용자가 바란 결과이므로 오류 문구를 띄우지 않고 조용히 넘긴다.
- 이미 끊긴 `signal`로 요청을 보내면 axios는 어댑터를 부르지 않고 바로 거부한다. 요청 인터셉터는 그 전에 실행된다.
- 컨트롤러 하나의 `signal`을 여러 요청에 넘기면 `abort()` 한 번으로 모두 끊긴다. 화면 하나가 띄운 요청을 화면을 떠날 때 한꺼번에 정리할 수 있다.
- 예전 방식인 `CancelToken`은 사용 중단(deprecated) 상태다. 새 코드는 `signal`을 쓴다.

## 주의
- 취소는 브라우저 쪽에서 응답을 버리는 일이다. 요청이 이미 서버에 닿았다면 서버는 처리를 계속하고, POST였다면 저장도 끝날 수 있다.
- `timeout` 설정으로 끊긴 요청은 취소가 아니라 시간 초과(`ECONNABORTED`, fetch 어댑터는 `ETIMEDOUT`)로 거부된다. 두 경우를 다르게 안내한다.

## summary-beginner

요청 취소는 식당에서 "아까 시킨 거 취소할게요"라고 말하는 거예요. 검색창에 글자를 빠르게 칠 때 앞에서 보낸 검색은 더 필요 없으니 취소하고, 마지막 검색 결과만 화면에 보여 줘요.

## summary-junior

요청마다 `AbortController`를 만들어 `signal`을 넘기고, 새 요청을 보내기 전이나 화면을 떠날 때 `abort()`를 부른다. 거부된 오류는 `axios.isCancel`로 걸러 무시한다. 이미 끊긴 `signal`이면 요청이 나가지 않는다.

## summary-senior

취소는 "이 응답은 더 이상 반영하지 않는다"를 표현하는 클라이언트 쪽 수단이다. 서버 처리를 되돌리지 않고 응답 도착과 경합할 수 있으므로, 취소와 함께 최신 요청 순번을 확인하고 변경 요청의 취소는 서버 멱등성과 함께 설계한다.

## body-beginner

검색창에 "axios"를 친다고 해 볼게요. 글자를 칠 때마다 검색을 보내면 "a", "ax", "axi", "axio", "axios" 다섯 번 요청이 나가요. 그런데 답장은 보낸 순서대로 오지 않을 수 있어요. "a" 결과가 제일 늦게 도착하면 화면에 "axios"가 아니라 "a" 결과가 남는 이상한 일이 생겨요.

그래서 새 글자를 칠 때마다 앞에서 보낸 검색은 취소해요. 식당에서 메뉴를 바꿀 때 "아까 주문은 취소해 주세요"라고 말하는 것과 같아요. 이때 쓰는 리모컨이 `AbortController`예요. 리모컨의 신호(`signal`)를 요청에 연결해 두고, 취소 버튼(`abort()`)을 누르면 그 요청이 멈춰요.

취소된 요청도 "실패"로 끝나긴 해요. 하지만 내가 원해서 멈춘 것이니 "오류가 났어요" 창을 띄우면 안 돼요. `axios.isCancel`로 취소인지 확인하고 조용히 넘어가요.

## 용어
- `AbortController`: 요청을 멈추는 리모컨이에요. 브라우저에 기본으로 들어 있어요
- `signal`: 리모컨과 요청을 잇는 연결선이에요. 요청 설정에 넘겨요
- `abort()`: 리모컨의 취소 버튼이에요
- 취소: 응답을 더 기다리지 않고 버리는 일이에요
- 경합: 여러 요청의 답이 순서가 뒤섞여 도착해서 엉뚱한 결과가 남는 상황이에요

## 언제 보게 되나
왜이코드 FE의 `src/api/concepts.js`에서 `fetchConcepts`가 `{ signal }`을 받아 axios에 넘겨요. 화면 쪽에서는 `src/composables/useLatestRequest.js`가 새 조회를 시작할 때 이전 요청을 `abort()`하고, 화면이 사라질 때 진행 중인 요청을 정리해요.

## body-junior

## 순서 (예제 `demo`)
1. `fakeServer`는 검색어가 짧을수록 늦게 답한다. 실제 어댑터처럼 `signal`의 `abort` 이벤트를 듣다가 끊기면 `CanceledError`로 거부한다.
2. `createLatestSearch`가 돌려준 `search`는 부를 때마다 이전 컨트롤러를 `abort()`하고 새 컨트롤러의 `signal`로 요청한다.
3. `a`·`ax`·`axi`를 10ms 간격으로 검색한다. 취소가 없으면 늦게 답하는 `a`가 마지막에 도착해 결과를 덮을 수 있다. 여기서는 `a`·`ax`가 끊겨 `취소됨`이 되고 `axi`만 남는다.
4. `search` 안에서 `axios.isCancel`로 취소를 걸러 오류로 올리지 않는다. 취소가 아닌 오류는 다시 던진다.
5. 마지막은 이미 끊긴 `signal`로 요청한 경우다. `ERR_CANCELED`로 바로 거부되고 서버 호출 수(`served`)는 늘지 않는다.

## 핵심
- `signal`은 요청 설정이므로 인터셉터의 재시도(`http(config)`)에도 그대로 실린다. 재발급을 기다리는 동안 사용자가 화면을 떠나 `abort()`했다면 재시도는 나가지 않고 취소로 끝난다.
- 컨트롤러는 한 번 끊으면 되돌릴 수 없다. 요청마다 새로 만든다.

## 주의
- Vue 컴포넌트에서 직접 쓸 때는 `onUnmounted`에서 `abort()`한다. 왜이코드는 이 정리를 `useLatestRequest`가 effect scope가 사라질 때 대신 한다.

## body-senior

## 설계 의도
axios는 자체 취소 방식(`CancelToken`)을 두었다가, 브라우저와 Node가 공통으로 제공하는 `AbortSignal`로 옮겨 왔다. 표준 신호를 받기 때문에 fetch, 이벤트 리스너, 다른 비동기 작업과 같은 컨트롤러로 함께 끊을 수 있다. 또 신호는 요청 설정의 한 항목일 뿐이라, 취소 시점은 axios가 아니라 화면 수명이나 입력 흐름을 아는 호출자가 정한다.

## 대가
- 경합이 남는다: 응답이 이미 도착해 Promise가 이행된 뒤에 `abort()`가 불리면 결과는 그대로 쓰인다. 왜이코드 `useLatestRequest`가 `abort()`와 함께 요청 순번(`isCurrent()`)을 확인하는 이유다. 취소는 네트워크를 아끼는 수단이고, 화면 반영 여부는 순번으로 판정한다.
- 서버 처리는 멈추지 않는다: LLM 분석처럼 서버에서 오래 걸리는 작업은 클라이언트가 끊어도 계속 돌고 비용이 든다. 정말 멈춰야 하는 작업이라면 별도의 취소 API를 두어야 한다.
- 시간 초과와 섞인다: `AbortSignal.timeout(ms)`로 만든 신호를 넘겨도 axios 1.x는 이를 `ERR_CANCELED`로 돌려준다. `isCancel`로 취소를 무시하는 코드가 있으면 시간 초과까지 조용히 사라지므로, 시간 제한은 axios `timeout` 설정으로 거는 편이 오류 분류가 분명하다.

## 다른 선택지
- 이전 응답을 무시만 하기(순번 확인만): 구현이 간단하지만 쓸모없는 응답을 끝까지 받는다. 큰 목록이나 느린 망에서는 취소를 함께 쓴다.
- 입력 디바운스: 글자마다 요청하지 않고 입력이 잠시 멈췄을 때만 보낸다. 요청 수 자체가 줄어 취소와 함께 쓰기 좋다.

## 위험
POST·DELETE 같은 변경 요청을 취소하면, 화면은 실패로 보이는데 서버에는 반영된 상태가 생길 수 있다. 사용자가 다시 누르면 같은 퀴즈 제출이나 결제가 두 번 처리된다. 변경 요청은 취소 대상에서 빼거나, 서버가 같은 요청을 한 번만 처리하도록 멱등 키나 중복 검사를 두고 취소 뒤 서버 상태를 다시 조회한다.

## example

```js
import axios from 'axios';

// 가짜 서버: 검색어가 짧을수록 늦게 답한다. 실제 어댑터처럼 signal이 끊기면 CanceledError로 거부한다
let served = 0;
function fakeServer(config) {
  served += 1;
  const { keyword } = config.params;
  return new Promise((resolve, reject) => {
    const onAbort = () => {
      clearTimeout(timer);
      reject(new axios.CanceledError(null, config));
    };
    const timer = setTimeout(() => {
      config.signal?.removeEventListener('abort', onAbort);
      resolve({ data: { keyword }, status: 200, statusText: 'OK', headers: {}, config });
    }, 80 - keyword.length * 20);
    config.signal?.addEventListener('abort', onAbort, { once: true });
  });
}
const http = axios.create({ baseURL: '/api', adapter: fakeServer });

// 최신 검색만 남긴다: 새 검색을 시작하면 이전 요청을 끊는다 (useLatestRequest와 같은 생각)
function createLatestSearch() {
  let controller = null;
  return async function search(keyword) {
    controller?.abort();
    controller = new AbortController();
    try {
      const res = await http.get('/concepts', { params: { keyword }, signal: controller.signal });
      return res.data.keyword;
    } catch (error) {
      if (axios.isCancel(error)) return `취소됨(${keyword})`;
      throw error;
    }
  };
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function demo() {
  const search = createLatestSearch();
  const pending = [];
  for (const keyword of ['a', 'ax', 'axi']) {
    pending.push(search(keyword)); // 사용자가 빠르게 입력한다
    await sleep(10);
  }
  console.log(await Promise.all(pending)); // [ '취소됨(a)', '취소됨(ax)', 'axi' ]

  // 이미 끊긴 signal로 보낸 요청은 어댑터까지 가지 않는다
  const before = served;
  const gone = new AbortController();
  gone.abort();
  const err = await http.get('/concepts', { params: { keyword: 'x' }, signal: gone.signal }).catch((e) => e);
  console.log(err.code, axios.isCancel(err), served - before); // ERR_CANCELED true 0
}

demo();
```
