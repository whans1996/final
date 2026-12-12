---
name: axios 요청 설정 (params·data·headers)
category: javascript
difficulty: BEGINNER
reference: https://axios.rest/pages/advanced/request-config
prereq: axios 인스턴스와 기본 설정 (axios.create), URI 구조 (스킴·호스트·경로·쿼리)
---

## summary

axios 요청 설정은 요청 하나를 설명하는 객체다. 주소 뒤 쿼리 문자열은 `params`, 요청 본문은 `data`, 꼬리표는 `headers`에 적고, axios가 이를 실제 주소와 본문 형식으로 바꿔 보낸다.

## body

## 핵심
- 보통은 `http.get(url, 설정)`·`http.post(url, data, 설정)`처럼 메서드 이름 함수를 쓰고, 설정 객체에는 기본값과 달리 하고 싶은 항목만 적는다. 설정 객체 하나만 넘기는 `http(config)` 형태에서도 주소 말고는 다 비워 둘 수 있고, 메서드를 비우면 GET이 된다.
- `params`에 객체를 넘기면 axios가 `?keyword=axios&page=0` 같은 쿼리 문자열을 만들고 값을 인코딩한다. 값이 `undefined`나 `null`인 항목은 빠지고, 빈 문자열은 `keyword=`로 남는다.
- `data`는 본문이다. POST·PUT·PATCH·DELETE에 쓰고, 조회(GET)의 조건은 `params`로 보낸다.
- 평범한 객체를 `data`로 넘기면 JSON 문자열로 바꾸고 `Content-Type: application/json`을 붙인다. `FormData`를 넘길 때는 Content-Type을 직접 적지 않아야 경계값이 맞게 들어간다.
- `headers`에 적은 값은 인스턴스 기본 헤더 위에 덮인다. 같은 이름이면 요청에 적은 값이 쓰인다.
- 그 밖에 자주 손대는 항목은 `timeout`(대기 한도), `responseType`(본문을 `json`·`text`·`blob` 같은 형태 가운데 무엇으로 받을지), `signal`(취소)이다.

## 주의
- 응답 본문은 `res.data`에 이미 해석되어 들어 있다. fetch처럼 `json()`을 한 번 더 부르지 않는다.
- 경로에 이미 `?x=1`이 있어도 `params`는 `&`로 이어 붙는다. 한 요청에서 두 방식을 섞지 않는 편이 읽기 쉽다.

## summary-beginner

요청 설정은 택배 송장이에요. 받는 곳(주소), 찾을 조건(`params`), 상자 안 물건(`data`), 겉에 붙이는 꼬리표(`headers`)를 칸마다 적으면 axios가 알맞게 포장해서 보내 줘요.

## summary-junior

조회 조건은 `params` 객체로 넘기면 axios가 인코딩과 `undefined`·`null` 제거까지 해서 쿼리 문자열을 만든다. 본문은 `data`에 객체로 넘기면 JSON 변환과 Content-Type이 자동이다. 응답은 `res.data`로 바로 읽는다.

## summary-senior

요청 설정은 HTTP 요청을 데이터로 표현한 것이라 인스턴스 기본값과 합치고, 인터셉터가 고치고, 재시도 때 그대로 다시 보낼 수 있다. 대신 자동 변환 규칙(빈 문자열, 배열 쿼리 형식, Content-Type 추론)을 서버 기대와 맞춰 두어야 한다.

## body-beginner

온라인 쇼핑몰에서 "검색어: 노트, 색상: 파랑, 1쪽"으로 찾는 장면을 생각해 볼게요. 주소창을 보면 `?q=노트&color=blue&page=1`처럼 물음표 뒤에 조건이 줄줄이 붙어 있어요. 이 부분을 쿼리 문자열이라고 해요.

axios에서는 이 문자열을 직접 만들지 않아요. `params: { keyword: 'axios', page: 0 }`처럼 칸에 적기만 하면 axios가 물음표와 `&`를 붙이고, 한글이나 띄어쓰기도 주소에 쓸 수 있는 글자로 바꿔 줘요. 값이 비어 있는(`undefined`) 칸은 알아서 빼 줘요.

