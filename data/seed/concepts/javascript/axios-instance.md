---
name: axios 인스턴스와 기본 설정 (axios.create)
category: javascript
difficulty: BEGINNER
reference: https://axios.rest/pages/advanced/create-an-instance
prereq: Fetch API, async/await와 Promise
---

## summary

`axios.create(설정)`은 기본 주소·시간 제한·헤더 같은 공통 설정을 담은 axios 인스턴스를 만든다. 인스턴스로 보낸 요청은 그 설정을 기본값으로 쓰고, 요청마다 넘긴 설정이 있으면 그 값이 우선한다.

## body

## 핵심
- 인스턴스는 `get`·`post`·`put`·`delete`처럼 기본 `axios`와 같은 메서드를 가진다. 다른 점은 만들 때 넘긴 설정이 모든 요청의 출발점이 된다는 것이다.
- 설정은 세 겹으로 합쳐진다. 라이브러리 기본값 위에 인스턴스 기본값이, 그 위에 요청 하나에 넘긴 설정이 덮인다. 아래 겹은 위 겹이 비워 둔 항목만 채운다.
- `baseURL`을 정해 두면 요청에는 `/concepts`처럼 경로만 적는다. 요청 주소가 `https://`로 시작하는 절대 주소이면 `baseURL`을 붙이지 않는다.
- 라이브러리 기본 `timeout`은 0(제한 없음)이다. 응답이 오지 않으면 끝없이 기다리므로 인스턴스에서 값을 정해 두는 편이 안전하다.
- 인스턴스마다 설정과 인터셉터가 따로 있다. 다른 서버를 부를 때는 인스턴스를 하나 더 만들면 서로 섞이지 않는다.

## 주의
- 만든 뒤 `인스턴스.defaults`를 고치면 그 뒤에 보내는 요청부터 바뀐다. 이미 보낸 요청에는 영향이 없다.
- 기본 `axios`의 `defaults`를 고치면 그 `axios`를 쓰는 모든 코드가 영향을 받는다. 공통 설정은 전역 대신 인스턴스에 둔다.

## summary-beginner

`axios.create`는 우리 서버로 보낼 봉투를 미리 인쇄해 두는 일이에요. 받는 주소와 답장을 기다릴 시간을 한 번 찍어 두면, 보낼 때마다 내용만 넣으면 돼요.

## summary-junior

`const http = axios.create({ baseURL, timeout, headers })`로 만든 인스턴스는 요청마다 라이브러리 기본값 → 인스턴스 기본값 → 요청 설정 순으로 합친 설정을 쓴다. 서비스마다 인스턴스를 나누면 주소·시간 제한·인터셉터가 서로 간섭하지 않는다.

## summary-senior

인스턴스는 HTTP 정책(주소, 시간 제한, 인증, 오류 변환)을 모아 두는 경계다. 화면 코드가 이 경계만 거치게 하면 정책을 한 곳에서 바꿀 수 있지만, 모듈 단위로 공유되는 상태라 기본값을 고치는 코드와 테스트 격리에 규칙이 필요하다.

## body-beginner

회사에서 거래처에 서류를 자주 보낸다고 해 볼게요. 매번 봉투에 회사 주소, 담당 부서, "3일 안에 답장 주세요"를 손으로 쓰면 번거롭고 가끔 빠뜨려요. 그래서 이런 내용이 미리 인쇄된 회사 봉투를 만들어 두죠. 보낼 때는 서류만 넣으면 돼요.

`axios.create`가 이 회사 봉투를 만드는 함수예요. 예제의 `http`는 "주소는 `/api`로 시작하고, 15초까지만 기다린다"가 인쇄된 봉투예요. 그래서 `http.get('/concepts')`라고만 써도 실제로는 `/api/concepts`로 가요.

