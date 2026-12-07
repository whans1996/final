---
name: HTTP 캐싱 (Cache-Control·ETag)
category: cs
difficulty: JUNIOR
reference: https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Caching
ncs: 2001020232_23v5
prereq: HTTP 메시지 구조 (요청 줄·헤더·본문), HTTP 상태 코드 (2xx·4xx·5xx)
---

## summary

HTTP 캐싱은 받은 응답의 복사본을 두고 같은 요청에 다시 쓰는 방식이다. 서버는 응답 헤더 `Cache-Control`로 보관 규칙을 알리고, `ETag` 같은 검증 값으로 "아직 같은 내용인지"를 싸게 확인하게 해 왕복과 전송량을 줄인다.

## body

## 핵심
- 복사본이 쓸 수 있는 상태(신선)인 동안에는 서버에 묻지 않고 쓴다. 신선한 기간은 `Cache-Control: max-age=<초>`로 주며, 함께 온 `Expires`보다 우선한다.
- 기간이 지난(낡은) 복사본은 바로 버리지 않는다. 검증 값을 실어 서버에 확인하고, 그대로라면 서버가 본문 없는 `304 Not Modified`로 답해 복사본을 다시 쓰게 한다.
- 검증 값은 두 가지다. 응답의 `ETag`를 요청의 `If-None-Match`로, `Last-Modified`를 `If-Modified-Since`로 돌려보낸다.
- 보관 장소는 그 사용자의 브라우저(사설 캐시)일 수도, 여러 사용자가 거치는 프록시·CDN(공유 캐시)일 수도 있다.

## 주의
- `no-cache`는 저장 금지가 아니다. 저장은 하되 쓸 때마다 서버 확인을 거치라는 뜻이고, 아예 남기지 말라는 지시는 `no-store`다.
- 응답에 캐시 헤더가 없어도 브라우저는 `Last-Modified`를 근거로 신선한 기간을 스스로 추정할 수 있다. 원하는 동작이 있다면 헤더로 분명히 적어 두기를 권한다.

## summary-beginner

캐싱은 한 번 받은 파일을 브라우저가 보관함에 넣어 두었다가 다시 꺼내 쓰는 거예요. 서버는 "며칠 써도 된다", "쓸 때마다 물어봐라" 같은 보관 규칙을 함께 보내 줘요.

## summary-junior

`max-age` 동안은 캐시에서 바로 쓰고, 지나면 `If-None-Match`(또는 `If-Modified-Since`)로 재검증해 `304`면 복사본을 다시 쓴다. 저장 범위는 `private`·`public`, 저장 여부는 `no-store`로 정한다.

## summary-senior

캐시 정책은 응답마다 "변경을 얼마나 늦게 알아도 되는가"를 정하는 일이다. 내용이 바뀌면 주소도 바뀌는 자원은 길게, 같은 주소에서 내용이 바뀌는 자원은 재검증으로, 민감한 응답은 저장 금지로 나눠 고른다.

## body-beginner

도서관 책을 빌려 집 책장에 꽂아 둔다고 생각해 보세요. 반납일 전까지는 도서관에 가지 않고 집에서 바로 펴 봐요. 반납일이 지나면 도서관에 전화해서 "개정판 나왔나요?" 하고 물어요. 안 나왔다면 "계속 보셔도 돼요"라는 말만 들으면 되니, 책을 다시 들고 올 필요가 없어요.

브라우저도 같아요. 바이브노트 화면의 CSS·JS·이미지를 한 번 받으면 보관해 두고, 기간이 남아 있으면 그대로 써요. 기간이 지나면 서버에 짧게 확인만 하고, 바뀐 게 없으면 파일 전체를 다시 받지 않아요.

## 용어
- **캐시**: 다시 쓰려고 보관해 둔 응답 복사본이에요.
- **헤더**: 요청과 응답에 붙는 설명 줄이에요. 본문 앞에 와요.
- **Cache-Control**: 응답을 얼마나, 어디에 보관할지 알려 주는 헤더예요.
- **ETag**: 응답 내용에 붙는 버전 표시예요. 내용이 바뀌면 값도 달라져요.
- **304**: "바뀐 것 없으니 가지고 있는 걸 쓰세요"라는 짧은 응답 코드예요.

## body-junior

