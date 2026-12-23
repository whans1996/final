---
name: head와 메타 태그 (charset·viewport·Open Graph)
category: html
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Learn_web_development/Core/Structuring_content/Webpage_metadata
prereq: 문자 인코딩 (유니코드·UTF-8)
---

## summary

`head`는 화면에 그려지지 않는 문서 정보를 담는 곳이다. 글자 인코딩(`charset`), 모바일 화면 폭(`viewport`), 탭 제목(`title`), 검색·공유 미리보기용 설명(`description`, Open Graph)을 여기에 적고, 스타일시트와 스크립트도 이곳에서 연결한다.

## body

## 핵심
- `<meta charset="utf-8">`은 `head`의 맨 앞에 둔다. 브라우저는 문서 앞부분(1024바이트 안)에서 이 선언을 찾으므로 늦게 나오면 한글이 깨질 수 있다.
- `<meta name="viewport" content="width=device-width, initial-scale=1">`이 없으면 모바일 브라우저는 데스크톱 폭으로 그린 뒤 축소해서 보여 준다. 반응형 CSS가 제대로 먹으려면 이 줄이 필요하다.
- `title`은 브라우저 탭, 북마크, 검색 결과 제목에 쓰인다. 본문 제목 `h1`과는 별개다.
- `name="description"`은 검색 결과 설명 후보가 된다. 검색 엔진이 다른 문장을 고를 수도 있다.
- Open Graph는 메신저·SNS에 링크를 붙였을 때 나오는 미리보기 카드 정보다. `property="og:title"`처럼 `name`이 아니라 `property` 속성을 쓴다.

## 주의
- 미리보기를 만드는 수집기는 대개 HTML만 받아 읽고 자바스크립트를 실행하지 않는다. Vue처럼 화면을 스크립트로 채우는 앱은 `index.html`에 적힌 값만 보인다.
- `og:image`는 `https://`로 시작하는 전체 주소로 적는다. 상대 경로는 수집기가 찾지 못할 수 있다.

## summary-beginner

`head`는 책의 표지와 판권 면 같은 곳이에요. 본문에는 안 보이지만 "이 책은 한글로 쓰였어요", "작은 화면에서는 이렇게 펼쳐 주세요", "누가 이 책을 소개하면 이 그림과 제목을 보여 주세요" 같은 정보가 적혀 있어요.

## summary-junior

`head`의 `meta`는 문서 해석 정보(`charset`), 화면 설정(`viewport`), 검색·공유용 정보(`description`, `og:*`)를 담는다. 공유 미리보기는 수집기가 스크립트 없이 읽은 HTML 기준으로 만들어진다.

## summary-senior

`head` 메타데이터는 브라우저 말고도 검색 엔진·메신저 수집기 같은 여러 소비자가 읽는 계약이다. 소비자마다 스크립트 실행 여부가 달라서, SPA는 경로별 메타데이터를 서버나 빌드 단계에서 넣어야 정확히 보인다.

## body-beginner

책을 떠올려 보세요. 본문을 펼치기 전에 표지와 판권 면이 있죠. 거기에는 제목, 지은이, 어떤 글자로 인쇄했는지 같은 정보가 있어요. 독자가 본문을 읽을 때는 안 보이지만, 서점이나 도서관은 이 정보로 책을 분류하고 소개해요.

HTML의 `head`가 바로 이 판권 면이에요. 화면에는 안 나오지만 브라우저와 검색 엔진, 카카오톡 같은 메신저가 읽어 가요. 예를 들어 친구에게 왜이코드 주소를 보내면 메신저가 `head`의 Open Graph 정보를 읽어서 제목, 설명, 그림이 든 미리보기 카드를 만들어 줘요.

맨 앞에 적는 `charset`은 "이 문서는 UTF-8이라는 방식으로 글자를 적었어요"라는 안내예요. 이게 없거나 늦게 나오면 한글이 이상한 기호로 보일 수 있어요.

## 용어
- `head`: 화면에 안 보이는 문서 정보를 모아 두는 곳이에요
- `meta`: 문서 정보 한 줄을 적는 태그예요. 닫는 태그가 없어요
- 문자 인코딩: 글자를 컴퓨터 숫자로 바꾸는 규칙이에요. 요즘은 UTF-8을 써요
- 뷰포트: 브라우저에서 웹 페이지가 그려지는 화면 영역이에요
- Open Graph: 링크 미리보기에 쓸 제목·설명·그림을 적는 약속이에요

## 언제 보게 되나
Vite로 만든 Vue 프로젝트의 `frontend/index.html`을 열면 맨 위에서 볼 수 있어요. AI가 만들어 준 프로젝트에서 공유 미리보기 그림이 안 나온다면 이 파일의 `og:image`부터 확인해요.

## body-junior