퀴즈 답을 제출할 때처럼 서버에 물건을 보내는 요청에는 상자가 필요해요. 그 상자가 `data`예요. `{ choice: 2 }`를 넣으면 axios가 서버가 읽을 수 있는 JSON 글자로 포장하고 "안에 JSON이 들었어요"라는 꼬리표도 붙여요.

`headers`는 송장 옆에 붙이는 꼬리표예요. "한국어로 답해 주세요" 같은 부탁을 여기에 적어요.

## 용어
- 쿼리 문자열: 주소 뒤 `?`부터 이어지는 조건 목록이에요
- 인코딩: 한글·공백처럼 주소에 그대로 못 쓰는 글자를 `%EC...` 같은 모양으로 바꾸는 일이에요
- 본문: 요청이나 응답에 실려 가는 실제 내용이에요
- `Content-Type`: 본문이 어떤 형식인지 알려 주는 헤더예요
- GET·POST: GET은 가져오기, POST는 새로 보내기에 쓰는 요청 방법이에요

## 언제 보게 되나
왜이코드 FE의 `src/api/concepts.js`에서 카드 목록을 부를 때 `http.get('/concepts', { params, signal })`을 볼 수 있어요. 여기서는 빈 문자열이 쿼리에 남지 않게 미리 걸러 낸 뒤 `params`로 넘겨요.

## body-junior

## 순서 (예제 `demo`)
1. `echo` 어댑터는 네트워크 대신 메서드, 최종 주소(`axios.getUri`), Content-Type, 본문을 응답으로 돌려준다.
2. `fetchConcepts`는 조건 객체를 그대로 `params`에 넘긴다. 결과 주소에서 `category: undefined`는 빠지고 `keyword: ''`는 `keyword=`로 남는다.
3. `fetchConceptsClean`은 빈 문자열까지 걸러 넘긴다. 왜이코드 `fetchConcepts`가 하는 방식이다. 서버가 빈 문자열을 "조건 없음"으로 보지 않을 때 필요하다.
4. `fetchByIds`는 배열을 넘긴다. 기본 형식은 `ids[]=3&ids[]=7`(대괄호는 `%5B%5D`로 인코딩되어 나간다)인데, `paramsSerializer: { indexes: null }`을 주면 `ids=3&ids=7`이 된다. Spring의 `@RequestParam List<Long> ids`는 뒤쪽 형식으로 받는다.
5. `submitQuiz`는 객체를 `data`로 넘긴다. 본문은 JSON 문자열이 되고 Content-Type이 `application/json`으로 정해진다. 요청에만 적은 `Accept-Language` 헤더도 함께 나간다.

## 핵심
- 메서드 함수의 인자 순서는 `get(url, 설정)`·`delete(url, 설정)`과 `post(url, data, 설정)`·`put`·`patch`로 나뉜다. DELETE에 본문이 필요하면 설정 객체 안의 `data`로 넣는다.
- 같은 일을 fetch로 하면 `URLSearchParams`로 쿼리를 만들고 `JSON.stringify`와 헤더를 직접 적어야 한다. axios는 이 변환을 설정 객체 규칙으로 대신한다.
- `validateStatus`도 요청 설정이다. 기본은 200~299만 성공으로 보고 나머지는 거부한다.

## 주의
- 쿼리에 이미 인코딩한 문자열을 `params` 값으로 넣으면 `%`가 다시 인코딩된다. 원래 값을 그대로 넘긴다.

## body-senior

## 설계 의도
axios는 요청을 함수 인자 목록이 아니라 설정 객체 하나로 본다. 객체이기 때문에 인스턴스 기본값과 겹쳐 합칠 수 있고, 인터셉터가 받아서 헤더를 고친 뒤 넘길 수 있고, 401 뒤 재시도처럼 같은 요청을 다시 보낼 때 그대로 재사용할 수 있다. 왜이코드 `http.js`의 재발급 코드가 실패한 요청의 `config`에 새 토큰과 재시도 표시(`retried`)만 더해 `http(config)`로 다시 보내는 것이 이 구조 덕분이다.

