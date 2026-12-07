---
name: axios 오류 처리 (error.response·isAxiosError)
category: javascript
difficulty: JUNIOR
reference: https://axios.rest/pages/advanced/error-handling
prereq: axios 요청 설정 (params·data·headers), HTTP 상태 코드 (2xx·4xx·5xx)
---

## summary

axios는 기본 설정에서 2xx 밖 상태 코드를 받으면 Promise를 거부한다. 거부된 오류가 `error.response`를 가졌는지(서버가 답함), `error.request`만 가졌는지(답이 없음), 취소인지를 나눠 보고 사용자에게 보일 문구를 정한다.

## body

## 핵심
- 성공·실패 판정은 `validateStatus`가 한다. 기본은 200~299만 성공이다. fetch는 404도 이행으로 돌려주지만 axios는 거부한다.
- `error.response`가 있으면 서버가 2xx 밖으로 답한 것이다. `status`, `data`(서버가 보낸 오류 본문), `headers`를 읽을 수 있다.
- `error.response`가 없고 `error.request`만 있으면 요청은 나갔지만 답을 받지 못했다. 서버 꺼짐, 네트워크 끊김, CORS 차단, 시간 초과가 여기에 든다.
- 둘 다 없으면 요청을 만드는 단계에서 실패한 것이다. 설정 오류나 인터셉터 안의 버그가 여기에 든다.
- `error.code`로 종류를 더 나눌 수 있다. `ERR_BAD_REQUEST`(대개 4xx), `ERR_BAD_RESPONSE`(대개 5xx), `ERR_NETWORK`, `ECONNABORTED`(시간 초과), `ERR_CANCELED`(취소)가 대표적이다.
- `axios.isAxiosError(e)`는 axios가 만든 오류인지, `axios.isCancel(e)`는 취소로 생긴 오류인지 알려 준다.

## 주의
- `catch`에는 axios 오류만 오지 않는다. `.then` 안에서 `undefined`의 속성을 읽는 실수도 같은 `catch`로 들어오므로 axios 오류가 아니면 다시 던진다.
- 오류 본문의 모양(`{ code, message }`)은 서버가 정한다. 5xx 본문은 JSON이 아닐 수 있으므로 `data?.message`처럼 없을 때를 대비한다.

## summary-beginner

axios는 서버가 "없어요(404)"라고 답해도 실패로 알려 줘요. 실패에는 세 종류가 있어요. 서버가 거절했는지, 서버에서 아무 답도 없었는지, 내가 중간에 취소했는지를 보고 화면에 보여 줄 말을 고르면 돼요.

## summary-junior

`catch (error)`에서 `axios.isCancel` → `axios.isAxiosError` → `error.response` 유무 순으로 나눈다. 응답이 있으면 서버의 `data.code`·`data.message`로, 없으면 `error.code`로 시간 초과와 연결 실패를 구분한다. axios 오류가 아니면 다시 던진다.

## summary-senior

axios는 상태 코드 해석을 라이브러리 기본 정책(`validateStatus`)으로 정해 두었다. 오류 분류와 문구 결정은 API 계층 한 곳에서 하고, 화면은 분류된 결과만 받게 해야 재시도·로그·문구 정책이 흩어지지 않는다.

## body-beginner

음식 배달을 시켰는데 안 왔다고 해 볼게요. 이유는 크게 셋이에요.

첫째, 가게가 "그 메뉴는 없어요"라고 전화를 줬어요. 가게와 연락은 됐고, 거절 이유도 들었어요. axios에서는 `error.response`가 있는 경우예요. 서버가 보낸 이유(`message`)를 그대로 보여 주면 돼요.

둘째, 가게에 전화가 아예 안 돼요. 문을 닫았거나 전화선이 끊겼을 수 있어요. `error.response`가 없는 경우예요. 이때는 "잠시 후 다시 시도해 주세요"처럼 일반적인 안내를 보여 줘요.

셋째, 내가 주문을 취소했어요. 이건 문제가 아니니 오류 창을 띄울 필요가 없어요. `axios.isCancel(error)`로 알아낼 수 있어요.

fetch를 배웠다면 한 가지가 달라요. fetch는 "그 메뉴 없어요"도 성공으로 넘겨서 직접 확인해야 했는데, axios는 이 경우를 바로 실패로 넘겨줘요.

