---
name: 정규 표현식
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Regular_expressions
---

## summary

정규 표현식은 "어떤 모양의 글자인가"를 기호로 적은 검색 규칙이다. JavaScript에서는 `RegExp` 객체이며, 입력 형식 검사, 문자열에서 필요한 부분 꺼내기, 일정한 모양의 글자 바꾸기에 쓴다.

## body

## 핵심
- 만드는 방법은 두 가지다. 슬래시 사이에 쓰는 리터럴 `/^\d+$/`은 패턴이 코드에 고정될 때, `new RegExp(문자열, 플래그)`는 패턴 일부를 실행 중에 정할 때 쓴다.
- 패턴은 글자 종류(`\d` 숫자, `\w` 영문·숫자·밑줄, `\s` 공백, `[가-힣]` 같은 범위), 반복 횟수(`?` `*` `+` `{2,12}`), 위치(`^` 시작, `$` 끝), 괄호 묶음으로 짠다.
- 플래그는 검색 방식을 바꾼다. `g`는 모든 일치, `i`는 대소문자 무시, `m`은 `^`·`$`를 줄 단위로, `u`는 유니코드 단위 해석을 켠다.
- 정규식을 받는 메서드는 정규식 쪽(`test`·`exec`)과 문자열 쪽(`match`·`matchAll`·`replace`·`replaceAll`·`search`·`split`)으로 나뉜다.
- `.`·`*`·`+`·`?`·`(`·`[`처럼 문법에 쓰이는 글자를 그대로 찾으려면 앞에 `\`를 붙인다.

## 주의
- `new RegExp`에 문자열로 패턴을 주면 문자열 안에서 `\`가 한 번 소비된다. `\d`를 쓰려면 `"\\d"`처럼 두 번 적는다.
- `"feat("`로 시작하는지, `"TODO"`가 들어 있는지처럼 정해진 글자만 확인할 때는 정규식을 꺼내지 않는다. `startsWith`·`includes`는 괄호나 점을 그냥 글자로 받으므로 실수할 곳이 없다.

## summary-beginner

정규 표현식은 글자 모양을 설명하는 암호 같은 메모예요. "숫자만 4개" 같은 조건을 짧은 기호로 적어 두면, 컴퓨터가 입력이 그 조건에 맞는지 확인하거나 글 속에서 맞는 부분을 찾아 줘요.

## summary-junior

리터럴이나 `new RegExp`로 만든 패턴을 `test`로 검사하고, `match`·`matchAll`·`exec`로 일치와 괄호 그룹을 꺼내고, `replace`로 바꾼다. `g` 플래그가 붙으면 `match`의 결과 모양이 달라지고 정규식 객체가 `lastIndex` 상태를 가진다.

## summary-senior

정규식은 짧게 많은 것을 표현하는 만큼 읽고 고치기 어려운 코드가 되기 쉽다. 이름 붙은 그룹과 작은 패턴 여러 개로 의도를 드러내고, 실행 중에 조립하는 패턴은 입력 이스케이프와 `g` 플래그의 상태를 함께 관리해야 한다.

## body-beginner

회원가입 화면에서 닉네임은 "한글·영문·숫자로 2~12자"만 허용한다고 해 볼게요. 이 조건을 글로 쓰면 길지만, 정규 표현식으로는 `/^[가-힣A-Za-z0-9]{2,12}$/` 한 줄이에요.

기호를 하나씩 읽어 볼게요.
- `^`와 `$`: 처음부터 끝까지 전부 검사하라는 표시예요. 빼면 중간에 맞는 부분만 있어도 통과해요.
- `[가-힣A-Za-z0-9]`: 대괄호 안의 글자 중 하나라는 뜻이에요.
- `{2,12}`: 바로 앞 조건이 2번 이상 12번 이하 반복된다는 뜻이에요.

이 규칙에 `test("바이브러너")`처럼 입력을 넣으면 맞는지 `true`·`false`로 알려 줘요. 공백이 들어간 닉네임은 대괄호 목록에 공백이 없으니 `false`가 나와요.

## 용어
- 패턴: 찾고 싶은 글자 모양을 적은 규칙이에요.
- 리터럴: `/abc/`처럼 슬래시 사이에 패턴을 바로 적은 형태예요.
- 플래그: 패턴 끝에 붙이는 설정 글자예요. `i`는 대소문자를 가리지 않게 해요.
- 일치: 문자열 중에서 패턴에 맞은 부분이에요.
- 이스케이프: 특별한 뜻이 있는 기호를 평범한 글자로 쓰려고 앞에 `\`를 붙이는 일이에요.
- 그룹: 괄호로 묶은 부분이에요. 맞은 글자를 따로 꺼낼 수 있어요.

## 언제 보게 되나
입력 폼 검사, 서버 로그나 응답 문자열에서 숫자·경로만 뽑는 코드, 날짜 표시 형식을 바꾸는 코드, 검색어를 강조하는 코드에서 만나게 돼요.

## body-junior

## 핵심
- `match`는 `g`가 없으면 첫 일치 하나를 배열로 주고 그 안에 괄호 그룹, `index`, `groups`가 들어 있다. `g`가 있으면 일치한 문자열만 모은 배열을 준다. 없으면 둘 다 `null`이다.
- 모든 일치의 그룹과 위치가 필요하면 `matchAll`을 쓴다. `g` 플래그가 있는 정규식만 받고 반복자를 돌려준다.
- `(?<이름>...)`으로 그룹에 이름을 붙이면 `m.groups.이름`으로 꺼낼 수 있다. `replace`의 바꿀 문자열에서는 `$1`·`$<이름>`으로 그룹을 참조한다.
- 바꿀 문자열 대신 함수를 넘기면 일치마다 그 함수의 반환값으로 바꾼다.

## 순서
`g`(또는 `y`) 플래그가 있는 정규식으로 `test`나 `exec`를 부르면:
1. 정규식 객체의 `lastIndex` 위치부터 찾는다(처음에는 0).
2. 찾으면 `lastIndex`를 일치가 끝난 바로 뒤로 옮긴다.
3. 다음 호출은 옮긴 위치부터 찾는다. 다른 문자열을 넣어도 그 위치에서 시작한다.
4. 못 찾으면 결과가 `false`·`null`이 되고 `lastIndex`는 0으로 돌아간다.

이 상태가 정규식 객체에 남기 때문에, `g`를 붙인 상수 정규식으로 `test`를 반복하면 같은 입력인데도 `true`와 `false`가 번갈아 나온다. 형식 검사용 정규식에는 `g`를 붙이지 않는다.

## 주의
- 리터럴 안에서 `/`를 찾을 때는 `\/`로 쓴다. 이스케이프하지 않으면 패턴이 거기서 끝난 것으로 읽힌다.
- `replaceAll`에 정규식을 넘길 때는 `g` 플래그가 있어야 한다. 없으면 `TypeError`가 난다.

## body-senior

## 설계 의도
정규식은 언어 안의 작은 언어다. `/.../` 리터럴로 적은 패턴은 코드의 일부라 ESLint 같은 도구가 미리 살펴볼 수 있고 잘못 쓰면 파일을 불러오는 순간 오류가 난다. 반면 `new RegExp`는 문자열을 받아 실행 중에 패턴을 만들므로, 사용자가 입력한 검색어처럼 미리 알 수 없는 패턴에만 쓴다. 패턴 객체 하나를 여러 문자열 메서드가 공유하는 구조라서, 플래그 하나가 메서드 결과의 모양과 객체 상태를 함께 바꾼다.

## 대가
- 패턴이 길어질수록 검토와 수정이 어렵다. 그룹에 이름을 붙이고, 한 줄에 모든 규칙을 넣기보다 검사를 여러 단계로 나누면 오류 메시지도 구체적으로 줄 수 있다.
- 패턴 문법을 모르는 입력이 들어오면 결과가 엉뚱해지거나 생성 자체가 `SyntaxError`로 실패한다.

## 다른 선택지
- 입력 이스케이프: `RegExp.escape(입력)`으로 문법 글자를 무력화한 뒤 패턴에 넣는다. 최근 표준에 들어온 메서드라 지원하지 않는 환경이 있으면 직접 이스케이프 함수를 둔다.
- 유니코드: 이모지처럼 코드 단위 두 개로 이루어진 글자를 한 글자로 다루거나 `\p{L}` 같은 속성 이스케이프를 쓰려면 `u` 또는 `v` 플래그를 켠다.
- 파서: 중첩 구조(괄호 짝, HTML)를 다루는 일은 정규식보다 전용 파서가 맞다.

## 위험
여러 군데에서 `g` 정규식 상수를 공유하면 앞 호출이 남긴 `lastIndex`가 다음 호출 결과를 바꾼다. 상태가 필요 없으면 `g`를 빼고, 필요하면 호출 지점마다 새 객체를 만들거나 `matchAll`을 쓴다.

## example

```js
// 1) test: 닉네임 형식 (한글·영문·숫자 2~12자)
const NICKNAME = /^[가-힣A-Za-z0-9]{2,12}$/;
console.log(NICKNAME.test("바이브러너"), NICKNAME.test("a"), NICKNAME.test("공백 있음")); // true false false

