---
name: REST API와 HTTP 메서드
category: web
difficulty: BEGINNER
reference: https://www.rfc-editor.org/rfc/rfc9110.html#section-9
ncs: 2001020212_23v6, 2001020218_23v6
---

## summary

REST API는 대상 자원(`target resource`)을 URI로 가리키고, 그 자원에 적용할 동작은 요청의 목적을 알리는 HTTP 메서드(`request method`)로 나타내는 설계 방식이다.

## body

## 핵심
- URI는 대상 자원을 가리키고, 그 자원에 적용할 동작(`action`)은 메서드가 정한다. `GET /api/posts/3`은 현재 표현 전송(`Transfer a current representation`), `DELETE /api/posts/3`은 현재 표현 제거(`Remove all current representations`), `POST /api/posts`는 새 자원 생성(`Creating a new resource`)이다.
- GET은 안전한(`safe`) 메서드라 클라이언트가 서버 상태 변경(`state change`)을 요청하지도 기대하지도 않는다.
- PUT은 전체 교체, PATCH는 일부 수정에 쓴다.
- 같은 요청을 여러 번 보내도 서버에 의도한 효과가 한 번과 같은 성질이 멱등(`idempotent`)이고, PUT·DELETE와 안전한 메서드(GET 등)가 여기에 해당하며 POST는 해당하지 않는다.

## 주의
`GET /api/deletePost?id=3`처럼 동사를 URL에 넣는 설계는 캐시·크롤러가 데이터를 지우는 사고로 이어질 수 있다.

## summary-beginner

HTTP 메서드는 도서관 창구에서 "빌려 주세요", "반납할게요", "새 책 등록해 주세요"처럼 요청의 종류를 말하는 동사예요. 주소(URL)는 어떤 책인지, 메서드는 무엇을 할지를 나타내요.

## summary-junior

RFC 9110은 GET(현재 표현 조회), POST(대상 자원이 처리할 정보 전달), PUT(대상 자원의 상태 생성·교체), DELETE 같은 표준 메서드의 의미를 정하고, PUT·DELETE와 안전한 메서드를 멱등으로 규정한다.

## summary-senior

HTTP의 표준 메서드는 자원별로 정의되지 않아(`not resource-specific`) 균일한 인터페이스로 가시성과 재사용(`visibility and reuse`)을 얻었다. 대신 그 의미를 지키는 책임은 자원을 만드는 서버 쪽에 있다.

## body-beginner

도서관 창구를 떠올려 보세요. 같은 책(자원)을 두고도 "보여 주세요", "이 내용으로 바꿔 주세요", "없애 주세요"처럼 하고 싶은 일이 다르죠. 웹에서는 책이 URL로, 하고 싶은 일이 HTTP 메서드로 표현돼요. 대부분의 웹 통신은 GET, 즉 "이 주소의 자원을 보여 주세요"라는 요청이에요.

안전한 메서드(`safe`)와 그렇지 않은 메서드를 나눠 두었기 때문에, 검색 엔진의 자동 수집 프로그램(`spiders`)도 해를 끼칠 걱정 없이 움직일 수 있어요. 예를 들어 GET은 "보기만 하는 요청"이라고 믿기 때문에 링크를 자동으로 따라가며 GET을 보내기도 해요.

## 용어
- 자원(resource): URL이 가리키는 대상이에요. 글 하나, 사용자 한 명 같은 것이요.
- 표현(representation): 자원의 지금 상태를 담아 주고받는 데이터예요. 자원 자체를 보내는 게 아니라 그 모습을 보내는 거예요.
- 멱등(idempotent): 같은 요청을 여러 번 보내도 서버에 의도한 효과(`intended effect`)가 한 번 보낸 것과 같은 성질이에요.

## 언제 보게 되나
AI가 만든 컨트롤러의 `@GetMapping`, `@PostMapping`을 볼 때, 그리고 API 명세서에서 "어떤 메서드로 부를지" 정할 때 만나요.

## body-junior

