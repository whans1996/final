---
name: 쿠키와 세션
category: web
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Cookies
prereq: HTTP 메시지 구조 (요청 줄·헤더·본문)
ncs: 2001020212_23v6, 2001020611_25v6
---

## summary

HTTP 요청은 서로를 기억하지 못한다. 쿠키는 서버가 브라우저에 맡겨 두고 다음 요청마다 돌려받는 작은 값이고, 세션은 사용자 상태를 서버에 두고 그 열쇠(세션 ID)만 쿠키로 오가게 하는 방식이다.

## body

## 핵심
- 서버가 응답 헤더 `Set-Cookie`로 값을 주면 브라우저가 저장하고, 조건이 맞는 다음 요청에 `Cookie` 헤더로 실어 보낸다. 클라이언트 코드가 따로 할 일은 없다.
- 세션 방식에서는 로그인 정보·장바구니 같은 상태가 서버 저장소에 있고, 쿠키에는 그 상태를 찾는 무작위 ID만 담긴다. 그래서 서버가 세션을 지우면 쿠키가 남아 있어도 로그인은 끝난다.
- 쿠키 속성으로 수명(`Max-Age`·`Expires`), 보낼 범위(`Domain`·`Path`), 안전 장치(`Secure`·`HttpOnly`·`SameSite`)를 정한다.

## 주의
- 쿠키는 매 요청에 실려 가므로 크게 만들수록 모든 요청이 무거워진다. 화면 설정처럼 브라우저 안에서만 쓰는 값은 Web Storage나 IndexedDB가 맞다.
- 비밀번호나 개인정보를 쿠키 값에 직접 넣지 않는다. 사용자가 볼 수 있고 바꿀 수도 있는 값이다.
- 쿠키로 로그인을 유지하면 브라우저가 다른 사이트에서 시작된 요청에도 쿠키를 붙일 수 있어 CSRF 대책이 함께 필요하다.

## summary-beginner

쿠키는 서버가 브라우저에게 맡긴 번호표예요. 브라우저가 요청할 때마다 번호표를 같이 내밀면, 서버는 "아까 로그인한 그 사람이구나" 하고 알아봐요. 진짜 정보는 서버가 따로 보관해요.

## summary-junior

로그인 성공 응답의 `Set-Cookie`로 세션 ID를 내려주면 브라우저가 이후 요청의 `Cookie`에 자동으로 붙인다. 세션 ID 쿠키에는 `HttpOnly`·`Secure`·`SameSite`를 함께 둔다.

## summary-senior

쿠키는 브라우저가 알아서 보낸다는 편리함 때문에 공격자가 꾸민 요청에도 실린다. 세션 ID를 쿠키로 다루는 설계는 XSS로 값이 새는 길과 CSRF로 대신 쓰이는 길을 둘 다 막아야 완성된다.

## body-beginner

목욕탕에 들어가면 신발장 열쇠를 받죠. 신발은 신발장(서버)에 있고, 손목에는 열쇠 번호(쿠키)만 차고 다녀요. 나갈 때 번호만 보여 주면 내 신발을 찾아 줘요.

웹도 비슷해요. HTTP는 요청 하나하나를 따로 처리해서, 방금 로그인한 사람이 다음 요청을 보내도 누군지 몰라요. 그래서 세션 방식을 쓰는 쇼핑몰 서버는 로그인에 성공하면 "이 번호를 갖고 다니세요"라며 쿠키를 건네요. 그 뒤로 브라우저는 장바구니나 주문 내역을 불러올 때마다 번호를 함께 보내고, 서버는 번호로 보관해 둔 회원 정보를 찾아요.

왜이코드는 조금 달라요. 서버에 세션을 두지 않고, 로그인 증명(토큰)은 화면 메모리에 들고 다니며, 그 증명을 다시 받는 데 쓰는 열쇠 하나만 쿠키로 둬요.

