---
name: Web Storage (localStorage·sessionStorage)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/API/Web_Storage_API/Using_the_Web_Storage_API
---

## summary

Web Storage는 브라우저에 키·값 문자열을 저장하는 API다. `localStorage`는 브라우저를 다시 열어도 남고, `sessionStorage`는 그 탭의 페이지 세션 동안만 남는다. 테마·필터 같은 작은 화면 설정을 기억할 때 쓴다.

## body

## 핵심
- 키와 값은 항상 문자열이다. 객체·배열은 `JSON.stringify()`로 바꿔 넣고 `JSON.parse()`로 되살린다.
- `setItem(key, value)`로 넣거나 고치고, `getItem(key)`로 읽고, `removeItem(key)`로 지우고, `clear()`로 그 출처의 저장소를 비운다.
- 저장소는 출처(origin)마다 따로다. 다른 출처의 페이지는 같은 저장소를 읽을 수 없다.
- `localStorage`는 같은 출처의 모든 탭이 함께 쓰고, `sessionStorage`는 한 탭 안에서만 공유된다.

## 주의
- `localStorage.theme = "dark"`처럼 속성으로도 쓸 수 있지만, 내장 메서드 이름과 부딪히지 않게 항상 `setItem`·`getItem`을 쓴다.
- `window.localStorage`가 있어도 쓸 수 있다는 보장은 없다. 어떤 브라우저의 사생활 보호 모드는 용량이 0인 저장소를 준다. `try`로 감싸 확인한다.
- 같은 출처의 JavaScript는 모두 이 저장소를 읽을 수 있다. XSS로 스크립트가 실행되면 저장된 로그인 토큰도 읽히므로, 토큰은 여기 두지 않는 편이 안전하다.

## summary-beginner

Web Storage는 브라우저 안에 있는 작은 메모장이에요. `localStorage`는 창을 닫아도 남는 메모, `sessionStorage`는 탭을 닫을 때까지만 남는 메모예요.

## summary-junior

`localStorage`·`sessionStorage`의 `setItem`·`getItem`·`removeItem`·`clear`로 출처별 문자열 키·값을 다루고, 다른 문서의 변경은 `storage` 이벤트로 받는다.

## summary-senior

서버 없이 브라우저에 작은 상태를 남기는 단순한 키·값 저장소다. 대신 값은 문자열뿐이고, 같은 출처의 모든 스크립트가 읽을 수 있어 비밀 값을 두기에는 맞지 않는다.

## body-beginner

브라우저 안에 출처(사이트 주소)마다 메모장이 하나씩 있다고 생각해 보세요. 메모장에는 "제목: 내용" 모양으로 글자만 적을 수 있어요. `localStorage`는 브라우저를 껐다 켜도 남는 메모장이고, `sessionStorage`는 그 탭을 닫으면 사라지는 메모장이에요.

다른 사이트는 내 사이트의 메모장을 볼 수 없어요. 하지만 내 사이트에서 돌아가는 스크립트는 누구든 읽을 수 있어요. 그래서 비밀번호나 로그인 토큰 같은 중요한 값은 적지 않는 게 좋아요.

## 용어
- 출처 (origin): 사이트를 구분하는 주소 단위. 출처가 다르면 저장소도 달라요
- 키·값: 이름(키)과 내용(값)의 쌍. 둘 다 글자로 저장돼요
- JSON: 객체를 글자로 바꿔 적는 형식. 객체를 저장할 때 써요
- XSS: 남의 사이트에 몰래 스크립트를 심는 공격

## 언제 보게 되나
AI가 만든 Vue 앱에서 다크 모드, 최근 본 목록, 마지막으로 고른 탭을 기억하는 코드에 자주 나와요. Pinia 스토어에서 `localStorage.getItem("theme")`으로 처음 값을 읽어 오는 모습이 흔해요.

## body-junior

## 핵심
- `setItem`은 없으면 만들고 있으면 고친다. `getItem`은 키 하나로 값을 돌려준다.
- 정수 키도 문자열로 바뀌어 저장된다. 숫자·불리언을 넣으면 꺼낼 때 문자열이므로 다시 변환한다.
- 꺼낸 값을 `JSON.parse`로 만든 객체는 사본이라, 고쳐도 저장된 원본은 그대로다. 바꾼 뒤 다시 `setItem`해야 한다.
- `length`로 비었는지 확인할 수 있다.