봉투에 인쇄된 내용도 바꿔 쓸 수 있어요. 분석 요청처럼 오래 걸리는 일은 그 요청에만 `timeout: 60_000`을 넘기면 그 한 번만 60초를 기다려요. 인쇄된 기본값보다 그때 적은 값이 이겨요.

외부 이미지 서버처럼 다른 곳에 보낼 일이 생기면 그곳용 봉투를 하나 더 만들어요. 두 봉투는 서로의 인쇄 내용을 모르기 때문에 섞일 걱정이 없어요.

## 용어
- 인스턴스: 같은 틀로 만든 하나의 물건이에요. 여기서는 설정을 품은 axios 하나예요
- `baseURL`: 모든 요청 앞에 붙는 기본 주소예요
- `timeout`: 응답을 기다리는 최대 시간이에요. 밀리초(1000분의 1초) 단위예요
- 헤더: 요청에 붙는 꼬리표예요. 누가 보냈는지, 어떤 형식인지 같은 정보가 들어가요
- 기본값: 따로 적지 않으면 쓰이는 값이에요

## 언제 보게 되나
왜이코드 프론트엔드의 `src/api/http.js`를 열면 맨 위에 `axios.create({ baseURL: '/api', timeout: 15000 })`가 있어요. 화면과 스토어는 axios를 직접 부르지 않고 이 인스턴스를 쓰는 `src/api/<도메인>.js` 함수만 불러요.

## body-junior

## 순서 (예제 `demo`)
1. `echo`는 가짜 어댑터다. 네트워크 대신 axios가 최종으로 만든 주소·시간 제한·헤더를 응답 본문으로 돌려준다. `axios.getUri(config)`가 `baseURL`과 경로를 합친 주소를 계산한다.
2. `http`는 `baseURL: '/api'`, `timeout: 15_000`, 공통 헤더 `X-Client`를 가진 인스턴스다. `images`는 외부 이미지 서버용으로, 주소와 시간 제한이 다른 별도 인스턴스다.
3. `http.get('/concepts')`는 인스턴스 기본값만 써서 `/api/concepts`, 15000ms로 나간다.
4. 분석 요청은 세 번째 인자로 `timeout: 60_000`을 넘긴다. 요청 설정이 인스턴스 기본값을 덮으므로 이 요청만 60000ms다.
5. `http.defaults.headers.common.Authorization`을 정한 뒤의 `http` 요청에는 그 헤더가 붙고, `images` 요청에는 붙지 않는다.
6. 마지막 줄은 라이브러리 기본 `timeout`이 0이고, 인스턴스 값이 전역 `axios`에 번지지 않았음을 보여 준다.

## 핵심
- `create`에 넘기는 객체는 요청 설정과 같은 모양이다. `params`, `responseType`, `validateStatus`, `adapter`도 인스턴스 기본값으로 둘 수 있다.
- `headers`는 `common`(모든 메서드)과 `get`·`post` 같은 메서드별 칸으로 나뉜다. 인스턴스를 만들 때 넘긴 평범한 헤더 객체는 모든 요청에 붙는다.
- 인스턴스 자체도 함수다. `http(config)`처럼 설정 객체 하나로 요청을 보낼 수 있고, 재시도 코드에서 이 형태를 쓴다.

## 주의
- `baseURL`을 `/api/`처럼 슬래시로 끝내고 경로를 `/concepts`로 시작해도 axios가 겹친 슬래시를 하나로 정리한다. 하지만 경로를 `concepts`처럼 상대 경로로 적는 곳과 섞이면 읽기 어려우니 한 가지로 맞춘다.

## body-senior

## 설계 의도
fetch는 요청마다 모든 설정을 넘기는 함수 하나다. axios는 설정을 객체로 다루고 겹쳐 합치는 규칙을 정해 두었기 때문에, 공통값은 인스턴스에, 예외값은 요청에 적는 구조가 자연스럽게 나온다. 인스턴스가 인터셉터까지 따로 가지므로, 주소·시간 제한·인증·오류 변환이라는 정책 묶음을 서비스 단위로 나눌 수 있다. 왜이코드 FE가 "컴포넌트와 스토어는 axios를 직접 import하지 않는다"를 규칙(`frontend/CLAUDE.md`)으로 두고 `src/api/http.js` 하나만 거치게 한 것도 이 경계를 지키기 위해서다.

