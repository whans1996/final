---
name: Web Storage (localStorage·sessionStorage)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/API/Web_Storage_API/Using_the_Web_Storage_API
prereq: JSON.parse와 JSON.stringify
---

## summary

Web Storage는 브라우저가 사이트(출처)마다 마련해 주는 문자열 키·값 보관함이다. `localStorage`는 브라우저를 껐다 켜도 남고, `sessionStorage`는 탭을 닫으면 사라진다. 설명 수준 선택처럼 작고 민감하지 않은 화면 상태를 기억할 때 알맞다.

## body

## 핵심
- 읽기·쓰기는 메서드 네 개로 한다. `setItem`은 넣거나 덮어쓰고, `getItem`은 읽고(없으면 `null`), `removeItem`은 하나를, `clear`는 그 출처 보관함 전체를 지운다.
- 보관되는 것은 문자열뿐이다. 숫자를 넣으면 문자열로 바뀌고, 객체는 `JSON.stringify`로 글자로 만들어 넣은 뒤 `JSON.parse`로 되살린다.
- 출처(프로토콜·호스트·포트)가 다르면 보관함도 다르다. `localStorage`는 같은 출처의 모든 탭이 같이 쓰고, `sessionStorage`는 탭마다 따로다.
- 다른 탭에서 `localStorage` 값이 바뀌면 나머지 탭에 `storage` 이벤트가 온다.

## 주의
- 저장소 객체가 있어도 쓰기가 막혔거나 용량이 찼을 수 있다. `setItem`은 예외를 던질 수 있으므로 `try`로 감싸 두기를 권한다.
- 같은 출처에서 실행되는 스크립트라면 누구든 읽을 수 있다. 로그인 토큰처럼 새면 곤란한 값은 두지 않는 편이 안전하다. 바이브노트도 Access 토큰은 메모리에만, Refresh 토큰은 `HttpOnly` 쿠키에 두고, `localStorage`에는 옆 메뉴 접힘 상태 같은 화면 상태를 둔다.

## summary-beginner

Web Storage는 사이트마다 브라우저에 하나씩 있는 작은 서랍이에요. `localStorage` 서랍은 브라우저를 다시 켜도 그대로고, `sessionStorage` 서랍은 탭을 닫으면 비워져요. 서랍에는 글자만 넣을 수 있어요.

## summary-junior

`setItem`·`getItem`·`removeItem`·`clear`로 출처별 문자열 키·값을 다룬다. 객체는 JSON으로 바꿔 넣고, `getItem`의 `null`과 깨진 JSON을 기본값으로 처리하며, 탭 간 변경은 `storage` 이벤트로 받는다.

## summary-senior

Web Storage는 동기 API에 문자열만 받는 대신 사용법이 가장 단순한 클라이언트 저장소다. 같은 출처의 스크립트에 모두 열려 있으므로, 잃거나 노출돼도 괜찮은 화면 상태에만 쓰는 것이 설계 기준이다.

## body-beginner

바이브노트에서 설명 수준을 "주니어"로 바꿔 놓았는데, 다음 날 다시 들어오니 "입문"으로 돌아가 있으면 불편하겠죠? 이럴 때 브라우저 서랍에 "level: junior"라고 적어 두면, 다음에 들어왔을 때 서랍을 열어 보고 바로 주니어 설명을 보여 줄 수 있어요.

서랍은 두 종류예요. 오래 기억해야 하는 설정은 `localStorage`에, 퀴즈를 풀다가 잠깐 적어 둔 답처럼 탭을 닫으면 버려도 되는 것은 `sessionStorage`에 넣어요. 다만 서랍에는 글자만 들어가서, 여러 값을 묶은 객체는 글자로 바꿔서 넣어야 해요.

## 용어
- **출처**: 사이트를 구분하는 주소 단위예요. `https`인지, 어떤 도메인인지, 몇 번 포트인지가 모두 같아야 같은 출처예요.
- **키·값**: 이름표(키)와 내용(값)의 쌍이에요. 둘 다 글자로 저장돼요.
- **JSON**: 객체를 글자로 적는 형식이에요. 저장할 때 글자로 바꾸고, 꺼낼 때 다시 객체로 바꿔요.
- **토큰**: 로그인했다는 증표로 쓰는 값이에요. 남에게 보이면 안 돼요.

## body-junior