## 용어
- **쿠키**: 서버가 브라우저에 저장해 달라고 보내는 작은 이름=값 쌍이에요.
- **세션**: 서버가 로그인한 사용자의 상태를 기억해 두는 공간이에요. 세션 ID는 그 공간을 찾는 번호예요.
- **헤더**: 요청·응답 앞에 붙는 설명 줄이에요. `Set-Cookie`, `Cookie`가 헤더 이름이에요.
- **HttpOnly**: 이 쿠키는 자바스크립트가 읽지 못하게 하라는 표시예요.
- **Secure**: HTTPS로 암호화된 연결에서만 보내라는 표시예요.

## body-junior

## 순서
1. 로그인 성공 응답에 `Set-Cookie`가 하나 이상 온다. 한 헤더에 쿠키 하나씩이다.
2. 브라우저는 이름·값과 속성을 함께 저장한다.
3. 이후 요청의 주소가 `Domain`·`Path`에 맞고, 만료되지 않았고, `Secure`·`SameSite` 조건도 통과하면, 해당 쿠키들을 세미콜론으로 이어 `Cookie` 헤더 하나로 보낸다.
4. 서버는 쿠키의 세션 ID로 저장소에서 사용자를 찾는다.

## 속성
- 수명: `Max-Age`(초)나 `Expires`(날짜)가 없으면 세션 쿠키가 되어 브라우저 세션이 끝날 때 지워진다. 둘 다 있으면 `Max-Age`가 우선한다.
- `Domain`: 빼면 쿠키를 만든 호스트에만 보낸다. 적으면 그 도메인의 서브도메인에도 보낸다.
- `Path`: 그 경로와 하위 경로 요청에 보낸다. `Path=/api`면 `/api/quizzes`에도 간다.
- `SameSite`: 다른 사이트에서 시작된 요청에 보낼지 정한다. `Strict`는 보내지 않고, `Lax`는 다른 사이트의 링크를 눌러 페이지 자체가 바뀌는 GET 이동에만 보내며, `None`은 항상 보내되 `Secure`가 있어야 한다.

## 주의
- 쿠키를 지우려면 같은 이름·`Path`·`Domain`으로 `Max-Age=0`을 내려준다. 이름이 같아도 `Path`나 `Domain`이 다르면 다른 쿠키로 취급되어 지워지지 않는다.
- FE와 API의 출처가 다르면 요청에 자격 증명을 포함하는 옵션(`credentials`)과 서버의 CORS 허용 설정이 모두 있어야 쿠키가 오간다.

## body-senior

## 설계 의도
쿠키는 클라이언트 코드 없이 상태를 이어 주려고 만든 장치라, "누가 시작한 요청이든 조건만 맞으면 보낸다"가 기본값이다. 이 성질이 세션 유지를 쉽게 만들지만 공격 표면도 만든다.

## 위험과 대응
- 탈취: 스크립트가 읽을 수 있는 세션 쿠키는 XSS 한 번으로 밖으로 보내진다. 세션 ID 쿠키에는 `HttpOnly`를 두고, 평문 구간에서 엿보이지 않게 `Secure`를 둔다.
- 대신 쓰기(CSRF): 다른 사이트의 폼이나 이미지 요청에도 쿠키가 붙을 수 있다. `SameSite`를 기본으로 두고, 상태를 바꾸는 요청에는 CSRF 토큰 같은 추가 확인을 겹친다.
- 하위 도메인 덮어쓰기: 같은 상위 도메인을 쓰는 다른 서브도메인이 같은 이름의 쿠키를 심을 수 있다. 이름 앞에 `__Host-`를 붙이면 `Secure`, `Path=/`, `Domain` 없음 조건을 만족해야만 저장되어 이런 덮어쓰기를 막는다.