## 용어
- 거부(reject): Promise가 실패로 끝나는 것이에요. `catch`로 받아요
- `error.response`: 서버가 보낸 답이에요. 상태 코드와 오류 내용이 들어 있어요
- 상태 코드: 결과를 나타내는 세 자리 숫자예요. 400번대는 요청 쪽 문제, 500번대는 서버 쪽 문제예요
- 시간 초과: 정해 둔 시간 안에 답이 오지 않은 것이에요
- 오류 코드: 왜이코드 서버가 보내는 `CONCEPT_404` 같은 이름표예요. 화면이 상황별로 다르게 반응할 때 써요

## 언제 보게 되나
왜이코드 FE의 `src/api/http.js` 아래쪽에 `errorMessage`·`errorCode` 함수가 있어요. `errorMessage`는 서버가 보낸 한국어 `message`가 있으면 그것을, 없으면(응답이 아예 없거나 본문에 `message`가 없을 때) "서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."를 돌려줘요. 대부분의 화면은 `catch`에서 이 함수로 문구를 정해요.

## body-junior

## 순서 (예제 `demo`)
1. `fakeServer`는 경로에 따라 네 가지 상황을 만든다. 404 JSON 본문, JSON이 아닌 500 본문, 응답 없는 연결 실패(`ERR_NETWORK`), 시간 초과(`ECONNABORTED`). 직접 만든 어댑터라 상태 판정은 `config.validateStatus`로 직접 하고, 실패면 `AxiosError`를 던진다.
2. `toUserMessage`는 먼저 `isCancel`로 취소를 걸러 `null`을 돌려준다. 다음으로 axios 오류가 아니면 다시 던진다.
3. `error.response`가 있으면 서버 본문의 `message`를 쓰고, 본문이 JSON이 아니면 상태 코드로 문구를 만든다.
4. 응답이 없으면 `error.code`로 시간 초과와 연결 실패를 나눈다.
5. `validateStatus`로 2xx와 404만 성공으로 본 요청은 404에도 이행된다. 이 요청은 `res.status`를 보고 "카드 없음"을 정상 흐름으로 처리한다.
6. 마지막 요청은 `.then` 안에서 일부러 버그를 낸다. `TypeError`는 axios 오류가 아니므로 `toUserMessage`가 다시 던진다.

## 핵심
- 오류 객체의 `config`로 실패한 요청의 메서드·주소를 알 수 있다. 로그를 남길 때 이 값과 `status`, `code`만 골라 적는다.
- 404를 "아직 없음"처럼 정상 결과로 쓰는 API는 요청 하나에만 `validateStatus`를 넓히는 편이 `catch`에서 상태를 거르는 것보다 읽기 쉽다.
- fetch 어댑터를 쓰면 시간 초과 코드가 `ETIMEDOUT`이다. 어댑터를 바꿀 계획이 있으면 두 코드를 함께 본다.

## 주의
- 상태 코드만으로 분기하지 않는다. 같은 400이라도 입력 오류와 중복 이름은 다르게 안내해야 하므로 서버가 보낸 오류 코드로 나눈다.

## body-senior

## 설계 의도
axios는 "2xx만 성공"이라는 판정을 라이브러리 기본값으로 두고, 응답·요청·설정이라는 세 단계 중 어디서 실패했는지를 오류 객체 모양으로 드러낸다. 그래서 호출한 쪽은 상태를 일일이 확인하지 않아도 실패가 `catch`로 모이고, 오류 객체 하나로 원인을 거슬러 갈 수 있다. 왜이코드는 여기에 서버 쪽 약속(모든 오류 본문에 `code`·`message`가 있고, 필드별 사유가 있으면 `details`도 온다)을 더해, 문구는 서버가 정하고 FE는 코드로 분기만 하게 했다.

## 대가
- 판정이 자동이라 "4xx는 예외 상황"이라는 가정이 코드 전체에 깔린다. 404·409를 정상 흐름으로 쓰는 API가 많으면 `try/catch`가 일반 분기 역할을 하게 되어 읽기 어려워진다. 이런 API는 `validateStatus`를 넓히거나 API 함수 안에서 결과 객체로 바꿔 돌려준다.
- 인터셉터를 쓰면 화면이 받는 오류가 이미 한 번 가공된 것일 수 있다. 재발급에 실패한 401, Blob 본문을 JSON으로 바꾼 오류처럼 원래 모양과 달라지므로, 오류 모양에 대한 약속을 `http.js` 한 곳에 문서로 남긴다.