## 순서
1. 읽기: `getItem(KEY)`가 `null`이면 처음 방문이므로 기본값을 쓴다.
2. 되살리기: 문자열을 `JSON.parse`로 객체로 바꾼다. 누군가 값을 손으로 고쳐 깨졌을 수 있으니 `try`로 감싸고 실패하면 기본값으로 돌아간다.
3. 고치기: 되살린 객체는 사본이라 고쳐도 보관함은 그대로다. 바꾼 뒤 `setItem(KEY, JSON.stringify(obj))`로 다시 넣어야 반영된다.
4. 다른 탭 따라가기: `storage` 이벤트의 `key`·`newValue`로 무엇이 바뀌었는지 보고 화면을 맞춘다. 값을 바꾼 탭 자신에게는 이 이벤트가 오지 않으므로 그 탭의 화면은 직접 갱신한다.

## 예제의 구조
예제는 저장소를 함수 인자로 받는다. 브라우저에서는 `localStorage`를 넘기고, 테스트나 node에서는 같은 메서드를 가진 메모리 저장소를 넘겨 똑같이 돌려 볼 수 있다.

## 주의
- `localStorage.level = "junior"`처럼 속성으로 쓰는 방법도 있지만, `clear`·`key` 같은 내장 이름과 부딪힐 수 있어 메서드를 쓰는 편이 안전하다.
- 숫자로 넣은 값도 꺼내면 문자열이다. 비교하기 전에 `Number()`로 바꾼다.

## body-senior

## 설계 의도
Web Storage는 쿠키처럼 요청마다 서버로 실려 가지 않는 클라이언트 전용 저장소를 가장 단순한 형태로 준다. 대신 형식(문자열)과 손상 처리, 버전 관리는 모두 앱이 책임진다.

## 대가
- API가 동기라서 큰 값을 자주 읽고 쓰면 메인 스레드를 붙잡는다. 데이터가 크거나 구조가 있으면 비동기인 IndexedDB를 검토한다.
- 사용자가 저장소를 지우거나 브라우저가 막아 두면 값은 언제든 사라진다. 서버에 있어야 할 학습 기록을 여기에만 두면 안 된다.

## 다른 선택지
- 설정을 서버에 저장: 기기를 바꿔도 같은 설정이 보이지만 요청이 하나 는다. 로그인 회원의 설명 수준처럼 기기와 무관해야 하는 값은 서버 쪽이 맞을 수 있다.
- HttpOnly 쿠키: 스크립트가 읽을 수 없어 세션 식별자 보관에 맞는다.

## 위험
값의 모양이 버전에 따라 바뀌면 예전 형식이 남아 있을 수 있다. 기본값과 펼쳐 합치는 방식은 빠진 필드를 메우지만, 이름이 바뀐 필드는 옮겨 주지 않으므로 키에 버전을 붙이는 방법도 고려한다.

## example

```js
// 설명 수준·퀴즈 문항 수 설정. 저장소를 인자로 받아 브라우저·테스트 모두에서 쓴다
const KEY = "vibenote.prefs";
const DEFAULT_PREFS = { level: "beginner", quizCount: 5 };

function readPrefs(storage) {
  const raw = storage.getItem(KEY); // 없으면 null
  if (raw === null) return { ...DEFAULT_PREFS };
  try {
    return { ...DEFAULT_PREFS, ...JSON.parse(raw) };
  } catch {
    return { ...DEFAULT_PREFS }; // 깨진 값은 기본값으로
  }
}

function writePrefs(storage, prefs) {
  try {
    storage.setItem(KEY, JSON.stringify(prefs));
    return true;
  } catch (e) {
    console.warn("설정을 저장하지 못함:", e.name); // 용량 초과·차단
    return false;
  }
}

// node에서 돌려 보는 메모리 저장소 (브라우저에서는 localStorage를 넘긴다)
function memoryStorage() {
  const data = new Map();
  return {
    getItem: (k) => (data.has(k) ? data.get(k) : null),
    setItem: (k, v) => void data.set(String(k), String(v)),
    removeItem: (k) => void data.delete(k),
  };
}

const store = memoryStorage();
console.log(readPrefs(store)); // { level: 'beginner', quizCount: 5 }

const prefs = readPrefs(store);
prefs.level = "junior"; // 사본만 바뀜
console.log(readPrefs(store).level); // beginner
writePrefs(store, prefs); // 다시 넣어야 반영
console.log(readPrefs(store).level); // junior

store.setItem("vibenote.lastQuizId", 42);
console.log(typeof store.getItem("vibenote.lastQuizId")); // string

if (typeof window !== "undefined") {
  // 다른 탭에서 수준을 바꾸면 이 탭도 따라간다 (바꾼 탭에는 이벤트가 오지 않음)
  window.addEventListener("storage", (e) => {
    if (e.key === KEY) console.log("다른 탭 변경:", readPrefs(localStorage).level);
  });
  // 탭을 닫으면 버려도 되는 퀴즈 답안 임시본
  sessionStorage.setItem("vibenote.quizDraft.7", "클로저는 함수와 환경의 묶음");
}
```