## 순서
1. 처음 쓰기 전에 `try` 블록에서 시험용 키를 `setItem`하고 `removeItem`해 사용 가능 여부를 본다.
2. 읽을 때는 `getItem` 결과를 `JSON.parse`로 되살린다.
3. 바꿀 때는 객체를 고친 뒤 `JSON.stringify`로 다시 넣는다.
4. 다른 탭에서 같은 값을 바꾸면 그 탭이 아닌 다른 문서들에 `storage` 이벤트가 온다. 이벤트의 `key`, `oldValue`, `newValue`, `url`, `storageArea`로 무엇이 바뀌었는지 안다.

1번을 먼저 하는 이유는 저장소 객체가 있어도 막혀 있거나 꽉 차 있을 수 있기 때문이다. 꽉 찼을 때는 `QuotaExceededError`가 난다.

## 주의
- `storage` 이벤트는 값을 바꾼 그 페이지에서는 발생하지 않는다. 같은 탭의 화면 갱신은 직접 처리한다.
- 속성 접근(`localStorage.key = ...`)은 `clear`, `getItem` 같은 내장 이름과 충돌할 수 있다.

## body-senior

## 설계 의도
Web Storage는 출처마다 분리된 문자열 키·값 저장소 두 개를 준다. 하나는 브라우저를 다시 열어도 남고, 하나는 페이지 세션 동안만 남는다. 객체처럼 쓰는 단순한 API를 얻는 대신, 타입과 구조는 개발자가 `JSON` 변환으로 직접 책임진다.

## 대가
같은 출처의 모든 스크립트가 같은 저장소를 읽으므로 페이지에 XSS가 생기면 저장된 값도 함께 노출된다. 또 브라우저가 저장소를 꺼 두거나 사생활 보호 모드에서 용량 0을 주는 경우가 있어, 항상 쓸 수 있다고 가정할 수 없다.

## 다른 선택지
- `sessionStorage`: 탭이 닫히면 사라져도 되는 입력 중 상태에 맞다. 다른 탭과 섞이지 않는다.
- `localStorage`: 테마처럼 모든 탭이 같이 보는 설정에 맞다. 탭 사이 동기화는 `storage` 이벤트로 한다.
- 로그인 토큰은 스크립트가 읽을 수 없는 HttpOnly 쿠키에 두는 방식이 흔히 권장된다.

## 위험
신뢰할 수 없는 입력을 키로 써서 속성 접근으로 저장하면 내장 메서드를 덮거나 프로토타입 상속으로 예상 밖의 값을 읽을 수 있다. 메서드 API만 쓴다.

## example

```js
// 저장소를 쓸 수 있는지 먼저 확인한다
function storageAvailable(type) {
  try {
    const storage = window[type];
    const probe = "__storage_test__";
    storage.setItem(probe, probe);
    storage.removeItem(probe);
    return true;
  } catch (e) {
    return false;
  }
}

const KEY = "vibenote.settings";
const defaults = { theme: "light", pageSize: 20 };

export function loadSettings() {
  if (!storageAvailable("localStorage")) return { ...defaults };
  const raw = localStorage.getItem(KEY); // 없으면 null
  if (raw === null) return { ...defaults };
  try {
    return { ...defaults, ...JSON.parse(raw) };
  } catch {
    return { ...defaults }; // 깨진 값이면 기본값으로
  }
}

export function saveSettings(settings) {
  if (!storageAvailable("localStorage")) return;
  localStorage.setItem(KEY, JSON.stringify(settings)); // 문자열로 바꿔 넣는다
}

// 다른 탭에서 설정을 바꾸면 이 탭에 알림이 온다 (바꾼 탭에는 오지 않는다)
window.addEventListener("storage", (event) => {
  if (event.key !== KEY) return;
  console.log("다른 탭에서 바뀜:", event.oldValue, "→", event.newValue);
});

// 탭을 닫으면 사라져도 되는 값은 sessionStorage에
sessionStorage.setItem("draft.title", "작성 중인 제목");
console.log(sessionStorage.getItem("draft.title"));
```
