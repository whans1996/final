---
name: 정규 표현식
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Regular_expressions
---

## summary

정규 표현식은 문자열에서 특정한 글자 조합을 찾는 패턴이다. `/패턴/플래그` 리터럴이나 `new RegExp()`로 만들고, `test`로 일치 여부를 보거나 `match`·`replace`로 찾은 글자를 꺼내고 바꿀 때 쓴다.

## body

## 핵심
- 리터럴 `/ab+c/i`는 스크립트를 해석할 때 검사되므로 바뀌지 않는 패턴에 맞다. `new RegExp("ab+c", "i")`는 호출할 때 만들어지므로 사용자 입력처럼 바깥에서 오는 패턴에 쓴다.
- `re.test(str)`은 `true`·`false`를, `str.search(re)`는 위치나 `-1`을, `str.match(re)`는 일치 배열이나 `null`을 돌려준다. `replace`·`replaceAll`은 찾은 부분을 바꾼 문자열을 만든다.
- 플래그: `g`는 전체에서 모든 일치를 찾고, `i`는 대소문자를 무시하고, `m`은 `^`·`$`를 줄마다 적용한다. 만든 뒤에는 플래그를 더하거나 뺄 수 없다.
- 패턴 재료: 문자 클래스 `[a-z]`·`\d`·`\w`·`\s`, 수량자 `*`·`+`·`?`·`{n,m}`, 위치 `^`·`$`, 묶음 `( )`.

## 주의
- 특수 문자를 글자 그대로 찾으려면 `\`로 이스케이프한다. 생성자에 문자열로 넘길 때는 문자열 단계에서 한 번 더 이스케이프해야 한다(`/a\*b/`와 `new RegExp("a\\*b")`가 같다).
- 사용자 입력을 패턴에 넣을 때는 `RegExp.escape(입력)`으로 특수 문자를 이스케이프한다.
- 단순히 어떤 글자를 포함하는지만 보려면 정규식 대신 `includes()`·`startsWith()` 같은 문자열 메서드가 이스케이프 걱정이 없다.

## summary-beginner

정규 표현식은 "숫자 3개, 그다음 하이픈" 같은 글자 모양을 기호로 적은 찾기 규칙이에요. 이 규칙으로 입력한 전화번호가 올바른 모양인지 검사하거나, 글 속에서 원하는 부분을 찾아 바꿀 수 있어요.

## summary-junior

`/패턴/플래그` 또는 `new RegExp(패턴, 플래그)`로 만든 정규식을 `test()`로 검사하고, `match()`·`exec()`로 일치와 캡처 그룹을 꺼내며, `replace()`·`replaceAll()`로 바꾼다. `g`·`i`·`m` 플래그가 검색 방식을 정한다.

## summary-senior

정규식은 문자열 검색 규칙을 짧은 패턴 언어로 표현하는 객체다. 리터럴은 해석 시점에 검사되는 대신 고정되고, 생성자는 실행 중에 조립할 수 있는 대신 이스케이프를 두 번 신경 써야 한다.

## body-beginner

도서관에서 "제목이 '자바'로 시작하고 숫자로 끝나는 책"을 찾아 달라고 부탁한다고 생각해 보세요. 정규 표현식은 이런 찾기 조건을 기호로 짧게 적은 거예요. `^`는 "시작", `\d`는 "숫자 한 개", `{4}`는 "앞의 것을 4번"처럼 기호마다 뜻이 있어요.

예를 들어 `/^010-\d{4}-\d{4}$/`는 "010-으로 시작하고, 숫자 4개, 하이픈, 숫자 4개로 끝난다"는 뜻이에요. `test()`에 입력값을 넣으면 이 모양에 맞는지 `true`나 `false`로 알려 줘요.

## 용어
- 패턴: 찾고 싶은 글자 모양을 적은 규칙
- 리터럴: `/abc/`처럼 슬래시 사이에 패턴을 직접 적은 것
- 플래그: 패턴 뒤에 붙이는 옵션 글자 (`g` 모두 찾기, `i` 대소문자 무시)
- 이스케이프: 특별한 뜻이 있는 기호 앞에 `\`를 붙여 글자 그대로 찾게 하는 것
- 캡처 그룹: 괄호로 묶어 일치한 부분을 따로 꺼낼 수 있게 한 것

## 언제 보게 되나
회원가입 화면에서 전화번호·아이디 형식을 검사하는 코드, 파일 확장자를 확인하는 코드, 날짜 문자열의 구분자를 바꾸는 코드에서 보게 돼요.

## body-junior

## 핵심
- 무엇이 필요하냐에 따라 메서드를 고른다. 있는지만 보려면 `test()`, 위치는 `search()`, 일치한 글자는 `exec()`나 `match()`를 쓴다.
- `match()`는 `g`가 없으면 첫 일치와 캡처 그룹, `index`를 담은 배열을 돌려준다. `g`가 있으면 위치 없이 일치한 문자열만 모두 모아 돌려준다.
- `exec()`는 일치하지 않으면 `null`을 돌려준다. 일치하면 `[0]`에 일치한 글자, 그 뒤에 캡처 그룹, `index`에 위치가 들어 있다.

## 순서
`g` 플래그가 있는 정규식을 변수에 담아 `exec()`를 반복하면 이렇게 진행된다.
1. `lastIndex`(처음 0) 위치부터 일치를 찾는다.
2. 찾으면 결과 배열을 돌려주고 `lastIndex`를 일치가 끝난 다음 위치로 옮긴다.
3. 다시 부르면 그 위치부터 이어서 찾는다.
4. 더 없으면 `null`을 돌려준다.

`lastIndex`는 정규식 객체에 저장되는 상태다. 그래서 같은 객체를 변수에 담아 다시 써야 이어서 찾고, 리터럴을 매번 새로 쓰면 평가될 때마다 새 객체라 `lastIndex`가 늘 0이다.

## 주의
- 리터럴 안에서 `/`를 찾으려면 `\/`로 이스케이프한다. 이스케이프하지 않으면 패턴이 거기서 끝난다.
- 생성자 문자열에서는 `\d`를 `"\\d"`로 써야 한다.

## body-senior

## 설계 의도
JavaScript에서 정규식은 객체다. 리터럴은 해석 시점에 문법이 검사되고 정적 분석이 가능해 고정된 패턴에 맞고, 생성자는 패턴 일부가 외부에서 오는 경우를 위해 실행 중에 조립하게 한다. 같은 정규식을 `RegExp`의 `test`·`exec`와 `String`의 `match`·`matchAll`·`replace`·`replaceAll`·`search`·`split`이 함께 쓰는 구조다.

## 다른 선택지
- 문자열 메서드: 고정된 글자를 찾는 일이라면 `includes()`·`startsWith()`가 이스케이프 문제를 피한다.
- `exec()` 반복과 `matchAll()`: 모든 일치의 위치가 필요하면 `match()`의 `g` 결과 대신 이 둘을 쓴다.
- 이름 붙은 그룹 `(?<name>...)`: 캡처 그룹이 여러 개면 번호 대신 이름으로 꺼낼 수 있다.
- `u`·`v` 플래그: 입력을 유니코드 코드 포인트 단위로 다루고 `\p{L}` 같은 유니코드 속성 이스케이프를 쓰게 한다. 실행 동작도 달라진다.

## 위험
사용자 입력을 그대로 `new RegExp()`에 넣으면 `*`·`.` 같은 글자가 패턴 문법으로 해석된다. `RegExp.escape()`로 감싼 뒤 넣기를 권한다. `g`·`y` 플래그 정규식은 `lastIndex` 상태를 가지므로, 같은 객체를 여러 곳에서 재사용할 때는 이어서 찾는 동작을 의식해야 한다.

## example

```js
// test: 형식 검사 (010-1234-5678)
const PHONE = /^010-\d{4}-\d{4}$/;
console.log(PHONE.test("010-1234-5678")); // true
console.log(PHONE.test("010-12-5678")); // false