## 핵심
- GET: 대상 자원의 현재 표현을 달라는 요청이다. GET 요청 본문(`content`)에는 정해진 의미가 없어서, 클라이언트는 원 서버(`origin server`)가 미리 지원을 밝힌 경우가 아니면 본문을 보내지 않아야 한다.
- POST: 본문은 대상 자원이 처리할 정보다. 200 응답 본문은 처리 결과일 수도 있고 처리 뒤의 새 상태일 수도 있다.
- PUT: 본문의 표현대로 대상 자원의 상태를 만들거나 교체해 달라는 요청이다. 성공하면 이어지는 GET이 같은 표현을 돌려줄 것으로 기대할 수 있다.
- DELETE: 허용하는 자원이 비교적 적다. PUT으로 만들었거나 POST의 201 응답 `Location`으로 알려진 자원을 되돌리는 데 쓸 수 있다.

## 멱등과 안전
- 안전한 메서드(GET 등)와 PUT·DELETE는 멱등(`idempotent`)이다. 같은 요청을 여러 번 보내도 서버에 미치는 의도된 효과(`intended effect`)가 한 번과 같다.
- POST는 안전하지 않은 메서드라 캐시된 POST 응답으로 새 POST 요청을 대신하지 않는다.

## 주의
- `page?do=delete`처럼 URL 파라미터로 동작을 고르는 설계에서, 위험한 동작은 GET으로 실행되지 않게 막아야 한다. 링크 점검·미리 가져오기·검색 색인 같은 자동 GET이 데이터를 바꿔 버린다.
- 폼의 쿼리 필드처럼 사용자 입력으로 GET의 대상 URI(`target URI`)를 만들면 URI에 드러나면 안 될 민감한 정보가 들어갈 수 있다. 응답 캐시 이점이 없다면 GET 대신 POST(`POST method`)를 써서 그 정보를 URI가 아닌 요청 본문(`request content`)에 담을 수 있다.

## body-senior

RFC 9110의 핵심 선택은 표준 메서드를 자원별로 정의하지 않는 것이다(`not resource-specific`). 한 번 정한 메서드는 어떤 자원에 적용해도 같은 의미(`same semantics`)를 가져야 하고, 그런 균일한 인터페이스 덕에 네트워크 기반 시스템에서 가시성과 재사용(`visibility and reuse`)이 좋아진다. 자원 식별자가 어떤 구현에 대응하는지는 원 서버(`origin server`)만 알면 되지만, URI 파라미터로 동작을 고르게 만들었다면 그 동작을 메서드 의미와 맞출 책임(`responsibility`)은 자원 소유자에게 있다.

### 설계 선택지
- 전체 교체가 의도면 PUT이다. 다만 PUT 성공은 처리 시점에 의도가 이뤄졌다는 뜻일 뿐, 다른 클라이언트가 동시에 바꾸면 이어지는 GET에서 같은 상태를 본다는 보장은 없다.
- 데이터 처리 과정에 데이터 블록을 넘기거나(`data-handling process`) 아직 식별되지 않은 새 자원을 만드는 일(`Creating a new resource`)은 POST다. 응답에 영수증을 담고 `Content-Location`으로 그 영수증을 나중에 GET할 주소를 줄 수 있다.
- 상태를 바꾼 응답에 대상 URI와 같은 `Content-Location`을 넣으면 응답 본문이 새 표현이라는 뜻이라, 클라이언트가 GET을 다시 보내지 않고 로컬 사본을 갱신할 수 있다.

### 위험
- 잃어버린 갱신(lost update): 여러 클라이언트가 같은 자원을 동시에 PUT·DELETE하면 한쪽 작업이 덮인다. ETag가 있으면 `If-Match`, 없으면 `If-Unmodified-Since` 조건부 요청으로 막는다.
- GET 본문(`content`)은 요청 밀반입(`request smuggling`) 공격 가능성 때문에 일부 구현이 요청을 거부하고 연결을 닫을 수 있다. 원 서버도 요청 경로의 중간 장치를 모를 수 있으니 GET 본문을 받는 사적인 합의(`private agreements`)에 기대지 않아야 한다.
- 캐시 의미(`caching semantics`)는 GET·HEAD·POST에 정의되어 있지만 대부분의 캐시 구현(`cache implementations`)은 GET과 HEAD만 지원한다.

## example

```text
GET    /api/posts?page=1        목록
GET    /api/posts/42            상세
POST   /api/posts               생성 (201 + Location)
PATCH  /api/posts/42            일부 수정
DELETE /api/posts/42            삭제 (204)
POST   /api/posts/42/likes      하위 자원 생성 (좋아요)
```