## 순서 (예제 왜이코드 `index.html`)
1. `html`에 `lang="ko"`를 적어 문서 언어를 밝힌다. 화면 낭독기는 이 값을 보고 어떤 언어의 발음으로 읽을지 고른다.
2. `head`의 첫 줄에 `charset`을 둔다. 브라우저는 문서 앞 1024바이트 안에서 이 선언을 찾으므로 긴 주석이나 다른 태그 뒤로 밀리지 않게 맨 앞이 안전하다. 서버가 `Content-Type` 응답 헤더에 문자 집합을 실어 보내면 그 값이 먼저다.
3. `viewport`로 화면 폭을 기기 폭에 맞추고 처음 배율을 1로 둔다.
4. `title`과 `description`을 적는다. 둘 다 검색 결과에 보일 수 있으니 서비스를 한 문장으로 소개한다.
5. Open Graph 묶음(`og:type`·`og:title`·`og:description`·`og:image`·`og:url`)을 `property` 속성으로 적는다.
6. 아이콘(`link rel="icon"`), 스타일시트, 진입 스크립트를 연결한다. 모듈 스크립트는 파싱을 막지 않으므로 `head`에 둬도 된다.

## 핵심
- `meta`는 두 갈래로 쓴다. `name`/`content` 쌍은 문서에 관한 정보이고, `http-equiv`/`content` 쌍은 응답 헤더 흉내다(예: 콘텐츠 보안 정책). 헤더로 보낼 수 있으면 서버 헤더가 더 확실하다.
- `keywords` 메타는 주요 검색 엔진이 순위에 쓰지 않는다. 넣어도 효과를 기대하기 어렵다.
- X(트위터) 전용 태그는 `name="twitter:card"`처럼 `name` 속성을 쓴다. 제목·설명·그림은 `twitter:title` 같은 전용 값이 없으면 `og:title` 등 Open Graph 값으로 채우므로, 보통은 카드 모양을 정하는 `twitter:card` 한 줄만 더 적는다.

## 주의
- `user-scalable=no`나 `maximum-scale=1`로 확대를 막으면 글자를 키워 봐야 하는 사용자가 읽지 못한다. 접근성 기준에도 어긋난다.
- 공유 미리보기는 플랫폼이 한동안 저장해 둔다. 그림을 바꿔도 바로 안 바뀌면 각 플랫폼의 미리보기 갱신 도구를 쓴다.

## body-senior

## 설계 의도
`head`는 문서를 해석하고 소개하는 데 필요한 정보를 본문과 분리해 둔 영역이다. 브라우저는 여기서 인코딩·화면 설정·외부 자원을 읽어 렌더링을 준비하고, 검색 엔진과 링크 미리보기 수집기는 같은 영역에서 소개 문구를 가져간다. Open Graph는 HTML 표준이 아니라 페이스북이 만든 RDFa 기반 약속이라 `property` 속성을 쓰고, 지금은 여러 플랫폼이 사실상 표준으로 읽는다.

## 대가
SPA는 `index.html` 하나를 모든 경로에 돌려주므로 `head`도 하나다. 라우터가 브라우저에서 `document.title`을 바꿔도 스크립트를 실행하지 않는 수집기에는 보이지 않는다. 그래서 개념 카드 하나를 공유해도 미리보기는 서비스 대표 문구로 나온다.

## 다른 선택지
- 경로마다 다른 미리보기가 필요하면 서버 렌더링(SSR)이나 빌드 때 경로별 HTML을 미리 만드는 방식(프리렌더)을 쓴다.
- 백엔드가 수집기 요청에만 메타 태그를 채운 HTML을 돌려주는 방식도 있다. 수집기 판별 규칙을 관리해야 하는 부담이 생긴다.
- 브라우저 탭 제목만 경로별로 바꾸려면 라우터 `afterEach`에서 `document.title`을 고치는 것으로 충분하다.

## 위험
`og:description`이나 `title`에 사용자 입력(카드 이름, 닉네임)을 서버에서 끼워 넣을 때 HTML 이스케이프를 빠뜨리면 따옴표로 속성을 끊고 태그를 주입할 수 있다. 템플릿 엔진의 자동 이스케이프를 끄지 않는다.

## example

```html
<!doctype html>
<html lang="ko">
  <head>
    <meta charset="utf-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1" />
    <title>왜이코드 | AI가 쓴 코드를 내 지식으로</title>
    <meta name="description" content="내 프로젝트 코드를 수준별로 설명하고 개념 카드와 퀴즈로 복습합니다." />

    <!-- 링크 공유 미리보기: name이 아니라 property 속성을 쓴다 -->
    <meta property="og:type" content="website" />
    <meta property="og:title" content="왜이코드" />
    <meta property="og:description" content="AI가 쓴 코드를 설명하고, 개념 카드와 퀴즈로 복습해요." />
    <meta property="og:image" content="https://waycode.example/og-image.png" />
    <meta property="og:url" content="https://waycode.example/" />
    <meta name="twitter:card" content="summary_large_image" />

    <link rel="icon" href="/favicon.ico" />
    <link rel="stylesheet" href="/assets/main.css" />
    <script type="module" src="/src/main.js"></script>
  </head>
  <body>
    <div id="app"></div>
  </body>
</html>
```