## 순서
1. 첫 요청에 서버가 `200` 본문과 함께 `Cache-Control: private, max-age=30`, `ETag: "rv-7"`을 보낸다. 브라우저가 저장한다.
2. 30초 안에 같은 요청이 오면 네트워크를 쓰지 않고 저장본으로 답한다.
3. 30초가 지나면 같은 요청에 `If-None-Match: "rv-7"`을 붙여 보낸다.
4. 서버의 현재 값도 `"rv-7"`이면 `304`를 돌려주고, 브라우저는 저장본의 신선한 기간을 새로 시작한다. 값이 다르면 새 `200` 본문이 온다.

## 왜 두 단계인가
신선한 기간에는 요청 자체가 없어 가장 빠르고, 기간이 지난 뒤에도 본문을 다시 받는 대신 짧은 확인으로 끝낼 수 있다. 두 검증 값 중 `ETag`는 내용 단위로 비교하고, `Last-Modified`는 초 단위 시각이라 1초 안의 여러 변경을 구분하지 못한다.

## 주의
- `Vary` 헤더에 적힌 요청 헤더 값이 다르면 다른 응답으로 취급해 따로 저장한다. 값이 다양한 헤더를 넣으면 저장본이 잘게 나뉜다.
- `must-revalidate`가 붙으면 낡은 복사본을 확인 없이 쓰지 못한다.
- 빌드가 파일 이름에 해시를 붙이면 `index.html` 속 링크도 새 이름으로 바뀌어야 한다. 그래서 `index.html` 자체는 오래 캐시하지 않는다.

## body-senior

## 설계 의도
HTTP 캐시는 정확성과 속도 사이의 손잡이를 응답마다 서버가 쥐게 한다. 클라이언트 코드를 고치지 않고 헤더만으로 정책을 바꿀 수 있다는 점이 장점이고, 그만큼 헤더 실수가 곧 데이터 노출이나 늦은 반영으로 이어진다.

## 고르는 기준
- 주소에 내용 해시를 넣은 정적 파일: 주소가 같으면 내용도 같으므로 1년 같은 긴 `max-age`를 줄 수 있다. 배포는 새 주소를 가리키는 HTML만 바꾸면 끝난다.
- 같은 주소에서 내용이 바뀌는 HTML·API: `no-cache`와 `ETag`로 저장은 하되 매번 확인한다. 왕복은 남지만 본문 전송은 줄일 수 있다.
- 로그인 사용자 전용 응답: `private`로 공유 캐시를 막는다. 토큰·개인정보가 담긴 응답은 `no-store`.

## 위험
- 사용자별 응답에 `public`을 붙이거나 범위를 빠뜨리면, 중간 공유 캐시가 한 사람의 응답을 다른 사람에게 돌려줄 위험이 생긴다.
- 캐시 저장본은 공간이 차면 밀려날 수 있다. 캐시를 오프라인 저장소처럼 믿는 설계는 피하는 편이 좋다.

## example

```http
### 1) 빌드 해시가 붙은 JS: 주소가 바뀌면 새 파일이므로 길게 보관
GET /assets/review-plan-8c21d0.js HTTP/1.1
Host: vibenote.example

HTTP/1.1 200 OK
Content-Type: text/javascript
Cache-Control: public, max-age=31536000, immutable

### 2) 앱 진입 HTML: 저장하되 매번 확인
GET / HTTP/1.1
Host: vibenote.example

HTTP/1.1 200 OK
Content-Type: text/html; charset=UTF-8
Cache-Control: no-cache
ETag: "build-1206"

### 3) 오늘 복습 계획 API(정책 예시): 이 사용자 브라우저에만 30초
###    스프링 시큐리티는 따로 정하지 않으면 API 응답에 no-store 계열 헤더를 붙이므로, 이렇게 하려면 직접 설정한다
GET /api/review-plans/today HTTP/1.1
Host: vibenote.example
Authorization: Bearer <Access JWT>

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: private, max-age=30
ETag: "rv-7"

### 4) 30초 뒤: 검증 값만 보내 확인, 변화 없으면 본문 없이 304
GET /api/review-plans/today HTTP/1.1
Host: vibenote.example
Authorization: Bearer <Access JWT>
If-None-Match: "rv-7"

HTTP/1.1 304 Not Modified
ETag: "rv-7"

### 5) 로그인 응답(토큰 포함): 어디에도 남기지 않음
POST /api/auth/login HTTP/1.1
Host: vibenote.example

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: no-store
```