// i 플래그: 대소문자 무시
const IMAGE = /\.(png|jpe?g|gif)$/i;
console.log(IMAGE.test("Profile.PNG")); // true

// match: g가 없으면 첫 일치 + 캡처 그룹 + index
const log = "GET /api/cards 200, POST /api/quiz 201";
const first = log.match(/(GET|POST) (\S+)/);
console.log(first[1], first[2], first.index); // GET /api/cards 0
// g가 있으면 일치한 문자열만 모두
console.log(log.match(/\d{3}/g)); // ["200", "201"]

// search: 위치, 없으면 -1
console.log(log.search(/POST/)); // 20

// replaceAll: 일치를 모두 바꾼다 (정규식을 넘길 때는 g 플래그를 붙인다)
console.log("2026.12.03".replaceAll(/\./g, "-")); // 2026-12-03

// exec 반복: 같은 정규식 객체의 lastIndex로 이어서 찾는다
const word = /\w+\s/g;
const str = "fee fi fo fum";
let m;
while ((m = word.exec(str)) !== null) {
  console.log(m[0], m.index, word.lastIndex); // "fee " 0 4, "fi " 4 7, "fo " 7 10
}

// 생성자: 패턴 일부가 바깥 입력일 때. 문자열에서는 \를 두 번 쓴다
const ext = "png";
const byExt = new RegExp("\\." + ext + "$", "i");
console.log(byExt.test("logo.PNG")); // true

// 사용자 입력은 이스케이프한 뒤 넣는다
function countKeyword(text, keyword) {
  const re = new RegExp(RegExp.escape(keyword), "gi");
  return (text.match(re) ?? []).length;
}
console.log(countKeyword("a*b, A*B, ab", "a*b")); // 2
```