## 대가
- 인스턴스는 모듈 하나가 내보내는 공유 객체다. 어딘가에서 `defaults`를 바꾸면 그 뒤의 모든 요청이 영향을 받고, 누가 바꿨는지 추적하기 어렵다. 로그인 토큰을 `defaults.headers.common`에 써 두는 방식은 재발급·로그아웃 때 지우는 곳을 빠뜨리기 쉽다. 왜이코드는 토큰을 기본값에 쓰지 않고, 요청 인터셉터가 보낼 때마다 Pinia 스토어에서 읽는다.
- 테스트에서도 같은 인스턴스를 공유한다. 왜이코드 `http.spec.js`처럼 `http.defaults.adapter`를 가짜로 바꿔 네트워크 없이 설정을 확인할 수 있지만, 테스트끼리 바꾼 값이 남지 않게 매번 다시 정해야 한다.

## 다른 선택지
- 공통 함수로 fetch를 감싸는 방법: 의존성이 없고 번들이 작다. 대신 설정 병합, 시간 제한, 오류 변환을 직접 만들어야 한다 (`Fetch API` 카드의 `apiFetch`).
- 요청마다 전역 `axios`를 바로 쓰는 방법: 파일이 하나뿐인 작은 스크립트라면 충분하다. 화면이 여러 개가 되면 주소와 시간 제한이 흩어진다.

## 위험
자기 서버에 보낼 인증 헤더를 전역 `axios.defaults`에 넣으면, 같은 `axios`로 부르는 외부 서비스(이미지 서버, 다른 회사 API)에도 토큰이 실려 나간다. 토큰은 자기 서버용 인스턴스에만 붙이고, 외부 호출은 인증 설정이 없는 별도 인스턴스로 보낸다.

## example

```js
import axios from 'axios';

// 가짜 어댑터: 네트워크 대신 axios가 만든 최종 요청 정보를 그대로 돌려준다 (예제 확인용)
const echo = async (config) => ({
  data: {
    url: axios.getUri(config),
    timeout: config.timeout,
    client: config.headers['X-Client'] ?? null,
    auth: config.headers.Authorization ?? null,
  },
  status: 200,
  statusText: 'OK',
  headers: {},
  config,
});

// 왜이코드 API용 인스턴스: 공통 설정을 한 번만 적는다
const http = axios.create({
  baseURL: '/api',
  timeout: 15_000,
  headers: { 'X-Client': 'waycode-web' },
  adapter: echo,
});

// 다른 서비스(외부 이미지 서버)용 인스턴스는 따로 만든다
const images = axios.create({ baseURL: 'https://img.example.com', timeout: 5_000, adapter: echo });

async function demo() {
  const list = await http.get('/concepts');
  console.log(list.data); // { url: '/api/concepts', timeout: 15000, client: 'waycode-web', auth: null }

  // 이 요청만 시간 제한을 늘린다: 요청 설정이 인스턴스 기본값보다 우선한다
  const analysis = await http.post('/analyses', { repoUrl: 'https://github.com/me/todo' }, { timeout: 60_000 });
  console.log(analysis.data.timeout); // 60000

  // 만든 뒤 기본값을 바꾸면 그 뒤 요청부터 적용된다
  http.defaults.headers.common.Authorization = 'Bearer token-123';
  console.log((await http.get('/users/me')).data.auth); // Bearer token-123
  console.log((await images.get('/avatars/7.png')).data); // { url: 'https://img.example.com/avatars/7.png', timeout: 5000, client: null, auth: null }

  console.log(axios.defaults.timeout, http.defaults.timeout); // 0 15000
}

demo();
```
