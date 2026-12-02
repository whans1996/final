---
name: HTTP 캐싱 (Cache-Control·ETag)
category: cs
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Caching
ncs: 2001020232_23v5
---

## summary

HTTP 캐싱은 한 번 받은 응답을 저장해 두고 다시 요청할 때 재사용하는 방식이다. 서버는 `Cache-Control`로 얼마나 저장할지 정하고, `ETag`로 바뀌었는지 확인하게 해 전송량과 응답 시간을 줄인다.

## body

## 핵심
- 캐시는 한 사용자 전용인 **사설(private) 캐시**(브라우저)와 여러 사용자가 함께 쓰는 **공유(shared) 캐시**(프록시 등)로 나뉜다.
- `Cache-Control: max-age=<초>`는 응답이 유효(fresh)한 시간이다. `Expires`보다 우선한다. 유효 기간이 지나면 실효(stale) 상태가 된다.
- `no-cache`는 "저장하되 쓰기 전에 매번 서버에 재검증"이고, `no-store`는 "아무것도 저장하지 않음"이다. 이름이 비슷해도 뜻이 다르다.
- 재검증은 `ETag` 값을 `If-None-Match`로, `Last-Modified` 값을 `If-Modified-Since`로 보내 묻는다. 바뀌지 않았으면 서버는 본문 없이 `304 Not Modified`를 준다.
- 해시가 붙은 정적 파일(`index-3f9a1c.js`)은 내용이 바뀌면 이름도 바뀌므로 긴 `max-age`를 줘도 된다.

## 주의
- 로그인한 사용자별 API 응답에 `public`이나 긴 `max-age`를 주면 다른 사람에게 보이거나 바뀐 데이터가 늦게 반영될 수 있다. 사용자별 응답은 `private`, 민감한 응답은 `no-store`를 쓴다.
- 캐시 헤더를 아예 안 주면 브라우저가 `Last-Modified`를 보고 유효 기간을 추정(휴리스틱 캐싱)한다. 의도한 동작이 있다면 헤더를 명시한다.

## summary-beginner

HTTP 캐싱은 한 번 받은 파일을 브라우저가 서랍에 넣어 두고, 다음에 필요할 때 다시 받지 않고 꺼내 쓰는 거예요. 서버가 "얼마 동안 써도 돼요"라고 알려 줘요.

## summary-junior

서버는 `Cache-Control`(`max-age`·`no-cache`·`no-store`·`private`)로 저장 정책을 정하고, `ETag`·`Last-Modified`를 주어 클라이언트가 `If-None-Match`·`If-Modified-Since`로 재검증하면 `304`로 답한다.

## summary-senior

HTTP 캐싱은 응답의 신선도를 조금 포기하고 지연과 전송량을 줄이는 거래다. 정적 파일은 URL을 바꿔(revving) 오래 캐시하고, 자주 바뀌는 응답은 재검증으로 일관성을 지키는 식으로 자원마다 다르게 고른다.

## body-beginner

자주 가는 편의점을 떠올려 보세요. 매번 창고에서 물건을 가져오면 오래 걸리니까, 잘 팔리는 물건은 진열대에 미리 꺼내 둬요. 대신 유통기한이 지나면 새 물건인지 확인해야 하죠. HTTP 캐싱도 같아요. 브라우저가 받은 이미지·CSS·JS 파일을 저장해 두고, 유효 기간 동안은 서버에 묻지 않고 바로 써요.

유효 기간이 지나면 브라우저는 서버에 "이거 아직 같은 거죠?" 하고 물어봐요. 바뀌지 않았으면 서버는 파일을 다시 보내지 않고 "그대로 써도 돼요"라고만 답해서 시간을 아껴요.

## 용어
- **캐시**: 다시 쓰려고 저장해 둔 응답의 복사본이에요.
- **Cache-Control**: 서버가 응답에 붙이는 헤더로, 얼마나 오래 어떻게 저장할지 알려 줘요.
- **ETag**: 응답 내용마다 붙는 꼬리표 값이에요. 내용이 바뀌면 값도 바뀌어요.
- **304 Not Modified**: "바뀐 게 없으니 가진 걸 쓰세요"라는 응답이에요.

새로 배포했는데 화면이 그대로일 때, 개발자 도구 네트워크 탭에서 `304`나 `(disk cache)`를 볼 때 캐싱을 만나게 돼요.