## 다른 선택지
세션 대신 서명된 토큰에 사용자 정보를 담으면 서버 저장소 조회가 사라지지만, 발급한 토큰을 중간에 무효화하기 어려워진다. 즉시 로그아웃·강제 만료가 중요하면 서버 세션 쪽이 다루기 쉽다. 왜이코드는 그 중간을 택했다. 수명이 짧은 Access JWT는 FE 메모리에만 두고 `Authorization` 헤더로 보내며, 재발급용 Refresh 토큰만 `HttpOnly`·`SameSite=Strict`·`Path=/api/auth` 쿠키로 두어 다른 API 요청에는 실리지 않게 했다. 추적 목적의 쿠키는 지역에 따라 저장 전 사용자 동의를 받아야 할 수 있다.

## diagram
flowchart LR
subgraph 세션 방식
A[브라우저] -->|세션 ID 쿠키| B[서버]
B --> C[(세션 저장소)]
end
subgraph 토큰 방식
D[브라우저] -->|토큰 헤더| E[서버]
E --> F[서명만 검증]
end

## practice
- 로그인 후 상태를 서버 메모리에 두면 서버를 늘릴 때 세션 공유 문제가 생긴다. 그래서 토큰이나 공용 저장소를 고민한다.
- 쿠키에는 `HttpOnly`·`Secure`·`SameSite`를 붙여 탈취와 위조를 줄인다.
- 세션 방식은 서버에서 바로 로그아웃시킬 수 있고, 토큰 방식은 만료 전까지 막기 어렵다. 이 차이로 방식을 고른다.
- 쿠키 값에 비밀번호 같은 민감 정보를 직접 넣지 않는다.

## interview
- **Q. 쿠키와 세션의 차이는?**
  - 쿠키는 브라우저에 저장되고, 세션은 서버에 저장된다. 세션 ID만 쿠키로 오간다.
- **Q. 세션 방식과 토큰 방식은 어떻게 고르나요?**
  - 서버 상태를 둘 수 있고 즉시 로그아웃이 필요하면 세션, 서버 확장이 쉽고 여러 클라이언트에 쓰려면 토큰이다.
- **Q. HttpOnly는 왜 쓰나요?**
  - 자바스크립트가 쿠키를 읽지 못하게 해 XSS로 세션이 새는 것을 줄인다.

## example

```http
### 세션 방식 쇼핑몰 예시 (왜이코드는 세션 대신 JWT를 쓴다)
### 1) 로그인 성공: 세션 ID와 언어 설정 쿠키를 내려준다
POST /api/login HTTP/1.1
Host: shop.example
Content-Type: application/json

HTTP/1.1 200 OK
Set-Cookie: __Host-SID=7f3a9c0e; Path=/; Secure; HttpOnly; SameSite=Lax
Set-Cookie: lang=ko; Path=/; Max-Age=2592000; Secure; SameSite=Lax

### 2) 다음 요청: 브라우저가 두 쿠키를 한 헤더로 모아 보낸다
GET /api/cart HTTP/1.1
Host: shop.example
Cookie: __Host-SID=7f3a9c0e; lang=ko

### 3) 로그아웃: 서버 세션을 지우고, 같은 이름·Path로 Max-Age=0을 보내 쿠키도 지운다
POST /api/logout HTTP/1.1
Host: shop.example
Cookie: __Host-SID=7f3a9c0e; lang=ko

HTTP/1.1 204 No Content
Set-Cookie: __Host-SID=; Path=/; Secure; HttpOnly; SameSite=Lax; Max-Age=0
```

```js
// shop.example 페이지에서 같은 호스트의 API를 부른다.
// fetch 기본값(credentials: "same-origin")만으로 브라우저가 두 쿠키를 붙인다
async function loadMyCart() {
  const res = await fetch("/api/cart");
  if (!res.ok) throw new Error(`장바구니 조회 실패: ${res.status}`);
  return res.json();
}

// 다른 출처(예: api.shop.example)를 부를 때는 credentials: "include"와 서버의 CORS 허용이 모두 필요하다.
// 그래도 __Host- 쿠키는 만든 호스트(shop.example) 전용이라 api.shop.example 요청에는 실리지 않는다.

// HttpOnly 쿠키는 스크립트에 보이지 않는다
// shop.example 페이지에서 document.cookie를 읽으면 "lang=ko"만 나온다
```