## 대가
- 자동 변환은 편하지만 규칙을 알아야 한다. 빈 문자열은 남고, 배열은 대괄호 형식이 기본이고, 본문 종류에 따라 Content-Type이 달라진다. 서버(Spring)의 바인딩 규칙과 어긋나면 400이나 "조건이 무시됨" 같은 조용한 버그가 된다. 이런 규칙은 화면마다 다루지 말고 `src/api/<도메인>.js` 함수 안에서 정리한다.
- 설정 객체가 넓어서 아무 곳에서나 아무 항목을 바꿀 수 있다. 시간 제한이나 응답 형식처럼 정책에 가까운 값은 인스턴스나 API 함수에서만 정하고, 화면 코드는 조건 값만 넘기게 한다.

## 다른 선택지
- fetch와 `URLSearchParams`: 변환이 모두 눈에 보여 규칙을 착각할 일이 적다. 대신 같은 코드를 요청마다 반복한다.
- 쿼리 생성 라이브러리(`qs` 등)를 `paramsSerializer`에 연결하는 방법: 중첩 객체를 쿼리로 보내야 할 때 쓴다. 왜이코드처럼 평평한 조건만 보낸다면 필요 없다.

## 위험
토큰이나 비밀 링크 값을 `params`에 넣으면 주소에 남아 브라우저 기록, 서버 접근 로그, 공유된 링크로 새어 나간다. 이런 값은 헤더로 보낸다. 왜이코드가 비밀 링크 토큰을 주소 대신 요청 헤더로 붙이는 이유다.

## example

```js
import axios from 'axios';

// 가짜 어댑터: 실제로 보낼 요청 모양을 그대로 돌려준다 (예제 확인용)
const echo = async (config) => ({
  data: {
    method: config.method,
    url: axios.getUri(config),
    type: config.headers['Content-Type'] ?? null,
    lang: config.headers['Accept-Language'] ?? null,
    body: config.data ?? null,
  },
  status: 200,
  statusText: 'OK',
  headers: {},
  config,
});
const http = axios.create({ baseURL: '/api', adapter: echo });

// 조건 객체를 그대로 넘긴다: undefined는 빠지고 빈 문자열은 남는다
const fetchConcepts = (query) => http.get('/concepts', { params: query }).then((res) => res.data);

// 빈 값을 미리 거른다 (왜이코드 src/api/concepts.js 방식)
const fetchConceptsClean = (query) =>
  fetchConcepts(Object.fromEntries(Object.entries(query).filter(([, v]) => v !== '' && v != null)));

// 배열 쿼리: Spring이 받는 ids=3&ids=7 형식으로 보낸다
const fetchByIds = (ids) =>
  http.get('/concepts', { params: { ids }, paramsSerializer: { indexes: null } }).then((res) => res.data);

// 본문은 data: 객체를 넘기면 JSON으로 바뀐다
const submitQuiz = (quizId, choice) =>
  http
    .post(`/quizzes/${quizId}/attempts`, { choice }, { headers: { 'Accept-Language': 'ko' } })
    .then((res) => res.data);

async function demo() {
  const query = { keyword: '', category: undefined, difficulty: 'JUNIOR', page: 0 };
  console.log((await fetchConcepts(query)).url); // /api/concepts?keyword=&difficulty=JUNIOR&page=0
  console.log((await fetchConceptsClean(query)).url); // /api/concepts?difficulty=JUNIOR&page=0
  console.log((await fetchByIds([3, 7])).url); // /api/concepts?ids=3&ids=7
  console.log(await submitQuiz(12, 2));
  // { method: 'post', url: '/api/quizzes/12/attempts', type: 'application/json', lang: 'ko', body: '{"choice":2}' }
}

demo();
```