## body-junior

## 순서
1. 첫 요청에 서버가 `200`과 함께 `Cache-Control: max-age=60`, `ETag: "v42"`를 준다. 브라우저가 응답을 저장한다.
2. 60초 안의 같은 요청은 서버에 가지 않고 캐시에서 바로 쓴다.
3. 60초가 지나 실효되면 응답을 지우지 않고, `If-None-Match: "v42"`를 붙여 서버에 재검증을 요청한다.
4. 서버의 현재 ETag가 같으면 본문 없는 `304`를 주고, 브라우저는 저장본을 다시 유효하게 쓴다. 다르면 새 `200` 응답을 받는다.

## 왜 이 순서인가
유효 기간 동안은 요청 자체를 없애 가장 빠르고, 기간이 지난 뒤에도 본문 전송을 건너뛸 수 있게 두 단계로 나눈다. `ETag`는 강한 검증자이고, `Last-Modified`는 1초 단위라 약한 검증자다.

## 주의
- `max-age`와 `Expires`가 함께 있으면 `max-age`가 이긴다.
- `Vary`에 적힌 요청 헤더(예: `Accept-Encoding`)가 다르면 저장된 응답을 쓰지 않는다. 너무 많은 헤더를 `Vary`에 넣으면 캐시 효율이 떨어진다.
- `must-revalidate`는 실효된 응답을 검증 없이 쓰지 못하게 한다.
- 정적 파일 이름에 버전·해시를 붙이면 그 파일을 가리키는 링크도 함께 바꿔야 한다. 보통 빌드 도구가 처리한다.

## body-senior

캐싱 정책의 핵심 결정은 "데이터가 바뀌었을 때 클라이언트가 얼마나 늦게 알아도 되는가"다. 재검증만 쓰면 항상 최신이지만 요청 왕복은 남고, 긴 `max-age`는 왕복을 없애지만 갱신을 늦춘다.

## 고르는 기준
- **바뀌면 URL이 바뀌는 자원**(해시가 붙은 JS·CSS·이미지): 파일 이름에 버전이나 해시를 넣는 revving을 쓰면 URL마다 내용이 고정되므로 아주 긴 만료를 줄 수 있다. 식별자는 충돌만 없으면 해시든 날짜든 된다.
- **같은 URL에서 내용이 바뀌는 자원**: `no-cache` + `ETag`로 저장은 하되 매번 재검증한다.
- **민감한 응답**: `no-store`로 어디에도 남기지 않는다.

## 위험
- 공유 캐시는 여러 사용자가 재사용한다. 사용자별 응답이 공유 캐시에 들어가지 않게 `private`를 명시한다. `public`은 원래 캐시하지 않을 응답(HTTP 인증이 붙은 응답 등)까지 캐시 가능하게 만든다.
- `Vary`를 `User-Agent`처럼 값이 다양한 헤더에 걸면 캐시가 사실상 쪼개진다. 값을 정규화하는 편이 낫다.
- 캐시 공간은 유한해서 저장본은 주기적으로 축출된다. 캐시를 저장소처럼 믿고 설계하지 않는다.

## example

```http
### 1) 해시가 붙은 정적 파일: 이름이 바뀌므로 아주 오래 캐시 (revving)
GET /assets/index-3f9a1c.js HTTP/1.1
Host: app.example.com

HTTP/1.1 200 OK
Content-Type: text/javascript
Cache-Control: public, max-age=31536000

### 2) 같은 URL로 내용이 바뀌는 HTML: 저장하되 매번 재검증
GET /index.html HTTP/1.1
Host: app.example.com

HTTP/1.1 200 OK
Content-Type: text/html; charset=UTF-8
Cache-Control: no-cache
ETag: "html-20261130"

### 3) 사용자별 API 응답: 브라우저(사설 캐시)에만, 짧게
GET /api/me/concepts HTTP/1.1
Host: api.example.com

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: private, max-age=60
ETag: "v42"

### 4) 실효 후 재검증: 바뀌지 않았으면 본문 없이 304
GET /api/me/concepts HTTP/1.1
Host: api.example.com
If-None-Match: "v42"

HTTP/1.1 304 Not Modified
ETag: "v42"

### 5) 민감한 응답(토큰 발급 등): 저장 금지
HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: no-store
```