// 2) 이름 붙은 그룹: 커밋 메시지 "타입(범위): 요약" 나누기
const COMMIT = /^(?<type>feat|fix|docs|chore)\((?<scope>[\w-]+)\): (?<subject>.+)$/;
const c = "feat(WP-7): 복습 계획 API".match(COMMIT);
console.log(c.groups.type, c.groups.scope, c.groups.subject); // feat WP-7 복습 계획 API
console.log("그냥 고침".match(COMMIT)); // null

// 3) matchAll: 로그에서 API 경로와 상태 코드를 모두 꺼내기
const log = "GET /api/concepts 200 | POST /api/quizzes 201 | GET /api/reviews 404";
for (const hit of log.matchAll(/(GET|POST) (\/api\/\w+) (\d{3})/g)) {
  console.log(hit[2], hit[3], hit.index); // /api/concepts 200 0, /api/quizzes 201 24, ...
}
console.log(log.match(/\d{3}/g)); // [ '200', '201', '404' ] : g면 문자열만

// 4) replace: 그룹 참조로 날짜 표시 바꾸기
console.log("2026-12-06".replace(/(\d{4})-(\d{2})-(\d{2})/, "$1년 $2월 $3일")); // 2026년 12월 06일

// 5) g 플래그 + test의 lastIndex 함정
const HAS_TODO = /TODO/g;
console.log(HAS_TODO.test("TODO 채점"), HAS_TODO.lastIndex); // true 4
console.log(HAS_TODO.test("TODO 채점"), HAS_TODO.lastIndex); // false 0

// 6) 생성자: 문자열에서는 \를 두 번
const DIGITS = new RegExp("^\\d{4}$");
console.log(DIGITS.test("2026")); // true

// 7) 검색어 강조: 입력은 이스케이프한 뒤 패턴에 넣는다
function highlight(title, keyword) {
  const re = new RegExp(RegExp.escape(keyword), "gi");
  return title.replace(re, (s) => `[${s}]`);
}
console.log(highlight("C++ 포인터와 c++ 참조", "c++")); // [C++] 포인터와 [c++] 참조
try {
  new RegExp("c++"); // 이스케이프하지 않으면 패턴 문법 오류
} catch (e) {
  console.log(e.name); // SyntaxError
}
```