## 다른 선택지
- 응답 인터셉터에서 모든 오류를 앱 전용 오류 클래스로 바꿔 던지는 방법: 화면은 axios를 몰라도 된다. 대신 `isCancel` 같은 axios 도구를 쓸 수 없으므로 취소 여부도 그 클래스에 담는다.
- 성공·실패를 반환값으로 돌려주는 방법(`{ ok, data, error }`): 예외 흐름이 없어 분기가 눈에 보인다. 모든 호출부에서 결과를 확인해야 하는 부담이 있다.

## 위험
오류 객체를 통째로 로그나 오류 수집 도구에 보내면 `error.config`의 헤더, 즉 `Authorization` 토큰이 함께 남는다. `error.toJSON()` 결과에도 요청 설정이 들어 있다. 로그에는 메서드·경로·상태·오류 코드만 골라 남기고, 서버 오류 본문을 화면에 그대로 띄울 때는 내부 정보(스택, SQL)가 섞이지 않도록 서버가 사용자용 `message`만 보내게 맞춘다.

## example

```js
import axios, { AxiosError } from 'axios';

// 가짜 서버: 경로별로 실패 상황을 만든다. 직접 만든 어댑터라 상태 판정은 validateStatus로 직접 한다
async function fakeServer(config) {
  const reply = (status, data) => {
    const response = { data, status, statusText: '', headers: {}, config };
    if (config.validateStatus(status)) return response;
    const code = status >= 500 ? AxiosError.ERR_BAD_RESPONSE : AxiosError.ERR_BAD_REQUEST;
    throw new AxiosError(`status ${status}`, code, config, {}, response);
  };
  if (config.url === '/concepts/999') return reply(404, { code: 'CONCEPT_404', message: '카드를 찾을 수 없습니다.' });
  if (config.url === '/analyses') return reply(500, '<html>Bad Gateway</html>');
  if (config.url === '/quizzes/today') throw new AxiosError('연결 실패', AxiosError.ERR_NETWORK, config, {});
  if (config.url === '/reviews/plan') throw new AxiosError('시간 초과', AxiosError.ECONNABORTED, config, {});
  return reply(200, { id: 1, name: '클로저' });
}
const http = axios.create({ baseURL: '/api', adapter: fakeServer });

// 화면에 보일 문구를 고른다. 취소는 null, axios 오류가 아니면 다시 던진다
const TIMEOUT_CODES = new Set(['ECONNABORTED', 'ETIMEDOUT']); // fetch 어댑터는 ETIMEDOUT
function toUserMessage(error) {
  if (axios.isCancel(error)) return null;
  if (!axios.isAxiosError(error)) throw error;
  if (error.response) {
    return error.response.data?.message ?? `서버 오류가 났습니다 (${error.response.status})`;
  }
  if (TIMEOUT_CODES.has(error.code)) return '응답이 늦습니다. 잠시 후 다시 시도해 주세요.';
  return '서버에 연결할 수 없습니다.';
}

async function show(promise) {
  try {
    console.log('성공', await promise);
  } catch (error) {
    console.log('실패', toUserMessage(error));
  }
}

async function demo() {
  await show(http.get('/concepts/999')); // 실패 카드를 찾을 수 없습니다.
  await show(http.post('/analyses', { repoUrl: 'https://github.com/me/todo' })); // 실패 서버 오류가 났습니다 (500)
  await show(http.get('/quizzes/today')); // 실패 서버에 연결할 수 없습니다.
  await show(http.get('/reviews/plan')); // 실패 응답이 늦습니다. 잠시 후 다시 시도해 주세요.

  // 404를 정상 흐름으로 쓰는 요청: 이 요청만 2xx와 404를 성공으로 본다
  const res = await http.get('/concepts/999', { validateStatus: (s) => (s >= 200 && s < 300) || s === 404 });
  console.log(res.status === 404 ? '카드 없음' : res.data.name); // 카드 없음

  // 코드 버그는 문구로 덮지 않는다
  await show(http.get('/concepts/1').then((r) => r.data.author.name)).catch((e) => console.log('버그', e.name)); // 버그 TypeError
}

demo();
```
